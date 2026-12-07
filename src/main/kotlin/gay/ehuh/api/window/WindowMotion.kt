package gay.ehuh.api.window

class WindowMotion internal constructor(
    val name: String,
    private val intervalTicks: Int,
    private val durationTicks: Int,
    private val action: (Int) -> Unit,
    private val onEnd: () -> Unit,
) {
    @Volatile
    private var running = true

    private var cooldown = 0

    var elapsedTicks: Int = 0
        private set

    val isRunning: Boolean get() = running

    fun stop() {
        if (!running) {
            return
        }
        running = false
        runCatching(onEnd)
    }

    internal fun advance() {
        if (!running) {
            return
        }
        if (durationTicks > 0 && elapsedTicks >= durationTicks) {
            stop()
            return
        }
        if (cooldown > 0) {
            cooldown--
            elapsedTicks++
            return
        }
        cooldown = intervalTicks.coerceAtLeast(1)
        try {
            action(elapsedTicks)
        } catch (t: Throwable) {
            stop()
            return
        }
        elapsedTicks++
        if (durationTicks > 0 && elapsedTicks >= durationTicks) {
            stop()
        }
    }
}