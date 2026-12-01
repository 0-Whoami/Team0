package com.team0.queuecare.domain

data class SyncEnvelope(
    val senderTabId: String,
    val snapshot: QueueSnapshot,
)

object QueueJsonCodec {

    fun encodeEnvelope(envelope: SyncEnvelope): String = buildString {
        append('{')
        appendField("senderTabId", envelope.senderTabId); append(',')
        append("\"snapshot\":")
        appendSnapshot(this, envelope.snapshot)
        append('}')
    }

    fun decodeEnvelope(raw: String): SyncEnvelope? {
        return try {
            val root = JsonParser(raw).parseObject() ?: return null
            val senderTabId = root.str("senderTabId") ?: return null
            val snapshotObj = root.obj("snapshot") ?: return null
            val snapshot = decodeSnapshotObj(snapshotObj) ?: return null
            SyncEnvelope(senderTabId = senderTabId, snapshot = snapshot)
        } catch (_: Throwable) {
            null
        }
    }

    fun encodeSnapshot(snapshot: QueueSnapshot): String = buildString {
        appendSnapshot(this, snapshot)
    }

    fun decodeSnapshot(raw: String): QueueSnapshot? {
        return try {
            val root = JsonParser(raw).parseObject() ?: return null
            decodeSnapshotObj(root)
        } catch (_: Throwable) {
            null
        }
    }

    private fun appendSnapshot(sb: StringBuilder, s: QueueSnapshot) {
        sb.append('{')
        sb.appendField("version", s.version); sb.append(',')
        sb.appendField("updatedAtEpochMs", s.updatedAtEpochMs); sb.append(',')
        sb.appendField("simulationEnabled", s.simulationEnabled); sb.append(',')
        sb.appendField("simulationSpeedMultiplier", s.simulationSpeedMultiplier); sb.append(',')
        sb.append("\"departments\":[")
        s.departments.forEachIndexed { idx, d ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.appendField("id", d.id); sb.append(',')
            sb.appendField("name", d.name); sb.append(',')
            sb.appendField("codePrefix", d.codePrefix); sb.append(',')
            sb.appendField("counterName", d.counterName); sb.append(',')
            sb.appendField("avgConsultMinutes", d.avgConsultMinutes); sb.append(',')
            sb.appendField("nextSequence", d.nextSequence); sb.append(',')
            sb.appendField("isActive", d.isActive)
            sb.append('}')
        }
        sb.append("],\"tokens\":[")
        s.tokens.forEachIndexed { idx, t ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.appendField("id", t.id); sb.append(',')
            sb.appendField("code", t.code); sb.append(',')
            sb.appendField("departmentId", t.departmentId); sb.append(',')
            sb.appendField("patientLabel", t.patientLabel); sb.append(',')
            sb.appendField("priority", t.priority.name); sb.append(',')
            sb.appendField("status", t.status.name); sb.append(',')
            sb.appendField("createdAtEpochMs", t.createdAtEpochMs); sb.append(',')
            sb.appendNullableLong("calledAtEpochMs", t.calledAtEpochMs); sb.append(',')
            sb.appendNullableLong("completedAtEpochMs", t.completedAtEpochMs); sb.append(',')
            sb.appendField("recallCount", t.recallCount); sb.append(',')
            sb.appendNullableInt("queuePosition", t.queuePosition); sb.append(',')
            sb.appendNullableInt("estimatedWaitMinutes", t.estimatedWaitMinutes)
            sb.append('}')
        }
        sb.append("],\"latestAnnouncement\":")
        val ann = s.latestAnnouncement
        if (ann == null) {
            sb.append("null")
        } else {
            sb.append('{')
            sb.appendField("eventId", ann.eventId); sb.append(',')
            sb.appendField("tokenId", ann.tokenId); sb.append(',')
            sb.appendField("tokenCode", ann.tokenCode); sb.append(',')
            sb.appendField("departmentId", ann.departmentId); sb.append(',')
            sb.appendField("departmentName", ann.departmentName); sb.append(',')
            sb.appendField("counterName", ann.counterName); sb.append(',')
            sb.appendField("priority", ann.priority.name); sb.append(',')
            sb.appendField("isRecall", ann.isRecall); sb.append(',')
            sb.appendField("triggeredAtEpochMs", ann.triggeredAtEpochMs)
            sb.append('}')
        }
        sb.append('}')
    }

    private fun decodeSnapshotObj(obj: Map<String, Any?>): QueueSnapshot? {
        val version = obj.long("version") ?: return null
        val updatedAt = obj.long("updatedAtEpochMs") ?: 0L
        val simEnabled = obj.bool("simulationEnabled") ?: false
        val simSpeed = obj.int("simulationSpeedMultiplier") ?: 1

        val deptList = obj.arr("departments")?.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            Department(
                id = m.str("id") ?: return@mapNotNull null,
                name = m.str("name") ?: return@mapNotNull null,
                codePrefix = m.str("codePrefix") ?: "OPD",
                counterName = m.str("counterName") ?: "Counter 1",
                avgConsultMinutes = m.int("avgConsultMinutes") ?: 5,
                nextSequence = m.int("nextSequence") ?: 1,
                isActive = m.bool("isActive") ?: true,
            )
        } ?: return null

        val tokenList = obj.arr("tokens")?.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            val priority = m.str("priority")?.let { p -> Priority.entries.firstOrNull { it.name == p } } ?: Priority.NORMAL
            val status = m.str("status")?.let { s -> TokenStatus.entries.firstOrNull { it.name == s } } ?: TokenStatus.WAITING
            Token(
                id = m.str("id") ?: return@mapNotNull null,
                code = m.str("code") ?: return@mapNotNull null,
                departmentId = m.str("departmentId") ?: return@mapNotNull null,
                patientLabel = m.str("patientLabel") ?: "",
                priority = priority,
                status = status,
                createdAtEpochMs = m.long("createdAtEpochMs") ?: 0L,
                calledAtEpochMs = m.long("calledAtEpochMs"),
                completedAtEpochMs = m.long("completedAtEpochMs"),
                recallCount = m.int("recallCount") ?: 0,
                queuePosition = m.int("queuePosition"),
                estimatedWaitMinutes = m.int("estimatedWaitMinutes"),
            )
        } ?: return null

        val ann = obj.obj("latestAnnouncement")?.let { m ->
            val priority = m.str("priority")?.let { p -> Priority.entries.firstOrNull { it.name == p } } ?: Priority.NORMAL
            CallAnnouncement(
                eventId = m.str("eventId") ?: return@let null,
                tokenId = m.str("tokenId") ?: return@let null,
                tokenCode = m.str("tokenCode") ?: return@let null,
                departmentId = m.str("departmentId") ?: return@let null,
                departmentName = m.str("departmentName") ?: "",
                counterName = m.str("counterName") ?: "",
                priority = priority,
                isRecall = m.bool("isRecall") ?: false,
                triggeredAtEpochMs = m.long("triggeredAtEpochMs") ?: 0L,
            )
        }

        return QueueSnapshot(
            version = version,
            updatedAtEpochMs = updatedAt,
            departments = deptList,
            tokens = tokenList,
            latestAnnouncement = ann,
            simulationEnabled = simEnabled,
            simulationSpeedMultiplier = simSpeed,
        )
    }

    private fun StringBuilder.appendField(key: String, value: String) {
        appendJsonString(key); append(':'); appendJsonString(value)
    }

    private fun StringBuilder.appendField(key: String, value: Long) {
        appendJsonString(key); append(':'); append(value)
    }

    private fun StringBuilder.appendField(key: String, value: Int) {
        appendJsonString(key); append(':'); append(value)
    }

    private fun StringBuilder.appendField(key: String, value: Boolean) {
        appendJsonString(key); append(':'); append(value)
    }

    private fun StringBuilder.appendNullableLong(key: String, value: Long?) {
        appendJsonString(key); append(':'); append(value?.toString() ?: "null")
    }

    private fun StringBuilder.appendNullableInt(key: String, value: Int?) {
        appendJsonString(key); append(':'); append(value?.toString() ?: "null")
    }

    private fun StringBuilder.appendJsonString(value: String) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private fun Map<String, Any?>.str(key: String): String? = this[key] as? String
    private fun Map<String, Any?>.long(key: String): Long? = (this[key] as? Number)?.toLong()
    private fun Map<String, Any?>.int(key: String): Int? = (this[key] as? Number)?.toInt()
    private fun Map<String, Any?>.bool(key: String): Boolean? = this[key] as? Boolean
    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.obj(key: String): Map<String, Any?>? = this[key] as? Map<String, Any?>
    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.arr(key: String): List<Any?>? = this[key] as? List<Any?>

    private class JsonParser(private val input: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?>? {
            skipWhitespace()
            if (peek() != '{') return null
            pos++
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (pos < input.length) {
                skipWhitespace()
                val key = parseString() ?: return null
                skipWhitespace()
                if (peek() != ':') return null
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> return null
                }
            }
            return null
        }

        private fun parseArray(): List<Any?>? {
            if (peek() != '[') return null
            pos++
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < input.length) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> return null
                }
            }
            return null
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val c = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> if (input.startsWith("true", pos)) { pos += 4; true } else null
                'f' -> if (input.startsWith("false", pos)) { pos += 5; false } else null
                'n' -> if (input.startsWith("null", pos)) { pos += 4; null } else null
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '$c' at $pos")
            }
        }

        private fun parseString(): String? {
            if (peek() != '"') return null
            pos++
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) return null
                        when (val esc = input[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) return null
                                val code = input.substring(pos, pos + 4).toInt(16)
                                pos += 4
                                sb.append(code.toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return null
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isDouble = false
            if (pos < input.length && input[pos] == '.') {
                isDouble = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isDouble = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val rawNum = input.substring(start, pos)
            return if (isDouble) rawNum.toDouble() else rawNum.toLong()
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null
    }
}
