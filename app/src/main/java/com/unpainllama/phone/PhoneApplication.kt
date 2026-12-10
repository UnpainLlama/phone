package com.unpainllama.phone

import com.unpainllama.cpanel.shared.CpanelGateApplication
import com.unpainllama.cpanel.shared.GateCallbacks
import com.unpainllama.phone.integration.gate.PhoneAppGateCallbacks

/**
 * Initializes the CPANEL shared gate in attachBaseContext, before app
 * components can start. CPANEL owns all persisted NORMAL/OFF state.
 */
class PhoneApplication : CpanelGateApplication() {
    override fun createGateCallbacks(): GateCallbacks = PhoneAppGateCallbacks()
}
