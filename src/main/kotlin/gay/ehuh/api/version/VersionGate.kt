package gay.ehuh.api.version

import net.fabricmc.loader.api.FabricLoader

object VersionGate {
    private val NUMBER = Regex("\\d+")

    @JvmStatic
    fun raw(): String = FabricLoader.getInstance().rawGameVersion

    @JvmStatic
    fun atLeast(target: String): Boolean = compare(raw(), target) >= 0

    @JvmStatic
    fun olderThan(target: String): Boolean = compare(raw(), target) < 0

    @JvmStatic
    fun matches(target: String): Boolean = compare(raw(), target) == 0

    @JvmStatic
    fun parts(version: String): List<Int> = NUMBER.findAll(version)
        .map { it.value.toIntOrNull() ?: 0 }
        .toList()

    private fun compare(left: String, right: String): Int {
        val a = parts(left)
        val b = parts(right)
        require(a.isNotEmpty()) { "left version has no numbers: $left" }
        require(b.isNotEmpty()) { "right version has no numbers: $right" }
        val length = maxOf(a.size, b.size)
        for (i in 0 until length) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) {
                return av.compareTo(bv)
            }
        }
        return 0
    }
}