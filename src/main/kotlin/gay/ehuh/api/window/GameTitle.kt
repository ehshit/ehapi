package gay.ehuh.api.window

import java.util.concurrent.CopyOnWriteArrayList

object GameTitle {
    @Volatile
    @JvmStatic
    var current: String? = null
        private set

    private val animations = CopyOnWriteArrayList<Animation>()

    @JvmStatic
    fun set(title: String?) {
        stopAnimations()
        applyFrame(title)
    }

    @JvmStatic
    fun clear() {
        stopAnimations()
        applyFrame(null)
    }

    @JvmStatic
    fun animate(frames: List<String>, intervalTicks: Int): Animation =
        animate(frames, intervalTicks, true)

    @JvmStatic
    fun animate(frames: List<String>, intervalTicks: Int, loop: Boolean): Animation {
        require(frames.isNotEmpty()) { "frames must not be empty" }
        return start(Animation(frames.toList(), intervalTicks.coerceAtLeast(1), loop))
    }

    @JvmStatic
    fun marquee(text: String, width: Int, intervalTicks: Int): Animation {
        require(text.isNotEmpty()) { "text must not be empty" }
        val padded = "$text   "
        val size = width.coerceAtLeast(1).coerceAtMost(padded.length)
        val frames = List(padded.length) { offset ->
            buildString(size) {
                for (i in 0 until size) {
                    append(padded[(offset + i) % padded.length])
                }
            }
        }
        return animate(frames, intervalTicks, true)
    }

    @JvmStatic
    fun marquee(text: String, width: Int): Animation = marquee(text, width, 3)

    @JvmStatic
    fun isAnimating(): Boolean = animations.isNotEmpty()

    @JvmStatic
    fun stopAnimations() {
        for (animation in animations) {
            animation.halt()
        }
        animations.clear()
    }

    internal fun tick() {
        if (animations.isEmpty()) {
            return
        }
        for (animation in animations) {
            if (!animation.tick()) {
                animations.remove(animation)
            }
        }
    }

    internal fun applyFrame(title: String?) {
        if (title == current) {
            return
        }
        current = title
        if (title != null) {
            GameWindow.applyTitle(title)
        }
    }

    private fun start(animation: Animation): Animation {
        stopAnimations()
        animations += animation
        animation.startNow()
        return animation
    }

    class Animation internal constructor(
        private val frames: List<String>,
        private val intervalTicks: Int,
        private val loop: Boolean,
    ) {
        @Volatile
        private var running = true

        private var index = 0
        private var ticks = 0

        val isRunning: Boolean
            get() = running

        fun stop() {
            halt()
            GameTitle.animations.remove(this)
        }

        internal fun halt() {
            running = false
        }

        internal fun startNow() {
            if (frames.size == 1) {
                GameTitle.applyFrame(frames[0])
                index = 1
                running = loop
                return
            }
            GameTitle.applyFrame(frames[0])
            index = 1
            ticks = 0
        }

        internal fun tick(): Boolean {
            if (!running) {
                return false
            }
            if (++ticks < intervalTicks) {
                return true
            }
            ticks = 0
            if (index >= frames.size) {
                if (!loop) {
                    running = false
                    return false
                }
                index = 0
            }
            GameTitle.applyFrame(frames[index])
            index++
            return true
        }
    }
}