package com.team0.queuecare.i18n

import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.Token

object SpeechLocalizer {

    private val bnLetters = mapOf(
        'A' to "এ", 'B' to "বি", 'C' to "সি", 'D' to "ডি", 'E' to "ই",
        'F' to "এফ", 'G' to "জি", 'H' to "এইচ", 'I' to "আই", 'J' to "জে",
        'K' to "কে", 'L' to "এল", 'M' to "এম", 'N' to "এন", 'O' to "ও",
        'P' to "পি", 'Q' to "কিউ", 'R' to "আর", 'S' to "এস", 'T' to "টি",
        'U' to "ইউ", 'V' to "ভি", 'W' to "ডব্লিউ", 'X' to "এক্স", 'Y' to "ওয়াই",
        'Z' to "জেড",
    )

    private val bnDigits = mapOf(
        '0' to "শূন্য", '1' to "এক", '2' to "দুই", '3' to "তিন", '4' to "চার",
        '5' to "পাঁচ", '6' to "ছয়", '7' to "সাত", '8' to "আট", '9' to "নয়",
    )

    private val hiLetters = mapOf(
        'A' to "ए", 'B' to "बी", 'C' to "सी", 'D' to "डी", 'E' to "ई",
        'F' to "एफ", 'G' to "जी", 'H' to "एच", 'I' to "आई", 'J' to "जे",
        'K' to "के", 'L' to "एल", 'M' to "एम", 'N' to "एन", 'O' to "ओ",
        'P' to "पी", 'Q' to "क्यू", 'R' to "आर", 'S' to "एस", 'T' to "टी",
        'U' to "यू", 'V' to "वी", 'W' to "डब्ल्यू", 'X' to "एक्स", 'Y' to "वाई",
        'Z' to "ज़ेड",
    )

    private val hiDigits = mapOf(
        '0' to "शून्य", '1' to "एक", '2' to "दो", '3' to "तीन", '4' to "चार",
        '5' to "पाँच", '6' to "छह", '7' to "सात", '8' to "आठ", '9' to "नौ",
    )

    fun spellTokenForSpeech(tokenCode: String, language: AppLanguage = AppLanguage.EN): String {
        val clean = tokenCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (clean.isEmpty()) return ""
        return when (language) {
            AppLanguage.EN -> clean.map { it.toString() }.joinToString(" ")
            AppLanguage.BN -> speakCharsNatural(clean, bnLetters, bnDigits)
            AppLanguage.HI -> speakCharsNatural(clean, hiLetters, hiDigits)
        }
    }

    private fun speakCharsNatural(
        clean: String,
        letterMap: Map<Char, String>,
        digitMap: Map<Char, String>,
    ): String {
        val letters = clean.takeWhile { it.isLetter() }
        val digits = clean.drop(letters.length)
        val spokenLetters = letters.mapNotNull { letterMap[it] ?: it.toString() }.joinToString(" ")
        val spokenDigits = digits.map { ch ->
            digitMap[ch] ?: letterMap[ch] ?: ch.toString()
        }.joinToString(" ")
        return listOf(spokenLetters, spokenDigits).filter { it.isNotBlank() }.joinToString(", ")
    }

    fun localizeDepartmentName(departmentId: String, rawName: String, language: AppLanguage): String {
        if (language == AppLanguage.EN) return rawName
        val key = departmentId.lowercase()
        val lowerName = rawName.trim().lowercase()
        return when {
            key == "dept-med" || lowerName == "general medicine" -> when (language) {
                AppLanguage.BN -> "জেনারেল মেডিসিন বিভাগ"
                AppLanguage.HI -> "जनरल मेडिसिन विभाग"
                AppLanguage.EN -> rawName
            }
            key == "dept-ped" || lowerName == "pediatrics" -> when (language) {
                AppLanguage.BN -> "শিশু বিভাগ"
                AppLanguage.HI -> "बाल रोग विभाग"
                AppLanguage.EN -> rawName
            }
            key == "dept-ort" || lowerName == "orthopedics" -> when (language) {
                AppLanguage.BN -> "অস্থি বিভাগ"
                AppLanguage.HI -> "हड्डी रोग विभाग"
                AppLanguage.EN -> rawName
            }
            key == "dept-ent" || lowerName == "ent" -> when (language) {
                AppLanguage.BN -> "নাক কান গলা বিভাগ"
                AppLanguage.HI -> "ई एन टी, नाक कान गला विभाग"
                AppLanguage.EN -> rawName
            }
            key == "dept-car" || lowerName == "cardiology" -> when (language) {
                AppLanguage.BN -> "হৃদরোগ বিভাগ"
                AppLanguage.HI -> "हृदय रोग विभाग"
                AppLanguage.EN -> rawName
            }
            else -> rawName
        }
    }

    fun localizeCounterForSpeech(counterName: String, language: AppLanguage): String {
        val trimmed = counterName.trim()
        if (language == AppLanguage.EN) return trimmed
        val lower = trimmed.lowercase()
        return when {
            lower.startsWith("room ") -> {
                val rest = trimmed.drop(5).trim()
                val spokenRest = rest.map { ch ->
                    when (language) {
                        AppLanguage.BN -> bnDigits[ch] ?: ch.toString()
                        AppLanguage.HI -> hiDigits[ch] ?: ch.toString()
                        AppLanguage.EN -> ch.toString()
                    }
                }.joinToString(" ")
                when (language) {
                    AppLanguage.BN -> "রুম নম্বর $spokenRest"
                    AppLanguage.HI -> "कमरा नंबर $spokenRest"
                    AppLanguage.EN -> trimmed
                }
            }
            lower.startsWith("counter ") -> {
                val rest = trimmed.drop(8).trim()
                val spokenRest = rest.map { ch ->
                    when (language) {
                        AppLanguage.BN -> bnDigits[ch] ?: ch.toString()
                        AppLanguage.HI -> hiDigits[ch] ?: ch.toString()
                        AppLanguage.EN -> ch.toString()
                    }
                }.joinToString(" ")
                when (language) {
                    AppLanguage.BN -> "কাউন্টার নম্বর $spokenRest"
                    AppLanguage.HI -> "काउंटर नंबर $spokenRest"
                    AppLanguage.EN -> trimmed
                }
            }
            else -> trimmed
        }
    }

    fun formatAnnouncement(
        announcement: CallAnnouncement,
        language: AppLanguage = AppLanguage.EN,
    ): String {
        val spokenCode = spellTokenForSpeech(announcement.tokenCode, language)
        val deptName = localizeDepartmentName(announcement.departmentId, announcement.departmentName, language)
        val counter = localizeCounterForSpeech(announcement.counterName, language)
        return when (language) {
            AppLanguage.EN -> {
                val prefix = when {
                    announcement.priority == Priority.EMERGENCY -> "Emergency attention. "
                    announcement.isRecall -> "Reminder. "
                    else -> "Attention please. "
                }
                "${prefix}Token $spokenCode, please proceed to $deptName, $counter."
            }
            AppLanguage.BN -> {
                val prefix = when {
                    announcement.priority == Priority.EMERGENCY -> "জরুরি ঘোষণা। জরুরি "
                    announcement.isRecall -> "পুনরায় ঘোষণা। "
                    else -> "অনুগ্রহ করে শুনুন। "
                }
                "${prefix}টোকেন $spokenCode। অনুগ্রহ করে $deptName, $counter-এ আসুন।"
            }
            AppLanguage.HI -> {
                val prefix = when {
                    announcement.priority == Priority.EMERGENCY -> "आपातकालीन सूचना। "
                    announcement.isRecall -> "पुनः सूचना। "
                    else -> "कृपया ध्यान दें। "
                }
                "${prefix}टोकन $spokenCode। कृपया $deptName, $counter पर जाएं।"
            }
        }
    }

    fun formatTokenSpeech(
        token: Token,
        department: Department?,
        language: AppLanguage = AppLanguage.EN,
    ): String {
        val announcement = CallAnnouncement(
            eventId = token.id,
            tokenId = token.id,
            tokenCode = token.code,
            departmentId = token.departmentId,
            departmentName = department?.name ?: "OPD",
            counterName = department?.counterName ?: "Counter 1",
            priority = token.priority,
            isRecall = token.recallCount > 0,
            triggeredAtEpochMs = token.calledAtEpochMs ?: token.createdAtEpochMs,
        )
        return formatAnnouncement(announcement, language)
    }

    fun sampleTestSpeech(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> "Attention please. Token M E D 0 0 2, please proceed to General Medicine, Room 1 0 1."
        AppLanguage.BN -> "অনুগ্রহ করে শুনুন। টোকেন এম ই ডি, শূন্য শূন্য দুই। অনুগ্রহ করে জেনারেল মেডিসিন বিভাগ, রুম নম্বর এক শূন্য এক-এ আসুন।"
        AppLanguage.HI -> "कृपया ध्यान दें। टोकन एम ई डी, शून्य शून्य दो। कृपया जनरल मेडिसिन विभाग, कमरा नंबर एक शून्य एक पर जाएं।"
    }
}
