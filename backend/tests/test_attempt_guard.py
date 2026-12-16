import pytest
from fakes import FakeClock

from machiavillager.application.attempt_guard import HOUR_SECONDS, HourlyCap, InFlightGuard


def test_cap_refuses_past_the_limit_and_allows_again_after_the_hour():
    clock = FakeClock()
    cap = HourlyCap(2, clock)

    assert [cap.try_acquire(), cap.try_acquire(), cap.try_acquire()] == [True, True, False]

    # An attempt counts for exactly one hour: at the one-hour mark both have aged out.
    clock.now += HOUR_SECONDS
    assert cap.try_acquire() is True


def test_a_refused_attempt_is_not_counted():
    clock = FakeClock()
    cap = HourlyCap(1, clock)
    cap.try_acquire()
    clock.now += HOUR_SECONDS - 1

    # Refused at 59m59s, so it does not push the next free slot later than the first attempt's.
    assert cap.try_acquire() is False
    clock.now += 1
    assert cap.try_acquire() is True


def test_a_key_is_in_flight_only_inside_the_block():
    guard = InFlightGuard[str]()

    with guard.hold("a"):
        assert "a" in guard
        assert "b" not in guard
    assert "a" not in guard


def test_a_key_is_freed_when_the_block_raises():
    guard = InFlightGuard[str]()

    with pytest.raises(RuntimeError), guard.hold("a"):
        raise RuntimeError

    assert "a" not in guard
