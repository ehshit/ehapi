package gay.ehuh.api.window

import java.nio.file.Path
import java.util.concurrent.CopyOnWriteArrayList

object GameIcon {
    private val animations = CopyOnWriteArrayList<Animation>()

    @JvmStatic
    fun set(path: Path) {
        stopAnimations()
        GameWindow.pendingIconPath = path
        GameWindow.pendingIconBytes = null
        GameWindow.applyIcon(path)
    }

    @JvmStatic
    fun setPng(bytes: ByteArray) {
        stopAnimations()
        applyFrame(bytes.copyOf())
    }

    @JvmStatic
    fun clear() {
        stopAnimations()
        GameWindow.pendingIconPath = null
        GameWindow.pendingIconBytes = null
    }

    @JvmStatic
    fun animate(frames: List<ByteArray>, intervalTicks: Int): Animation =
        animate(frames, intervalTicks, true)

    @JvmStatic
    fun animate(frames: List<ByteArray>, intervalTicks: Int, loop: Boolean): Animation {
        require(frames.isNotEmpty()) { "frames must not be empty" }
        return start(Animation(frames.map { it.copyOf() }, intervalTicks.coerceAtLeast(1), loop))
    }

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

    internal fun applyFrame(bytes: ByteArray) {
        GameWindow.pendingIconBytes = bytes.copyOf()
        GameWindow.pendingIconPath = null
        GameWindow.applyIconPng(bytes)
    }

    private fun start(animation: Animation): Animation {
        stopAnimations()
        animations += animation
        animation.startNow()
        return animation
    }

    class Animation internal constructor(
        private val frames: List<ByteArray>,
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
            GameIcon.animations.remove(this)
        }

        internal fun halt() {
            running = false
        }

        internal fun startNow() {
            if (frames.size == 1) {
                GameIcon.applyFrame(frames[0])
                index = 1
                running = loop
                return
            }
            GameIcon.applyFrame(frames[0])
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
            GameIcon.applyFrame(frames[index])
            index++
            return true
        }
    }
}