package gay.ehuh.api.event

import java.util.concurrent.CopyOnWriteArrayList

class Event<T> {
    private val listeners = CopyOnWriteArrayList<(T) -> Unit>()

    fun register(listener: (T) -> Unit): (T) -> Unit {
        listeners += listener
        return listener
    }

    fun unregister(listener: (T) -> Unit) {
        listeners.remove(listener)
    }

    fun invoke(value: T) {
        for (listener in listeners) {
            listener(value)
        }
    }

    fun clear() {
        listeners.clear()
    }

    fun isEmpty(): Boolean = listeners.isEmpty()
}