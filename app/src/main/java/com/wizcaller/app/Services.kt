package com.wizcaller.app

import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.InCallService
import android.widget.Toast

class WizCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart ?: "Unknown"
        val name = lookupName(number)

        val message = if (name != null) {
            "WizCaller: $name\n$number"
        } else {
            "WizCaller: Unknown\n$number"
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

        val response = CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }

    private fun lookupName(number: String): String? {
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            val cursor = contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null, null, null
            )
            cursor?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (e: Exception) {
            null
        }
    }
}

class WizInCallService : InCallService() {

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        val number = call.details.handle?.schemeSpecificPart ?: "Unknown"
        Toast.makeText(
            this,
            "WizCaller call: $number",
            Toast.LENGTH_LONG
        ).show()

        call.registerCallback(object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                val text = when (state) {
                    Call.STATE_RINGING -> "Incoming call"
                    Call.STATE_ACTIVE -> "Call active"
                    Call.STATE_DISCONNECTED -> "Call ended"
                    else -> "Call state: $state"
                }
                Toast.makeText(
                    this@WizInCallService, text, Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
}￼Enter
