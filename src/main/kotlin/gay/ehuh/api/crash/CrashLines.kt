package gay.ehuh.api.crash

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ThreadLocalRandom

object CrashLines {
    private val lines = CopyOnWriteArrayList<String>()

    @JvmStatic
    fun register(line: String) {
        val clean = line.trim()
        if (clean.isNotEmpty()) {
            lines += clean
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
    fun unregister(line: String) {
        lines.remove(line.trim())
    }

    @JvmStatic
    fun clear() {
        lines.clear()
    }

    @JvmStatic
    fun entries(): List<String> = lines.toList()

    @JvmStatic
    fun isEmpty(): Boolean = lines.isEmpty()

    @JvmStatic
    fun pick(): String? {
        if (lines.isEmpty()) {
            return null
        }
        return lines[ThreadLocalRandom.current().nextInt(lines.size)]
    }
}