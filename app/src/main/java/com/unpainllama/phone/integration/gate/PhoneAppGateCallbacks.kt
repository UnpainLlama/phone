package com.unpainllama.phone.integration.gate

import com.unpainllama.cpanel.shared.AlarmIdentity
import com.unpainllama.cpanel.shared.GateCallbacks

/**
 * Phone has no app-owned scheduled background work in this build.
 *
 * Android Telecom is a system-managed service contract, not an app-owned
 * AlarmManager/WorkManager job. These callbacks deliberately do not stop or
 * disable PhoneInCallService because doing so could break the system dialler
 * role and the handling of calls already in progress.
 */
internal class PhoneAppGateCallbacks : GateCallbacks {

    override fun declaredAlarmInventory(): Set<AlarmIdentity> = emptySet()

    override suspend fun onTurnedOff() {
        // No Phone-owned alarms, workers or durable background tasks exist yet.
        // CPANEL owns the durable operating state and its gate transitions.
    }

    override suspend fun onRestored() {
        // There is no Phone-owned scheduled work to re-register in this build.
    }
}
