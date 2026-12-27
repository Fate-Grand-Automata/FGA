package io.github.fate_grand_automata.accessibility

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FastReconnectTest {
    @Test
    fun preservesNewEntriesWhileRestoringOriginalPosition() = runBlocking {
        var list = "a:fga:b"
        val result = refreshRegisteredTapper("fga", { list }, {
            list = if (it == "a:b") "a:b:c" else it
            true
        })
        assertTrue(result)
        assertEquals("a:fga:b:c", list)
    }

    @Test
    fun skipsConnectedMissingDuplicateAndChangedRegistrations() = runBlocking {
        val fail: (String) -> Boolean = { error("Unexpected write") }
        assertFalse(refreshRegisteredTapper("fga", { "fga" }, fail) { true })
        assertFalse(refreshRegisteredTapper("fga", { "a:b" }, fail))
        assertFalse(refreshRegisteredTapper("fga", { "fga:a:fga" }, fail))
        val changes = listOf("a:fga", "a:fga:b").iterator()
        assertFalse(refreshRegisteredTapper("fga", changes::next, fail))
    }

    @Test
    fun restoresEvenWhenWaitIsCancelled() = runBlocking {
        var list = "fga"
        val task = launch(start = CoroutineStart.UNDISPATCHED) {
            refreshRegisteredTapper("fga", { list }, {
                list = it
                true
            })
        }
        assertEquals("", list)
        task.cancelAndJoin()
        assertEquals("fga", list)
    }
}
