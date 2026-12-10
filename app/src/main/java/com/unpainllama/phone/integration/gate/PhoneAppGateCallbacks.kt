package com.unpainllama.phone.integration.gate

/**
 * App-owned callback responsibilities kept separate from the future CPANEL adapter.
 *
 * This class does not own operating state, gate persistence, protocol handling,
 * background scheduling, an OFF screen, or a restoration entry point.
 */
internal class PhoneAppGateCallbacks {

    fun onTurnedOff() {
        // No Phone-owned background work or durable call data exists in this release.
        // Keypad state is transient and is managed by the Activity SavedStateHandle.
    }

    fun onRestored() {
        // No managed work needs re-registering in this release.
        // Future work must use the production CPANEL adapters.
    }
}
