package me.grookee.focus.data

import me.grookee.focus.service.violation.ViolationStore
import java.util.UUID

class ViolationTracker(
    private val uuid: UUID,
    private val storeProvider: () -> ViolationStore,
) {

    fun recordViolation(checkName: String): Int {
        return storeProvider().increment(uuid, checkName)
    }

    fun countFor(checkName: String): Int = storeProvider().get(uuid, checkName)

    fun totalViolations(): Int = snapshot().values.sum()

    fun clear() {
        storeProvider().reset(uuid)
    }

    fun snapshot(): Map<String, Int> = storeProvider().snapshot(uuid)
}
