package io.github.luneto10.machiavillager.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.DeliverGazetteAction;
import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeliverGazetteCodecTest {
    private static final String EDITION =
            "{\"v\":1,\"type\":\"action\",\"request_id\":\"act_01HZX8K2MB\",\"action\":\"deliver_gazette\","
                    + "\"args\":{\"day\":12,\"edition\":3,\"sections\":[{\"kind\":\"front\",\"text\":\"Bread is up.\"}]},"
                    + "\"timeout_ms\":5000}";

    @Test
    void decode_readsTheEditionAndItsSections() {
        DeliverGazetteAction gazette = (DeliverGazetteAction) MessageCodec.decode(EDITION);

        assertEquals(12, gazette.day());
        assertEquals(3, gazette.edition());
        assertEquals(List.of(new GazetteSection(GazetteSection.Kind.FRONT, "Bread is up.")), gazette.sections());
    }

    @Test
    void encode_roundTripsTheEdition() {
        BridgeMessage decoded = MessageCodec.decode(EDITION);

        assertEquals(JsonParser.parseString(EDITION), JsonParser.parseString(MessageCodec.encode(decoded)));
    }
}
