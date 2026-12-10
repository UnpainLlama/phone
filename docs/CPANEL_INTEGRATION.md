# CPANEL shared-library integration

## Pinned contract

Phone consumes the CPANEL Android library from the Git submodule at `cpanel/`, pinned to upstream commit `02659d84b076e9f42cca451183280c79aae52e56` (CPANEL shared-library version `0.3.0`). Gradle includes only `:cpanel-contract` and `:cpanel-shared`; the panel application, demo participant and transport probes are not dependencies of Phone.

The app uses the upstream library's own:
- `CpanelGateApplication` for synchronous device-protected gate initialization in `attachBaseContext()`, before Android initializes app providers/components.
- `GateCallbacks` for the participant's declared alarm inventory and OFF/restore consequences.
- `CpanelGateActivity` for the actual launcher entry and the library's validated launcher-only NORMAL restoration.
- Merged manifest marker and signature-protected command receiver for CPANEL participant discovery, `REPORT_STATE` and `TURN_OFF`.

Phone does not copy the protocol receiver, GateRecord, acknowledgement journal, panel binding, state machine, OFF UI, restoration path or persisted NORMAL/OFF value.

## Phone participant implementation

- `PhoneApplication` extends `CpanelGateApplication` and registers `PhoneAppGateCallbacks`.
- `MainActivity` extends `CpanelGateActivity`; its normal UI is built in `onGateContentReady()`.
- `PhoneAppGateCallbacks.declaredAlarmInventory()` returns an empty set because this version has no Phone-owned AlarmManager alarms.
- `onTurnedOff()` and `onRestored()` are suspend callbacks with no-op app consequences because Phone has no owned scheduled work to cancel or re-register.
- CPANEL's library owns the persisted operating state and gate lifecycle. Phone does not persist or mirror NORMAL/OFF locally.

## Telecom-specific limitation — release blocker

Phone's `PhoneInCallService` is bound by Android Telecom while Phone is the default dialler. It remains declared, enabled and unmodified; it is not an app-owned service that Phone can safely disable as an OFF side effect. Disabling it could undermine the dialler role and system handling of calls.

The current CPANEL library base class closes tracked Activity instances when the gate is OFF. However, the shared library does not yet define or enforce OFF behavior for:
- OS-initiated `InCallService` binding and callbacks.
- Incoming-call notification creation and answer/decline actions.
- Calls already ringing, active, held or in a conference.
- Whether the in-call UI should be blocked, restricted or remain available for call safety.

Phone therefore does not claim that CPANEL OFF fully blocks Telecom behavior. Keep the service available for platform correctness and emergency/call safety. This unresolved contract must be agreed with CPANEL and verified on devices before the app is treated as a production participant.

## Other upstream implementation gaps

The CPANEL README currently marks these as outstanding:
- AlarmRegistry and the AlarmManager scheduling/cancellation adapter.
- WorkManager, service, receiver and other background-entry wrappers.
- Complete cleanup orchestration and the full recovery/receipt/coalescing protocol behavior.
- Backup/device-transfer exclusions, merged-manifest/static-analysis checks and the full Section 7 verification matrix.

Phone has no WorkManager workers, custom AlarmManager scheduling, or app-owned scheduled receivers/services in this build, so no adapter calls are fabricated. Future app-owned background work must wait for and use the matching CPANEL adapters; do not schedule it directly.

The current library source does not expose the configurable app-consequence metadata described elsewhere in the CPANEL documentation. Phone does not invent a parallel configuration API.

## Installation and testing

Clone Phone with submodules:

    git clone --recurse-submodules https://github.com/UnpainLlama/phone.git

The CI checkout initializes the pinned submodule automatically. For a pre-existing checkout:

    git submodule update --init --recursive

Install CPANEL and Phone using builds signed with the same certificate. CPANEL must be installed first because it owns the signature-level `com.unpainllama.cpanel.permission.CONTROL` permission. Confirm participant discovery and state reporting with the CPANEL panel build.

Required device tests still include:
- Confirmed NORMAL → TURN_OFF → own-launcher restoration → Confirmed NORMAL.
- Launch blocking from non-launcher intents while OFF.
- OFF transitions during idle, incoming ringing, dialing, active, held and conference calls.
- Telecom service binding, notifications and answer/decline actions during OFF.
- Process death, reboot/Direct Boot, OEM restrictions, storage failure and repeated restore/report cycles.

Do not treat successful CI compilation or the existing demo participant's test as proof of those physical-device acceptance cases.
