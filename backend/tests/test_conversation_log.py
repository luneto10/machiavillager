from machiavillager.application.conversation_store import SILENCE_SECONDS, ConversationStore
from machiavillager.application.prompt_builder import ConversationLine

KEY = "conv_01HZX8K2M9"


class FakeLog:
    """A log kept in a list, so a store test can see what was loaded and what was appended."""

    def __init__(self, saved: list[tuple[str, ConversationLine]] | None = None) -> None:
        self.saved = list(saved or [])
        self.appended: list[tuple[str, ConversationLine]] = []

    def load(self, key: str, limit: int) -> list[ConversationLine]:
        return [line for saved_key, line in self.saved if saved_key == key][-limit:]

    def append(self, key: str, line: ConversationLine) -> None:
        self.appended.append((key, line))


def _line(text: str, *, from_npc: bool = False) -> ConversationLine:
    return ConversationLine("Luciano", text, from_npc=from_npc)


def test_recent_loads_the_saved_lines_on_first_read():
    store = ConversationStore()
    store.attach(FakeLog([(KEY, _line("before")), (KEY, _line("reply", from_npc=True))]))

    assert [line.text for line in store.recent(KEY, now=0.0)] == ["before", "reply"]


def test_add_appends_the_line_to_the_log():
    log = FakeLog()
    store = ConversationStore()
    store.attach(log)

    store.add(KEY, _line("hi"), now=0.0)

    assert log.appended == [(KEY, _line("hi"))]


def test_a_new_line_after_a_restart_joins_the_saved_thread():
    # The chat handler adds the player's line before it reads the thread, so add must load first.
    store = ConversationStore()
    store.attach(FakeLog([(KEY, _line("before"))]))

    store.add(KEY, _line("after"), now=0.0)

    assert [line.text for line in store.recent(KEY, now=0.0)] == ["before", "after"]


def test_attach_clears_the_memory_of_the_previous_world():
    store = ConversationStore()
    store.add(KEY, _line("old world"), now=0.0)

    store.attach(FakeLog())

    assert store.recent(KEY, now=0.0) == []


def test_a_loaded_thread_is_not_dropped_by_silence_expiry_at_once():
    store = ConversationStore(silence_seconds=SILENCE_SECONDS)
    store.attach(FakeLog([(KEY, _line("before"))]))

    # Loading counts as the last line, so the saved thread is not dropped the moment it is read.
    assert len(store.recent(KEY, now=1000.0)) == 1
    assert len(store.recent(KEY, now=1000.0 + SILENCE_SECONDS)) == 1
