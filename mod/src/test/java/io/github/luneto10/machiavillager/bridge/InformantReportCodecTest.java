package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.luneto10.machiavillager.domain.bridge.InformantReportEvent;
import java.time.Instant;
import java.util.List;
import java.util.Collections;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InformantReportCodecTest {

    private static final UUID PLAYER = UUID.fromString("7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69");

    private static InformantReportEvent report(List<String> lines) {
        return new InformantReportEvent(
                "evt_01HZX8K2NC", Instant.parse("2026-10-18T12:07:00Z"), PLAYER, "Luciano", lines);
    }

    @Test
    void encode_thenDecode_keepsEveryLineInOrder() {
        InformantReportEvent event = report(List.of("first", "second"));

        assertEquals(event, MessageCodec.decode(MessageCodec.encode(event)));
    }

    @Test
    void decode_moreLinesThanTheSchemaAllows_isRejected() {
        String raw = MessageCodec.encode(report(Collections.nCopies(9, "bread")));

        assertThrows(RuntimeException.class, () -> MessageCodec.decode(raw));
    }
}
