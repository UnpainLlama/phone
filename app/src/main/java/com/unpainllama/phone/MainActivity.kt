package com.unpainllama.phone

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds.Phone as ContactPhone
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.unpainllama.phone.presentation.screens.PhoneApp
import com.unpainllama.phone.presentation.theme.PhoneTheme
import com.unpainllama.phone.presentation.viewmodel.PhoneViewModel

class MainActivity : ComponentActivity() {

    private val phoneViewModel: PhoneViewModel by viewModels()

    private val contactPicker = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val contactUri = result.data?.data ?: return@registerForActivityResult
        val selectedNumber = runCatching {
            contentResolver.query(
                contactUri,
                arrayOf(ContactPhone.NUMBER),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()

        if (selectedNumber.isNullOrBlank()) {
            phoneViewModel.onContactPickFailed()
        } else {
            phoneViewModel.onContactPicked(selectedNumber)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PhoneTheme {
                PhoneApp(
                    viewModel = phoneViewModel,
                    onDial = ::openSystemDialler,
                    onPickContact = ::launchContactPicker
                )
            }
        }
    }

    private fun launchContactPicker() {
        val intent = Intent(Intent.ACTION_PICK, ContactPhone.CONTENT_URI)
        contactPicker.launch(intent)
    }

    private fun openSystemDialler(number: String) {
        val intent = Intent(
            Intent.ACTION_DIAL,
            Uri.fromParts("tel", number, null)
        )
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            phoneViewModel.onDiallerUnavailable()
        }
    }
}
