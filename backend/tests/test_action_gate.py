from machiavillager.domain.action_gate import offered_actions


def test_plain_chat_offers_no_action():
    assert offered_actions("oi, tudo bem?", comes=True) == ()


def test_english_lines_open_their_tools():
    assert offered_actions("come here", comes=True) == ("follow",)
    assert offered_actions("stop right there", comes=True) == ("stop_following",)
    assert offered_actions("ring the bell", comes=True) == ("play_sound",)


def test_portuguese_lines_open_their_tools():
    assert offered_actions("vem comigo", comes=True) == ("follow",)
    assert offered_actions("para, espera", comes=True) == ("stop_following",)
    assert offered_actions("toca o sino", comes=True) == ("play_sound",)


def test_accents_do_not_hide_a_sound_word():
    assert offered_actions("ouviu o trovão?", comes=True) == ("play_sound",)


def test_follow_is_offered_only_when_the_mod_said_he_comes():
    assert offered_actions("follow me", comes=False) == ()
    assert offered_actions("vem aqui", comes=False) == ()


def test_stop_and_sound_do_not_depend_on_comes():
    assert offered_actions("stay", comes=False) == ("stop_following",)
    assert offered_actions("play a song", comes=False) == ("play_sound",)


def test_several_actions_come_in_the_fixed_order():
    assert offered_actions("vem, para e toca o sino", comes=True) == (
        "follow",
        "stop_following",
        "play_sound",
    )
