package com.example.ai

enum class ActionType(val label: String) {
    SET_REMINDER("Reminder"),
    CREATE_EVENT("Calendar Event"),
    CREATE_NOTE("Note"),
    OPEN_APP_OR_LINK("Open Link / App"),
    SEARCH_INFO("Web Search"),
    DRAFT_MESSAGE("Message Draft"),
    CALL_CONTACT("Phone Call"),
    DELETE_ITEM("Delete Item"),
    NONE("Conversation");

    companion object {
        fun fromRaw(raw: String?): ActionType {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
        }
    }
}

enum class ActionExecutionState {
    NONE,
    AUTO_EXECUTED,
    PENDING_CONFIRMATION,
    CONFIRMED,
    CANCELLED
}

data class ParsedAction(
    val type: ActionType = ActionType.NONE,
    val title: String = "",
    val content: String = "",
    val dateTime: String = "",
    val target: String = "",
    val phoneNumber: String = "",
    val requiresConfirmation: Boolean = false
) {
    val isActionable: Boolean
        get() = type != ActionType.NONE

    fun shouldRequireConfirmation(): Boolean {
        return when (type) {
            ActionType.DRAFT_MESSAGE,
            ActionType.CALL_CONTACT,
            ActionType.DELETE_ITEM -> true
            ActionType.NONE -> false
            else -> requiresConfirmation
        }
    }
}

data class AssistantTurnResult(
    val reply: String,
    val action: ParsedAction,
    val transcript: String = ""
)
