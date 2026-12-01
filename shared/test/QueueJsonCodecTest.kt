package com.team0.queuecare

import com.team0.queuecare.domain.QueueJsonCodec
import com.team0.queuecare.domain.SyncEnvelope
import com.team0.queuecare.state.SeedData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class QueueJsonCodecTest {

    @Test
    fun `snapshot and sync envelope round-trip cleanly`() {
        val seed = SeedData.initialSnapshot(1_700_000_000_000L)
        val envelope = SyncEnvelope(senderTabId = "tab-test-123", snapshot = seed)

        val encoded = QueueJsonCodec.encodeEnvelope(envelope)
        val decoded = QueueJsonCodec.decodeEnvelope(encoded)

        assertNotNull(decoded)
        assertEquals("tab-test-123", decoded.senderTabId)
        assertEquals(seed.version, decoded.snapshot.version)
        assertEquals(seed.departments.size, decoded.snapshot.departments.size)
        assertEquals(seed.tokens.size, decoded.snapshot.tokens.size)
        assertEquals(seed.latestAnnouncement?.tokenCode, decoded.snapshot.latestAnnouncement?.tokenCode)
        assertEquals(seed.tokens.first().code, decoded.snapshot.tokens.first().code)
    }
}
