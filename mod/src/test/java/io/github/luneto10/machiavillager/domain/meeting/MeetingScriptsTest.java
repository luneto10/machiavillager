package io.github.luneto10.machiavillager.domain.meeting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MeetingScriptsTest {
    private static final String ID = "meet_0123456789abcdef";
    private static final List<Topic> TOPICS = List.of(Topic.OPENING, Topic.STATUS, Topic.CLOSING);
    private static final List<String> TALK = List.of("Sit down.", "Seeds are growing.", "That is all.");

    @Test
    void accept_storesAValidTalkForAWaitingId() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertTrue(scripts.accept(ID, TALK));
        assertEquals(Optional.of(TALK), scripts.take(ID));
    }

    @Test
    void accept_refusesAnUnknownId() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertFalse(scripts.accept("meet_fedcba9876543210", TALK));
    }

    @Test
    void accept_refusesAWrongLineCount() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertFalse(scripts.accept(ID, List.of("Sit down.", "That is all.")));
        assertFalse(scripts.accept(ID, List.of("a", "b", "c", "d")));
    }

    @Test
    void accept_refusesABlankLine() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertFalse(scripts.accept(ID, List.of("Sit down.", "   ", "That is all.")));
    }

    @Test
    void accept_allowsExactlyTwoHundredCharactersButNotOneMore() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertFalse(scripts.accept(ID, List.of("a".repeat(201), "b", "c")));
        assertTrue(scripts.accept(ID, List.of("a".repeat(200), "b", "c")));
    }

    @Test
    void accept_countsCharactersNotUtf16Units() {
        // Each emoji is two UTF-16 units but one character: 200 of them fit the limit.
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertTrue(scripts.accept(ID, List.of("😀".repeat(200), "b", "c")));
    }

    @Test
    void accept_refusesBraces() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertFalse(scripts.accept(ID, List.of("{player}, sit.", "b", "c")));
        assertFalse(scripts.accept(ID, List.of("a", "close}", "c")));
    }

    @Test
    void accept_refusesControlCharacters() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertFalse(scripts.accept(ID, List.of("line\nbreak", "b", "c")));
        assertFalse(scripts.accept(ID, List.of("a", "tab\there", "c")));
    }

    @Test
    void take_consumesTheTalkOnce() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);
        scripts.accept(ID, TALK);

        scripts.take(ID);

        assertEquals(Optional.empty(), scripts.take(ID));
    }

    @Test
    void accept_refusesATalkThatWasAlreadyAnswered() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);
        scripts.accept(ID, TALK);

        assertFalse(scripts.accept(ID, TALK));
    }

    @Test
    void accept_afterTheMeetingTookItsTalk_isDropped() {
        // A talk that arrives after the meeting already started finds no waiting id.
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);
        scripts.take(ID);

        assertFalse(scripts.accept(ID, TALK));
    }

    @Test
    void expect_dropsTheOldestWaitingIdPastTheCap() {
        MeetingScripts scripts = new MeetingScripts();
        for (int index = 0; index <= MeetingScripts.MAX_EXPECTED; index++) {
            scripts.expect(idAt(index), TOPICS);
        }

        assertFalse(scripts.accept(idAt(0), TALK));
        assertTrue(scripts.accept(idAt(MeetingScripts.MAX_EXPECTED), TALK));
    }

    @Test
    void isStored_isFalseForAnUnknownId() {
        assertFalse(new MeetingScripts().isStored(ID));
    }

    @Test
    void isStored_isFalseWhileTheTalkIsOnlyExpected() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);

        assertFalse(scripts.isStored(ID));
    }

    @Test
    void isStored_isFalseForARefusedTalk() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);
        scripts.accept(ID, List.of("only one"));

        assertFalse(scripts.isStored(ID));
    }

    @Test
    void isStored_isTrueFromAcceptUntilTake_andDoesNotConsume() {
        MeetingScripts scripts = new MeetingScripts();
        scripts.expect(ID, TOPICS);
        scripts.accept(ID, TALK);

        assertTrue(scripts.isStored(ID));
        assertTrue(scripts.isStored(ID));
        scripts.take(ID);
        assertFalse(scripts.isStored(ID));
    }

    @Test
    void lineAt_returnsTheLineOfTheTopicAtThatIndex() {
        assertEquals(Optional.of("Seeds are growing."), MeetingScripts.lineAt(TALK, 1, TOPICS.size()));
    }

    @Test
    void lineAt_isEmptyWhenTheTalkDoesNotMatchTheAgendaSize() {
        assertEquals(Optional.empty(), MeetingScripts.lineAt(TALK, 0, 4));
        assertEquals(Optional.empty(), MeetingScripts.lineAt(List.of(), 0, TOPICS.size()));
    }

    @Test
    void newMeetingId_isPrefixedHexAndDiffersEachTime() {
        String first = MeetingScripts.newMeetingId();

        assertTrue(first.matches("meet_[0-9a-f]{16}"), first);
        assertFalse(first.equals(MeetingScripts.newMeetingId()));
    }

    private static String idAt(int index) {
        return "meet_000000000000000" + index;
    }
}
