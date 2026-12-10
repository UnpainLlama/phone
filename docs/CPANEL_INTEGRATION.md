# CPANEL integration notes

## Current boundary

Phone does not implement CPANEL enforcement and must not create a second NORMAL/OFF source of truth. The CPANEL repository currently exposes a protected-receiver transport probe/prototype, not the production shared-library callback and adapter API required by Phone.

Phone retains a narrow `PhoneAppGateCallbacks` boundary with app-owned consequences. There are no Phone-owned gate records, protocol receivers, acknowledgement journals, panel bindings, alarm registries, independent restoration flows, OFF screen, AlarmManager jobs or WorkManager jobs.

## App-owned responsibilities

The app has no Phone-owned scheduled jobs to cancel or restore. Contacts and call-history reads are foreground provider queries. Favorite references are local display state.

Android Telecom requires a system-bound `InCallService` for a genuine default dialler. Android binds it for incoming and ongoing calls; it must remain declared and usable while Phone holds the dialler role. Disabling or hiding this service can cause Android to revoke the role and fall back to the preloaded dialler.

This creates a CPANEL integration point that must be resolved against the production library contract: the library must define how its OFF policy applies to OS-initiated Telecom service bindings and existing calls without breaking Android's mandatory dialler role, emergency-call handling or user safety. Phone must not invent a second gate flag, silently disable the service, or claim that this interaction is already enforced.

## Required integration steps when the production library API is available

1. Extend the production library's required Application base class and initialize it at the documented early lifecycle point.
2. Implement the exact production callback interface and register it before any Phone-managed work is created.
3. Mark the actual launcher Activity as required by the library's deliberate-launch validation.
4. Supply the configured app-specific consequence string through the library API.
5. Route future managed jobs only through supported CPANEL scheduling/cancellation adapters.
6. Explicitly define and test OFF semantics for Telecom-bound incoming call events, active call UI, notifications and calls already in progress. Preserve platform emergency handling and avoid breaking the ROLE_DIALER eligibility contract.
7. Test a transition to OFF while idle, ringing, dialing, active, on hold and in a second-call/conference state, then test restoration.

## Current user-visible consequence description

Phone's app-owned launch and dialler UI may be subject to the eventual CPANEL app policy. Android owns the Telecom service and system call lifecycle; Phone does not currently claim a complete CPANEL OFF-mode guarantee for calls or OS-bound Telecom callbacks. This must be settled with the production shared-library contract before release.

## Prohibited duplicate implementations

- No local persisted NORMAL/OFF state.
- No independent TURN_OFF receiver or remote restore path.
- No alternate OFF screen or restore action.
- No widget, notification or deep-link restoration bypass.
- No copied shared-library state in preferences or Room.
- No direct AlarmManager or WorkManager scheduling for managed work.
