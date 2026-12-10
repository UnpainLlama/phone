# CPANEL integration notes

## Current boundary

Phone does not implement CPANEL enforcement. The project contains no local NORMAL/OFF state, GateRecord, AckJournal, PanelBindingRecord, AlarmRegistry, protocol receiver, acknowledgement journal, panel binding, OFF screen or restoration mechanism.

The current CPANEL repository includes a protected-receiver transport probe. Its gate-library module is a prototype and does not yet expose the production participating-app callback and adapter API required by Phone. This app therefore does not invent a compile-time API or add a temporary gate implementation.

## App-owned callback responsibilities

PhoneAppGateCallbacks isolates the two app-specific responsibilities described in the CPANEL integration requirements:

- onTurnedOff(): this increment has no app-owned background work or durable call records to stop or flush. The only transient UI value is held in SavedStateHandle.
- onRestored(): there is no managed work to re-register in this increment.

These are provisional app-owned methods, not a replacement callback contract. When the production library API is available, add a narrow adapter implementing the actual library contract and delegate to these methods.

## Future integration points

1. Extend the production library's base Application class and perform its required early initialization.
2. Register the app callback implementation at the timing required by the library, before any managed work is registered.
3. Mark the actual launcher Activity as required by the library's deliberate-launch validation.
4. Supply the app-specific consequence string resource through the library's supported configuration API.
5. Route any future Phone-owned scheduled or background work only through the production library's supported adapters.
6. Let the shared library provide the common OFF screen, gate enforcement and validated launcher restoration.

## Background-work policy

Phone currently schedules no alarms or WorkManager jobs and runs no app-owned service or receiver. Do not add direct AlarmManager or WorkManager scheduling for managed tasks. If future work needs cancellation, it must cooperate with the library adapter cancellation path and propagate coroutine cancellation.

## App-specific OFF consequence

While Phone is OFF, users cannot start a new dialler hand-off from Phone. Calls already handed to Android's system phone app are owned by that separate app and are outside Phone's control. This increment has no app-managed background work.

## Explicit non-goals

- Do not create an app-local persisted operating state.
- Do not implement a TURN_OFF receiver or independent remote restoration path.
- Do not provide an alternative OFF screen or restore action.
- Do not permit widgets, notifications, deep links or background intents to reopen Phone around the library gate.
- Do not copy shared-library records into app preferences or Room.
