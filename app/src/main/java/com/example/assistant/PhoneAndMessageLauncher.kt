package com.example.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log

private const val TAG = "PhoneAndMessageLauncher"

enum class MessageChannel {
    SMS,
    WHATSAPP
}

data class PickedContact(
    val displayName: String,
    val phoneNumber: String
)

object PhoneAndMessageLauncher {

    fun dialPhoneNumber(context: Context, phoneNumber: String): Result<String> {
        val clean = phoneNumber.trim()
        val uri = if (clean.isNotEmpty()) {
            Uri.parse("tel:${Uri.encode(clean)}")
        } else {
            Uri.parse("tel:")
        }
        val intent = Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Result.success(
                if (clean.isNotEmpty()) "Opened phone dialer for $clean"
                else "Opened phone dialer"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open dialer", e)
            Result.failure(IllegalStateException("No Phone Dialer app available on this device."))
        }
    }

    fun sendSms(context: Context, phoneNumber: String, messageBody: String): Result<String> {
        val clean = phoneNumber.trim()
        val uri = if (clean.isNotEmpty()) {
            Uri.parse("smsto:${Uri.encode(clean)}")
        } else {
            Uri.parse("smsto:")
        }
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Result.success(
                if (clean.isNotEmpty()) "Opened SMS composer for $clean"
                else "Opened SMS composer with your message"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open SMS composer", e)
            // Fallback to generic share sheet if no SMS app is present
            openShareChooser(context, messageBody, "Send message via")
        }
    }

    fun sendWhatsApp(context: Context, phoneNumber: String, messageBody: String): Result<String> {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        if (digitsOnly.length >= 7) {
            val waUri = Uri.parse(
                "https://api.whatsapp.com/send?phone=$digitsOnly&text=${Uri.encode(messageBody)}"
            )
            val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(waIntent)
                return Result.success("Opened WhatsApp chat for $phoneNumber")
            } catch (_: Exception) {
                // Try WhatsApp Business or fallback to browser/share
                val webIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(webIntent)
                    return Result.success("Opened WhatsApp link for $phoneNumber")
                } catch (_: Exception) {
                }
            }
        }

        val directSend = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, messageBody)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(directSend)
            Result.success("Opened WhatsApp to pick recipient")
        } catch (_: Exception) {
            openShareChooser(context, messageBody, "Send message via")
        }
    }

    private fun openShareChooser(context: Context, messageBody: String, title: String): Result<String> {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, messageBody)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            Result.success("Opened share sheet to send message")
        } catch (e: Exception) {
            Log.e(TAG, "No messaging or share app available", e)
            Result.failure(IllegalStateException("No SMS or messaging app found on this device."))
        }
    }

    fun extractPickedPhone(context: Context, dataUri: Uri): PickedContact? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        return try {
            context.contentResolver.query(dataUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    if (num.isNotBlank()) PickedContact(name.trim(), num.trim()) else null
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read picked contact URI", e)
            null
        }
    }
}
