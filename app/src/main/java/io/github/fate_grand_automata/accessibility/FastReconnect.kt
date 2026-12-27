package io.github.fate_grand_automata.accessibility

import kotlinx.coroutines.delay

internal suspend fun refreshRegisteredTapper(
    service: String,
    read: () -> String?,
    write: (String) -> Boolean,
    connected: () -> Boolean = { false },
): Boolean {
    val original = read() ?: return false
    val entries = original.split(':').toMutableList()
    val index = entries.indexOf(service)
    if (index < 0 || index != entries.lastIndexOf(service)) return false
    entries.removeAt(index)
    val remaining = entries.joinToString(":")
    fun restore(): Boolean {
        repeat(2) {
            val latest = read() ?: read() ?: return false
            if (latest == "null") return false
            val current = if (latest.isEmpty()) mutableListOf() else latest.split(':').toMutableList()
            if (service in current) return true
            current.add(index.coerceAtMost(current.size), service)
            val updated = current.joinToString(":")
            if (read() != latest) return@repeat
            if (write(updated) && read()?.split(':')?.contains(service) == true) return true
        }
        return false
    }

    if (connected() || read() != original) return false
    var restored = false
    try {
        if (!write(remaining)) return false
        delay(100)
    } finally {
        restored = restore()
    }
    return restored
}
