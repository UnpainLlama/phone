package com.unpainllama.phone

import android.Manifest
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.widget.Toast
import com.unpainllama.cpanel.shared.CpanelGate
import com.unpainllama.cpanel.shared.CpanelGateActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.unpainllama.phone.domain.model.DialNumber
import com.unpainllama.phone.domain.model.UssdCode
import com.unpainllama.phone.presentation.navigation.PhoneTab
import com.unpainllama.phone.presentation.screens.InCallActivity
import com.unpainllama.phone.presentation.screens.PhoneApp
import com.unpainllama.phone.presentation.theme.PhoneTheme
import com.unpainllama.phone.presentation.viewmodel.PhoneViewModel

class MainActivity : CpanelGateActivity() {

    private val phoneViewModel: PhoneViewModel by viewModels()

    private var isDefaultDialer by mutableStateOf(false)
    private var canReadContacts by mutableStateOf(false)
    private var canReadCallLog by mutableStateOf(false)
    private var refreshDataToken by mutableStateOf(0)
    private var pendingNumber: String? = null
    private var pendingUssdCode: UssdCode? = null

    private val roleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshRoleAndPermissions()
        if (isDefaultDialer) requestIncomingCallPermissions()
    }

    private val dataPermissionsRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshRoleAndPermissions()
    }

    private val callPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val number = pendingNumber
        val ussd = pendingUssdCode
        pendingNumber = null
        pendingUssdCode = null

        when {
            !granted -> phoneViewModel.showError("Phone permission is required to place calls and send USSD requests.")
            ussd != null -> executeUssdRequest(ussd)
            number != null -> placeTelecomCall(number)
        }
    }

    private val notificationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) requestFullScreenIntentAccessIfNeeded()
    }

    override fun onGateContentReady(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        refreshRoleAndPermissions()
        consumeDialIntent(intent)

        setContent {
            PhoneTheme {
                PhoneApp(
                    viewModel = phoneViewModel,
                    isDefaultDialer = isDefaultDialer,
                    canReadContacts = canReadContacts,
                    canReadCallLog = canReadCallLog,
                    refreshDataToken = refreshDataToken,
                    onDial = ::dialNumber,
                    onRequestDefaultDialer = ::requestDefaultDialer,
                    onRequestDataAccess = ::requestDataAccess,
                    onAddContact = ::addContact,
                    onSendMessage = ::sendMessage,
                    onOpenVoicemail = ::openVoicemail
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // CPANEL restores an OFF app asynchronously only after validating the
        // deliberate launcher launch. Do not run Phone UI startup work before
        // the library has opened the gate.
        if (CpanelGate.isOff()) return
        refreshRoleAndPermissions()
        refreshDataToken += 1
        if (isDefaultDialer) requestIncomingCallPermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (CpanelGate.isOff()) return
        consumeDialIntent(intent)
    }

    private fun consumeDialIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_DIAL) {
            intent.data?.schemeSpecificPart?.takeIf { it.isNotBlank() }?.let(phoneViewModel::replaceNumber)
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_KEYPAD, false) == true) {
            phoneViewModel.selectTab(PhoneTab.Keypad)
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_CONTACTS, false) == true) {
            phoneViewModel.selectTab(PhoneTab.Contacts)
        }
    }

    private fun refreshRoleAndPermissions() {
        isDefaultDialer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            telecomManager().defaultDialerPackage == packageName
        }
        canReadContacts = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        canReadCallLog = checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestDefaultDialer() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager == null || !roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                Toast.makeText(this, "The dialler role is not available on this device.", Toast.LENGTH_LONG).show()
                return
            }
            roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
        }
        roleRequest.launch(intent)
    }

    private fun requestDataAccess() {
        val permissions = buildList {
            if (!canReadContacts) add(Manifest.permission.READ_CONTACTS)
            if (isDefaultDialer && !canReadCallLog) add(Manifest.permission.READ_CALL_LOG)
        }
        if (permissions.isNotEmpty()) dataPermissionsRequest.launch(permissions.toTypedArray())
    }

    private fun requestIncomingCallPermissions() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val prefs = getSharedPreferences("phone_permission_prompts", MODE_PRIVATE)
            if (prefs.getBoolean("notification_prompt_shown", false)) return
            prefs.edit().putBoolean("notification_prompt_shown", true).apply()
            notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        requestFullScreenIntentAccessIfNeeded()
    }

    private fun requestFullScreenIntentAccessIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val notificationManager = getSystemService(android.app.NotificationManager::class.java)
        if (notificationManager.canUseFullScreenIntent()) return

        val prefs = getSharedPreferences("phone_permission_prompts", MODE_PRIVATE)
        if (prefs.getBoolean("full_screen_prompt_shown", false)) return
        prefs.edit().putBoolean("full_screen_prompt_shown", true).apply()

        val settingsIntent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
            .setData(Uri.parse("package:$packageName"))
        runCatching { startActivity(settingsIntent) }
    }

    private fun dialNumber(number: String) {
        val normalized = DialNumber.parse(number)?.value ?: return
        val ussd = UssdCode.parse(normalized)

        if (!isDefaultDialer) {
            val defaultPackage = telecomManager().defaultDialerPackage
            val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", normalized, null))
            if (!defaultPackage.isNullOrBlank() && defaultPackage != packageName) intent.setPackage(defaultPackage)
            try {
                startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                phoneViewModel.showError("No compatible dialler is available.")
            }
            return
        }

        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            pendingUssdCode = ussd
            pendingNumber = if (ussd == null) normalized else null
            callPermissionRequest.launch(Manifest.permission.CALL_PHONE)
            return
        }

        if (ussd != null) executeUssdRequest(ussd) else placeTelecomCall(normalized)
    }

    private fun executeUssdRequest(code: UssdCode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            !packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_RADIO_ACCESS)
        ) {
            // Older releases and devices without a cellular radio let Telecom interpret
            // the supplementary-service sequence instead of pretending it was a normal call.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                runCatching {
                    telecomManager().placeCall(Uri.fromParts("tel", code.value, null), Bundle())
                    startActivity(Intent(this, InCallActivity::class.java))
                }.onFailure {
                    phoneViewModel.onUssdError(
                        code.value,
                        "This device cannot send USSD requests through its telephony service."
                    )
                }
            } else {
                phoneViewModel.onUssdError(
                    code.value,
                    "This device does not expose a cellular radio for USSD requests."
                )
            }
            return
        }

        val telephonyManager = getSystemService(TelephonyManager::class.java)
        phoneViewModel.onUssdStarted(code.value)
        try {
            // The unqualified TelephonyManager uses Android's current default subscription.
            telephonyManager.sendUssdRequest(
                code.value,
                object : TelephonyManager.UssdResponseCallback() {
                    override fun onReceiveUssdResponse(
                        telephonyManager: TelephonyManager,
                        request: String,
                        response: CharSequence
                    ) {
                        phoneViewModel.onUssdResponse(request, response.toString())
                    }

                    override fun onReceiveUssdResponseFailed(
                        telephonyManager: TelephonyManager,
                        request: String,
                        failureCode: Int
                    ) {
                        val message = when (failureCode) {
                            TelephonyManager.USSD_ERROR_NOT_ALLOWED ->
                                "Android or your carrier does not allow this USSD operation. Some call-forwarding commands are restricted."
                            TelephonyManager.USSD_ERROR_SERVICE_UNAVAIL ->
                                "The mobile-network USSD service is unavailable."
                            TelephonyManager.USSD_RETURN_FAILURE ->
                                "The mobile network could not complete this USSD request."
                            else -> "The USSD request failed (code $failureCode)."
                        }
                        phoneViewModel.onUssdError(request, message)
                    }
                },
                Handler(Looper.getMainLooper())
            )
        } catch (_: SecurityException) {
            phoneViewModel.onUssdError(code.value, "Android denied permission to send this USSD request.")
        } catch (_: UnsupportedOperationException) {
            phoneViewModel.onUssdError(code.value, "USSD is not supported by this device.")
        } catch (_: IllegalArgumentException) {
            phoneViewModel.onUssdError(code.value, "The USSD command was rejected as invalid.")
        }
    }

    private fun placeTelecomCall(number: String) {
        try {
            telecomManager().placeCall(Uri.fromParts("tel", number, null), Bundle())
            startActivity(Intent(this, InCallActivity::class.java))
        } catch (_: SecurityException) {
            phoneViewModel.showError("Android did not grant permission to place this call.")
        } catch (_: RuntimeException) {
            phoneViewModel.showError("The call could not be started on this device.")
        }
    }

    private fun addContact() {
        val intent = Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE)
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "No contacts app is available.", Toast.LENGTH_SHORT).show() }
    }

    private fun sendMessage(number: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "No messaging app is available.", Toast.LENGTH_SHORT).show() }
    }

    private fun openVoicemail(uri: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "This voicemail cannot be opened by another app.", Toast.LENGTH_SHORT).show() }
    }

    private fun telecomManager(): TelecomManager = getSystemService(TelecomManager::class.java)

    companion object {
        const val EXTRA_OPEN_KEYPAD = "open_keypad"
        const val EXTRA_OPEN_CONTACTS = "open_contacts"
    }
}
