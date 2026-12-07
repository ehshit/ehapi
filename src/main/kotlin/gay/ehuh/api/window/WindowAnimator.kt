package gay.ehuh.api.window

fun interface WindowAnimator {
    fun positionAt(
        frame: Int,
        origin: WindowPosition,
        bounds: WindowBounds?,
        size: WindowSize?,
    ): WindowPosition
}