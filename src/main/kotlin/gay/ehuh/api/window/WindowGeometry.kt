package gay.ehuh.api.window

data class WindowPosition(val x: Int, val y: Int)

data class WindowSize(val width: Int, val height: Int)

data class WindowBounds(val x: Int, val y: Int, val width: Int, val height: Int) {
    val right: Int get() = x + width
    val bottom: Int get() = y + height
}