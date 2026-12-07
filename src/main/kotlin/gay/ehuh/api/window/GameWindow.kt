package gay.ehuh.api.window

//? if >=26.3 {
/*import org.lwjgl.sdl.SDLPixels
import org.lwjgl.sdl.SDL_Rect
import org.lwjgl.sdl.SDLSurface
import org.lwjgl.sdl.SDLVideo
*///?} else {
import org.lwjgl.glfw.GLFW
import org.lwjgl.glfw.GLFWImage
//?}
import org.lwjgl.stb.STBImage
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.slf4j.LoggerFactory
import java.nio.file.Path
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.atomic.AtomicBoolean

object GameWindow {
    private val LOGGER = LoggerFactory.getLogger("Eh's API/Window")
    private val warnedNoHandle = AtomicBoolean(false)
    private val warnedIconUnavailable = AtomicBoolean(false)
    private val motionLock = Any()
    private var activeMotion: WindowMotion? = null

    @Volatile
    @JvmStatic
    var pendingIconPath: Path? = null

    @Volatile
    @JvmStatic
    var pendingIconBytes: ByteArray? = null

    @JvmStatic
    fun applyTitle(title: String) {
        val handle = handle() ?: return
        //? if >=26.3 {
        /*SDLVideo.SDL_SetWindowTitle(handle, title)
        *///?} else {
        GLFW.glfwSetWindowTitle(handle, title)
        //?}
    }

    @JvmStatic
    fun applyIcon(path: Path) {
        val handle = handle() ?: return
        val file = path.toFile()
        if (!file.exists()) {
            LOGGER.warn("Icon file not found at: {}", path)
            return
        }
        val stack = MemoryStack.stackPush()
        try {
            val w = stack.mallocInt(1)
            val h = stack.mallocInt(1)
            val channels = stack.mallocInt(1)
            val pixels = STBImage.stbi_load(path.toString(), w, h, channels, 4)
            if (pixels == null) {
                LOGGER.error("Failed to load icon image: {}", STBImage.stbi_failure_reason())
                return
            }
            try {
                pushIcon(handle, w.get(0), h.get(0), pixels)
            } finally {
                STBImage.stbi_image_free(pixels)
            }
        } finally {
            stack.close()
        }
    }

    @JvmStatic
    fun applyIconPng(bytes: ByteArray) {
        val handle = handle() ?: return
        val stack = MemoryStack.stackPush()
        val buffer = MemoryUtil.memAlloc(bytes.size)
        try {
            buffer.put(bytes).flip()
            val w = stack.mallocInt(1)
            val h = stack.mallocInt(1)
            val channels = stack.mallocInt(1)
            val pixels = STBImage.stbi_load_from_memory(buffer, w, h, channels, 4)
            if (pixels == null) {
                LOGGER.error("Failed to load icon bytes: {}", STBImage.stbi_failure_reason())
                return
            }
            try {
                pushIcon(handle, w.get(0), h.get(0), pixels)
            } finally {
                STBImage.stbi_image_free(pixels)
            }
        } finally {
            MemoryUtil.memFree(buffer)
            stack.close()
        }
    }

    @JvmStatic
    fun applyPending() {
        GameTitle.current?.let { applyTitle(it) }
        pendingIconBytes?.let { applyIconPng(it) } ?: pendingIconPath?.let { applyIcon(it) }
    }

    @JvmStatic
    fun position(): WindowPosition? {
        val handle = handle() ?: return null
        val stack = MemoryStack.stackPush()
        try {
            val x = stack.mallocInt(1)
            val y = stack.mallocInt(1)
            //? if >=26.3 {
            /*if (!SDLVideo.SDL_GetWindowPosition(handle, x, y)) {
                return null
            }
            *///?} else {
            GLFW.glfwGetWindowPos(handle, x, y)
            //?}
            return WindowPosition(x.get(0), y.get(0))
        } finally {
            stack.close()
        }
    }

    @JvmStatic
    fun size(): WindowSize? {
        val handle = handle() ?: return null
        val stack = MemoryStack.stackPush()
        try {
            val width = stack.mallocInt(1)
            val height = stack.mallocInt(1)
            //? if >=26.3 {
            /*if (!SDLVideo.SDL_GetWindowSize(handle, width, height)) {
                return null
            }
            *///?} else {
            GLFW.glfwGetWindowSize(handle, width, height)
            //?}
            val w = width.get(0)
            val h = height.get(0)
            return if (w > 0 && h > 0) WindowSize(w, h) else null
        } finally {
            stack.close()
        }
    }

    @JvmStatic
    fun bounds(): WindowBounds? {
        val handle = handle() ?: return awtBounds()
        val stack = MemoryStack.stackPush()
        try {
            //? if >=26.3 {
            /*val display = SDLVideo.SDL_GetDisplayForWindow(handle)
            if (display != 0) {
                val rect = SDL_Rect.malloc(stack)
                if (SDLVideo.SDL_GetDisplayUsableBounds(display, rect)) {
                    return WindowBounds(rect.x(), rect.y(), rect.w(), rect.h())
                }
            }
            *///?} else {
            val monitor = GLFW.glfwGetWindowMonitor(handle).let {
                if (it == 0L) GLFW.glfwGetPrimaryMonitor() else it
            }
            if (monitor != 0L) {
                val x = stack.mallocInt(1)
                val y = stack.mallocInt(1)
                val w = stack.mallocInt(1)
                val h = stack.mallocInt(1)
                GLFW.glfwGetMonitorWorkarea(monitor, x, y, w, h)
                if (w.get(0) > 0 && h.get(0) > 0) {
                    return WindowBounds(x.get(0), y.get(0), w.get(0), h.get(0))
                }
            }
            //?}
        } finally {
            stack.close()
        }
        return awtBounds()
    }

    @JvmStatic
    fun moveTo(x: Int, y: Int): Boolean {
        val target = clamp(x, y, bounds(), size())
        return applyPosition(target.x, target.y)
    }

    @JvmStatic
    fun moveTo(position: WindowPosition): Boolean = moveTo(position.x, position.y)

    @JvmStatic
    fun moveBy(dx: Int, dy: Int): Boolean {
        val current = position() ?: return false
        return moveTo(current.x + dx, current.y + dy)
    }

    @JvmStatic
    fun center(): Boolean {
        val bounds = bounds() ?: return false
        val size = size() ?: return false
        return moveTo(
            bounds.x + (bounds.width - size.width) / 2,
            bounds.y + (bounds.height - size.height) / 2,
        )
    }

    @JvmStatic
    @JvmOverloads
    fun jitter(amplitude: Int = 12, intervalTicks: Int = 2, durationTicks: Int = 40): WindowMotion? {
        stopMotion()
        val origin = position() ?: return null
        val bounds = bounds()
        val size = size()
        val motion = WindowMotion(
            "jitter",
            intervalTicks,
            durationTicks,
            { _ ->
                val target = clamp(
                    origin.x + randomOffset(amplitude),
                    origin.y + randomOffset(amplitude),
                    bounds,
                    size,
                )
                applyPosition(target.x, target.y)
            },
            { applyPosition(origin.x, origin.y) },
        )
        return startMotion(motion)
    }

    @JvmStatic
    @JvmOverloads
    fun wander(step: Int = 24, intervalTicks: Int = 6, durationTicks: Int = 200): WindowMotion? {
        stopMotion()
        val origin = position() ?: return null
        val bounds = bounds()
        val size = size()
        var x = origin.x
        var y = origin.y
        val motion = WindowMotion(
            "wander",
            intervalTicks,
            durationTicks,
            { _ ->
                x += randomOffset(step)
                y += randomOffset(step)
                val target = clamp(x, y, bounds, size)
                x = target.x
                y = target.y
                applyPosition(x, y)
            },
            { applyPosition(origin.x, origin.y) },
        )
        return startMotion(motion)
    }

    @JvmStatic
    @JvmOverloads
    fun bounce(speed: Int = 8, intervalTicks: Int = 1, durationTicks: Int = 200): WindowMotion? {
        stopMotion()
        val origin = position() ?: return null
        val bounds = bounds() ?: return null
        val size = size() ?: return null
        var x = origin.x
        var y = origin.y
        val velocity = speed.coerceAtLeast(1)
        var vx = if (ThreadLocalRandom.current().nextBoolean()) velocity else -velocity
        var vy = if (ThreadLocalRandom.current().nextBoolean()) velocity else -velocity
        val maxX = maxOf(bounds.x, bounds.right - size.width)
        val maxY = maxOf(bounds.y, bounds.bottom - size.height)
        val motion = WindowMotion(
            "bounce",
            intervalTicks,
            durationTicks,
            { _ ->
                x += vx
                y += vy
                if (x < bounds.x) {
                    x = bounds.x
                    vx = kotlin.math.abs(vx)
                } else if (x > maxX) {
                    x = maxX
                    vx = -kotlin.math.abs(vx)
                }
                if (y < bounds.y) {
                    y = bounds.y
                    vy = kotlin.math.abs(vy)
                } else if (y > maxY) {
                    y = maxY
                    vy = -kotlin.math.abs(vy)
                }
                applyPosition(x, y)
            },
            { applyPosition(origin.x, origin.y) },
        )
        return startMotion(motion)
    }

    @JvmStatic
    @JvmOverloads
    fun custom(
        intervalTicks: Int = 1,
        durationTicks: Int = 40,
        restore: Boolean = true,
        clampToBounds: Boolean = true,
        animator: WindowAnimator,
    ): WindowMotion? {
        stopMotion()
        val origin = position() ?: return null
        val bounds = bounds()
        val size = size()
        val motion = WindowMotion(
            "custom",
            intervalTicks,
            durationTicks,
            { frame ->
                val requested = animator.positionAt(frame, origin, bounds, size)
                val target = if (clampToBounds) {
                    clamp(requested.x, requested.y, bounds, size)
                } else {
                    requested
                }
                applyPosition(target.x, target.y)
            },
            {
                if (restore) {
                    applyPosition(origin.x, origin.y)
                }
            },
        )
        return startMotion(motion)
    }

    @JvmStatic
    fun stopMotion() {
        synchronized(motionLock) {
            activeMotion?.stop()
            activeMotion = null
        }
    }

    @JvmStatic
    fun isMoving(): Boolean = synchronized(motionLock) {
        activeMotion?.isRunning == true
    }

    @JvmStatic
    fun tickMotion() {
        val motion = synchronized(motionLock) { activeMotion } ?: return
        motion.advance()
        if (!motion.isRunning) {
            synchronized(motionLock) {
                if (activeMotion === motion) {
                    activeMotion = null
                }
            }
        }
    }

    private fun startMotion(motion: WindowMotion): WindowMotion {
        synchronized(motionLock) {
            activeMotion?.stop()
            activeMotion = motion
        }
        return motion
    }

    private fun clamp(x: Int, y: Int, bounds: WindowBounds?, size: WindowSize?): WindowPosition {
        if (bounds == null) {
            return WindowPosition(x, y)
        }
        val width = size?.width ?: 1
        val height = size?.height ?: 1
        val maxX = maxOf(bounds.x, bounds.right - width)
        val maxY = maxOf(bounds.y, bounds.bottom - height)
        return WindowPosition(
            x.coerceIn(bounds.x, maxX),
            y.coerceIn(bounds.y, maxY),
        )
    }

    private fun randomOffset(amplitude: Int): Int {
        val safe = amplitude.coerceIn(0, 100_000)
        if (safe == 0) {
            return 0
        }
        return ThreadLocalRandom.current().nextInt(safe * 2 + 1) - safe
    }

    private fun awtBounds(): WindowBounds? = runCatching {
        val rect = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        if (rect.width > 0 && rect.height > 0) {
            WindowBounds(rect.x, rect.y, rect.width, rect.height)
        } else {
            null
        }
    }.getOrNull()

    private fun applyPosition(x: Int, y: Int): Boolean {
        val handle = handle() ?: return false
        //? if >=26.3 {
        /*return SDLVideo.SDL_SetWindowPosition(handle, x, y)
        *///?} else {
        GLFW.glfwSetWindowPos(handle, x, y)
        return true
        //?}
    }

    private fun pushIcon(handle: Long, width: Int, height: Int, pixels: java.nio.ByteBuffer) {
        //? if >=26.3 {
        /*val surface = SDLSurface.SDL_CreateSurfaceFrom(
            width,
            height,
            SDLPixels.SDL_PIXELFORMAT_RGBA32,
            pixels,
            width * 4,
        )
        if (surface == null) {
            if (warnedIconUnavailable.compareAndSet(false, true)) {
                LOGGER.warn("Could not create an SDL surface for the window icon")
            }
            return
        }
        try {
            try {
                if (!SDLVideo.SDL_SetWindowIcon(handle, surface)) {
                    if (warnedIconUnavailable.compareAndSet(false, true)) {
                        LOGGER.warn("Window icon not supported on this platform")
                    }
                }
            } catch (t: Throwable) {
                if (warnedIconUnavailable.compareAndSet(false, true)) {
                    LOGGER.warn("Window icon not supported on this platform: {}", t.toString())
                }
            }
        } finally {
            SDLSurface.SDL_DestroySurface(surface)
        }
        *///?} else {
        val images = GLFWImage.malloc(1)
        try {
            images.position(0).width(width).height(height).pixels(pixels).position(0)
            try {
                GLFW.glfwSetWindowIcon(handle, images)
            } catch (t: Throwable) {
                if (warnedIconUnavailable.compareAndSet(false, true)) {
                    LOGGER.warn("Window icon not supported on this platform: {}", t.toString())
                }
            }
        } finally {
            images.free()
        }
        //?}
    }

    private fun handle(): Long? {
        //? if >=26.3 {
        /*val handle = runCatching {
            net.minecraft.client.MinecraftClient.getInstance().getWindow().handle()
        }.getOrDefault(0L)
        *///?} else {
        val handle = GLFW.glfwGetCurrentContext()
        //?}
        if (handle == 0L) {
            if (warnedNoHandle.compareAndSet(false, true)) {
                LOGGER.debug("Window not created yet, title/icon will apply once vanilla sets it")
            }
            return null
        }
        return handle
    }
}