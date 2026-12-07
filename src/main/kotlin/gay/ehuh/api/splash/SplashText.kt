package gay.ehuh.api.splash

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ThreadLocalRandom
import kotlin.math.roundToInt

object SplashText {
    private val lines = CopyOnWriteArrayList<net.minecraft.text.Text>()
    private const val VANILLA_YELLOW = 0xFFFF55

    @JvmStatic
    fun register(line: String) {
        val clean = line.trim()
        if (clean.isNotEmpty()) {
            lines += colored(clean, VANILLA_YELLOW)
        }
    }

    @JvmStatic
    fun register(vararg values: String) {
        for (value in values) {
            register(value)
        }
    }

    @JvmStatic
    fun register(values: Collection<String>) {
        for (value in values) {
            register(value)
        }
    }

    @JvmStatic
    fun register(line: net.minecraft.text.Text) {
        lines += line.copy()
    }

    @JvmStatic
    fun register(vararg values: net.minecraft.text.Text) {
        for (value in values) {
            register(value)
        }
    }

    @JvmStatic
    fun colored(line: String, rgb: Int): net.minecraft.text.Text {
        return net.minecraft.text.Text.literal(line).withColor(rgb and 0xFFFFFF)
    }

    @JvmStatic
    fun gradient(line: String, vararg colors: Int): net.minecraft.text.Text {
        if (line.isEmpty()) {
            return net.minecraft.text.Text.literal("")
        }
        val palette = if (colors.isEmpty()) intArrayOf(VANILLA_YELLOW) else colors.map { it and 0xFFFFFF }.toIntArray()
        if (line.length == 1 || palette.size == 1) {
            return colored(line, palette.first())
        }
        val out = net.minecraft.text.Text.empty()
        val chars = line.toCharArray()
        val last = chars.lastIndex.toDouble()
        for (i in chars.indices) {
            val t = i / last
            out.append(net.minecraft.text.Text.literal(chars[i].toString()).withColor(mix(palette, t)))
        }
        return out
    }

    @JvmStatic
    fun load(path: Path) {
        val text = Files.readString(path, StandardCharsets.UTF_8).removePrefix("\uFEFF")
        text.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isNotEmpty() && !line.startsWith("#")) {
                lines += colored(line, VANILLA_YELLOW)
            }
        }
    }

    @JvmStatic
    fun unregister(line: String) {
        lines.removeIf { it.string == line.trim() }
    }

    @JvmStatic
    fun clear() {
        lines.clear()
    }

    @JvmStatic
    fun entries(): List<net.minecraft.text.Text> = lines.map { it.copy() }

    @JvmStatic
    fun isEmpty(): Boolean = lines.isEmpty()

    @JvmStatic
    fun pick(): net.minecraft.text.Text? {
        if (lines.isEmpty()) {
            return null
        }
        return lines[ThreadLocalRandom.current().nextInt(lines.size)].copy()
    }

    private fun mix(colors: IntArray, t: Double): Int {
        if (colors.size == 1) return colors[0]
        val scaled = t.coerceIn(0.0, 1.0) * (colors.size - 1)
        val idx = scaled.toInt().coerceIn(0, colors.size - 2)
        val local = scaled - idx
        return lerp(colors[idx], colors[idx + 1], local)
    }

    private fun lerp(a: Int, b: Int, t: Double): Int {
        val ar = (a shr 16) and 0xFF
        val ag = (a shr 8) and 0xFF
        val ab = a and 0xFF
        val br = (b shr 16) and 0xFF
        val bg = (b shr 8) and 0xFF
        val bb = b and 0xFF
        val r = (ar + (br - ar) * t).roundToInt()
        val g = (ag + (bg - ag) * t).roundToInt()
        val bl = (ab + (bb - ab) * t).roundToInt()
        return (r shl 16) or (g shl 8) or bl
    }
}