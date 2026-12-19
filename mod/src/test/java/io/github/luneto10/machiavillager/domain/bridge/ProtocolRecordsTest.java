package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.bridge.MeetingEvents;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.util.ArrayList;
import java.util.List;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** Only what the records still do: copy their lists and refuse nulls. The wire limits are tested by the contract. */
class ProtocolRecordsTest {
    private static final String ACTION_ID = "act_Ab12Cd34";
    private static final Plan.Target VILLAGE_AT = new Plan.Target(120, -340);

    @Test
    void speakAction_copiesLinesSoLaterChangesDoNotLeakIn() {
        List<String> lines = new ArrayList<>(List.of("hi"));
        SpeakAction action = new SpeakAction(ACTION_ID, lines, 5000, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), OptionalInt.empty());

        lines.add("later");

        assertEquals(1, action.lines().size());
    }

    @Test
    void speakAction_refusesNullLines() {
        assertThrows(NullPointerException.class,
                () -> new SpeakAction(ACTION_ID, null, 5000, Optional.empty(), Optional.empty(),
                        Optional.empty(), Optional.empty(), OptionalInt.empty()));
    }

    @Test
    void devModelEvent_setNeedsAModel() {
        assertThrows(IllegalArgumentException.class,
                () -> new DevModelEvent("evt_0123456789abcdef", Instant.EPOCH, DevModelOp.SET, Optional.empty()));
    }

    @Test
    void devModelEvent_resetTakesNoModel() {
        assertThrows(IllegalArgumentException.class,
                () -> new DevModelEvent("evt_0123456789abcdef", Instant.EPOCH, DevModelOp.RESET, Optional.of("x")));
    }

    @Test
    void welcome_copiesModelsSoLaterChangesDoNotLeakIn() {
        List<String> models = new ArrayList<>(List.of("groq:qwen/qwen3.8-27b"));
        Welcome welcome = new Welcome(models);

        models.add("later");

        assertEquals(1, welcome.models().size());
    }

    @Test
    void errorCode_wireNamesMatchTheContract() {
        assertEquals("bad_message", Wire.name(BridgeError.Code.BAD_MESSAGE));
        assertEquals("unsupported_protocol", Wire.name(BridgeError.Code.UNSUPPORTED_PROTOCOL));
    }

    @Test
    void meetingNeeded_villageIsRequiredWhenTheTalkNamesIt() {
        assertThrows(IllegalArgumentException.class,
                () -> meeting(List.of(Topic.OPENING, Topic.VILLAGE, Topic.CLOSING), null));
    }

    @Test
    void meetingNeeded_villageIsRefusedWhenTheTalkDoesNotNameIt() {
        assertThrows(IllegalArgumentException.class,
                () -> meeting(List.of(Topic.OPENING, Topic.CLOSING), new Plan.Target(120, -340)));
    }

    @Test
    void meetingNeeded_talkMustStartWithOpeningAndEndWithClosing() {
        assertThrows(IllegalArgumentException.class, () -> meeting(List.of(Topic.STATUS, Topic.CLOSING), null));
        assertThrows(IllegalArgumentException.class, () -> meeting(List.of(Topic.OPENING, Topic.STATUS), null));
    }

    @Test
    void meetingNeeded_talkHasTwoToSevenDistinctTopics() {
        assertThrows(IllegalArgumentException.class, () -> meeting(List.of(Topic.OPENING), null));
        assertThrows(IllegalArgumentException.class,
                () -> meeting(List.of(Topic.OPENING, Topic.STATUS, Topic.STATUS, Topic.CLOSING), null));
        assertThrows(IllegalArgumentException.class, () -> meeting(List.of(Topic.OPENING, Topic.STATUS,
                Topic.VILLAGE, Topic.BOND, Topic.INDEPENDENCE, Topic.STATUS, Topic.CLOSING), null));
    }

    @Test
    void meetingNeeded_questionIsAllowedSecondToLast() {
        assertDoesNotThrow(() -> meeting(List.of(Topic.OPENING, Topic.VILLAGE, Topic.QUESTION, Topic.CLOSING), VILLAGE_AT, Scheme.LEGION));
    }

    @Test
    void meetingNeeded_questionIsRefusedAnywhereElse() {
        assertThrows(IllegalArgumentException.class,
                () -> meeting(List.of(Topic.OPENING, Topic.QUESTION, Topic.VILLAGE, Topic.CLOSING), VILLAGE_AT, Scheme.LEGION));
    }

    private static MeetingNeededEvent meeting(List<Topic> topics, Plan.Target village) {
        return meeting(topics, village, null);
    }

    private static MeetingNeededEvent meeting(List<Topic> topics, Plan.Target village, Scheme scheme) {
        return meeting(topics, village, scheme, null);
    }

    private static MeetingNeededEvent meeting(
            List<Topic> topics, Plan.Target village, Scheme scheme, String gossipAbout) {
        return MeetingEvents.needed(
                topics, village, scheme, gossipAbout, null, Stance.UNDECIDED, false, MeetingFormat.BALANCE);
    }

    @Test
    void meetingNeeded_gossipNeedsTheNameWhenTheTalkGossips() {
        List<Topic> talk = List.of(Topic.OPENING, Topic.GOSSIP, Topic.CLOSING);

        assertThrows(IllegalArgumentException.class, () -> meeting(talk, null, null, null));
        assertDoesNotThrow(() -> meeting(talk, null, null, "Ana"));
    }

    @Test
    void meetingNeeded_gossipNameIsRefusedWhenTheTalkDoesNotGossip() {
        assertThrows(IllegalArgumentException.class,
                () -> meeting(List.of(Topic.OPENING, Topic.CLOSING), null, null, "Ana"));
    }

    @Test
    void meetingNeeded_questionNeedsSchemeAndVillage() {
        List<Topic> talk = List.of(Topic.OPENING, Topic.VILLAGE, Topic.QUESTION, Topic.CLOSING);

        assertThrows(IllegalArgumentException.class, () -> meeting(talk, VILLAGE_AT, null));
        assertThrows(IllegalArgumentException.class, () -> meeting(talk, null, Scheme.LEGION));
    }

    @Test
    void meetingNeeded_schemeIsOptionalWithoutTheQuestion() {
        assertDoesNotThrow(() -> meeting(List.of(Topic.OPENING, Topic.STATUS, Topic.CLOSING), null, null));
    }

    @Test
    void addressed_wireNamesRoundTrip() {
        for (Addressed value : Addressed.values()) {
            assertEquals(Optional.of(value), Wire.parse(Addressed.class, Wire.name(value)));
        }
        assertEquals("butt_in", Wire.name(Addressed.BUTT_IN));
    }
}
