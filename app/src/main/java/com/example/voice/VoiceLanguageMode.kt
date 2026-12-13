package com.example.voice

import java.util.Locale

enum class VoiceLanguageMode(
    val shortLabel: String,
    val bcp47Tag: String,
    val displayName: String
) {
    AUTO("Auto", "en-US", "Auto (EN / বাংলা)"),
    ENGLISH_US("EN", "en-US", "English (US)"),
    BENGALI_BD("বাং", "bn-BD", "বাংলা (BD)");

    fun next(): VoiceLanguageMode = when (this) {
        AUTO -> BENGALI_BD
        BENGALI_BD -> ENGLISH_US
        ENGLISH_US -> AUTO
    }

    fun recognitionLocaleTag(): String = when (this) {
        AUTO -> {
            val sysLang = Locale.getDefault().language
            if (sysLang == "bn") "bn-BD" else "en-US"
        }
        ENGLISH_US -> "en-US"
        BENGALI_BD -> "bn-BD"
    }
}

fun containsBengaliScript(text: String): Boolean {
    return text.any { ch -> ch in '\u0980'..'\u09FF' }
}
