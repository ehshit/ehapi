package gay.ehuh.api.pick

import java.time.LocalDate

object DailyPick {
    private const val OFFSET = -3750763034362895579L
    private const val PRIME = 1099511628211L

    @JvmStatic
    @JvmOverloads
    fun <T> oneOf(key: String, values: List<T>, date: LocalDate = LocalDate.now()): T? {
        if (values.isEmpty()) {
            return null
        }
        return values[index(key, values.size, date)]
    }

    @JvmStatic
    fun <T> oneOf(key: String, vararg values: T): T? = oneOf(key, values.toList())

    @JvmStatic
    @JvmOverloads
    fun index(key: String, size: Int, date: LocalDate = LocalDate.now()): Int {
        require(size > 0) { "size must be positive" }
        return Math.floorMod(hash(key, date), size)
    }

    @JvmStatic
    @JvmOverloads
    fun seed(key: String, date: LocalDate = LocalDate.now()): Long = hash(key, date)

    private fun hash(key: String, date: LocalDate): Long {
        var value = OFFSET
        val input = "$key|${date.toEpochDay()}"
        for (ch in input) {
            value = (value xor ch.code.toLong()) * PRIME
        }
        return value xor value.ushr(33)
    }
}