package com.example.ai

import android.util.Log
import org.json.JSONObject

private const val TAG = "ActionParser"
private val PHONE_LIKE_REGEX = Regex("^[+\\d][\\d\\s\\-()]{4,}$")

object ActionParser {

    fun parseStructuredResponse(rawJson: String): AssistantTurnResult {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return AssistantTurnResult(
                reply = "I didn't receive a response. Please try again.",
                action = ParsedAction()
            )
        }

        return try {
            val root = JSONObject(trimmed)
            val reply = root.optString("reply").trim().ifEmpty { "Done." }
            val transcript = root.optString("transcript").trim()
            val actionObj = root.optJSONObject("action")
            val action = if (actionObj != null) {
                val type = ActionType.fromRaw(actionObj.optString("type"))
                val title = actionObj.optString("title").trim()
                val content = actionObj.optString("content").trim()
                val dateTime = actionObj.optString("datetime").trim()
                val target = actionObj.optString("target").trim()
                val explicitPhone = actionObj.optString("phoneNumber").trim()
                val resolvedPhone = when {
                    explicitPhone.isNotEmpty() -> normalizePhone(explicitPhone)
                    PHONE_LIKE_REGEX.matches(target) -> normalizePhone(target)
                    else -> ""
                }
                val reqConfirm = actionObj.optBoolean("requiresConfirmation", false)
                ParsedAction(
                    type = type,
                    title = title,
                    content = content,
                    dateTime = dateTime,
                    target = target,
                    phoneNumber = resolvedPhone,
                    requiresConfirmation = reqConfirm ||
                        type == ActionType.DRAFT_MESSAGE ||
                        type == ActionType.CALL_CONTACT ||
                        type == ActionType.DELETE_ITEM
                )
            } else {
                ParsedAction()
            }
            AssistantTurnResult(reply = reply, action = action, transcript = transcript)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse JSON response: $trimmed", e)
            AssistantTurnResult(
                reply = trimmed,
                action = ParsedAction()
            )
        }
    }

    fun normalizePhone(raw: String): String {
        val cleaned = raw.trim().filter { it.isDigit() || it == '+' }
        return if (cleaned.count { it.isDigit() } >= 3) cleaned else ""
    }
}
