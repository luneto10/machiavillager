from machiavillager.application.conversation_store import ConversationStore, player_key
from machiavillager.application.player_thread import PlayerThread
from machiavillager.application.prompt_builder import ConversationLine

UUID = "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69"


def test_lines_added_to_the_thread_are_the_chat_history_of_that_player():
    store = ConversationStore()
    thread = PlayerThread(store, lambda: 1.0)

    thread.add(UUID, "Ana", ConversationLine("Ana", "you lie", from_npc=False))

    assert [line.text for line in store.recent(player_key(UUID), 1.0)] == ["you lie"]
    assert [line.text for line in thread.recent(UUID)] == ["you lie"]


def test_without_a_store_or_a_uuid_the_thread_is_empty_and_silent():
    store = ConversationStore()

    PlayerThread(None, lambda: 1.0).add(UUID, "Ana", ConversationLine("Ana", "x", from_npc=False))
    PlayerThread(store, lambda: 1.0).add(None, "Ana", ConversationLine("Ana", "x", from_npc=False))

    assert PlayerThread(None, lambda: 1.0).recent(UUID) == []
    assert PlayerThread(store, lambda: 1.0).recent(None) == []
    assert store.recent(player_key(UUID), 1.0) == []
