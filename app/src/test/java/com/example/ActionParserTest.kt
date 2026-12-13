package com.example

import com.example.ai.ActionType
import com.example.ai.ParsedAction
import com.example.voice.SpeechOutputManager
import com.example.voice.VoiceLanguageMode
import com.example.voice.containsBengaliScript
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionParserTest {

    @Test
    fun `action type resolves known and unknown values safely`() {
        assertEquals(ActionType.SET_REMINDER, ActionType.fromRaw("SET_REMINDER"))
        assertEquals(ActionType.CREATE_EVENT, ActionType.fromRaw("create_event"))
        assertEquals(ActionType.NONE, ActionType.fromRaw("UNKNOWN_TYPE"))
        assertEquals(ActionType.NONE, ActionType.fromRaw(null))
    }

    @Test
    fun `confirmation guardrail activates for call, draft message, and delete item`() {
        val reminder = ParsedAction(type = ActionType.SET_REMINDER, title = "Call Mom", dateTime = "8 PM")
        assertFalse(reminder.shouldRequireConfirmation())

        val call = ParsedAction(
            type = ActionType.CALL_CONTACT,
            target = "Mom",
            phoneNumber = com.example.ai.ActionParser.normalizePhone("+880 1712-345678")
        )
        assertTrue(call.shouldRequireConfirmation())
        assertEquals("+8801712345678", call.phoneNumber)

        val draft = ParsedAction(
            type = ActionType.DRAFT_MESSAGE,
            target = "Rafiq",
            content = "Running 10 minutes late",
            requiresConfirmation = false
        )
        assertTrue(draft.shouldRequireConfirmation())

        val delete = ParsedAction(
            type = ActionType.DELETE_ITEM,
            title = "milk",
            target = "reminder",
            requiresConfirmation = false
        )
        assertTrue(delete.shouldRequireConfirmation())
    }

    @Test
    fun `cleans markdown and json before speech synthesis`() {
        val raw = "**Sure!** Check [this link](https://example.com) and `code` ```json\n{\"a\":1}\n```"
        val cleaned = SpeechOutputManager.cleanTextForSpeech(raw)
        assertEquals("Sure! Check this link and code", cleaned)
    }

    @Test
    fun `detects bengali script and language cycling accurately`() {
        assertTrue(containsBengaliScript("কাল সকাল ৯টায় মিটিং সেট করো"))
        assertFalse(containsBengaliScript("Remind me tomorrow morning"))
        assertEquals(VoiceLanguageMode.BENGALI_BD, VoiceLanguageMode.AUTO.next())
        assertEquals(VoiceLanguageMode.ENGLISH_US, VoiceLanguageMode.BENGALI_BD.next())
        assertEquals(VoiceLanguageMode.AUTO, VoiceLanguageMode.ENGLISH_US.next())
    }
}
