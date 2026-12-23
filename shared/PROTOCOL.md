# Machiavillager bridge protocol

- [1. Property `Machiavillager bridge protocol > oneOf > Hello`](#oneOf_i0)
  - [1.1. Property `Machiavillager bridge protocol > oneOf > Hello > v`](#oneOf_i0_v)
  - [1.2. Property `Machiavillager bridge protocol > oneOf > Hello > type`](#oneOf_i0_type)
  - [1.3. Property `Machiavillager bridge protocol > oneOf > Hello > mod_version`](#oneOf_i0_mod_version)
  - [1.4. Property `Machiavillager bridge protocol > oneOf > Hello > protocol`](#oneOf_i0_protocol)
  - [1.5. Property `Machiavillager bridge protocol > oneOf > Hello > world`](#oneOf_i0_world)
  - [1.6. Property `Machiavillager bridge protocol > oneOf > Hello > language`](#oneOf_i0_language)
  - [1.7. Property `Machiavillager bridge protocol > oneOf > Hello > profanity`](#oneOf_i0_profanity)
- [2. Property `Machiavillager bridge protocol > oneOf > Welcome`](#oneOf_i1)
  - [2.1. Property `Machiavillager bridge protocol > oneOf > Welcome > v`](#oneOf_i1_v)
  - [2.2. Property `Machiavillager bridge protocol > oneOf > Welcome > type`](#oneOf_i1_type)
  - [2.3. Property `Machiavillager bridge protocol > oneOf > Welcome > protocol`](#oneOf_i1_protocol)
  - [2.4. Property `Machiavillager bridge protocol > oneOf > Welcome > models`](#oneOf_i1_models)
    - [2.4.1. Machiavillager bridge protocol > oneOf > Welcome > models > models items](#oneOf_i1_models_items)
- [3. Property `Machiavillager bridge protocol > oneOf > item 2`](#oneOf_i2)
  - [3.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction`](#oneOf_i2_oneOf_i0)
    - [3.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > v`](#oneOf_i2_oneOf_i0_v)
    - [3.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > type`](#oneOf_i2_oneOf_i0_type)
    - [3.1.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > request_id`](#oneOf_i2_oneOf_i0_request_id)
    - [3.1.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > action`](#oneOf_i2_oneOf_i0_action)
    - [3.1.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args`](#oneOf_i2_oneOf_i0_args)
      - [3.1.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args > lines`](#oneOf_i2_oneOf_i0_args_lines)
        - [3.1.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args > lines > lines items](#oneOf_i2_oneOf_i0_args_lines_items)
      - [3.1.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args > to`](#oneOf_i2_oneOf_i0_args_to)
    - [3.1.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > timeout_ms`](#oneOf_i2_oneOf_i0_timeout_ms)
    - [3.1.7. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > conversation_id`](#oneOf_i2_oneOf_i0_conversation_id)
    - [3.1.8. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > in_reply_to`](#oneOf_i2_oneOf_i0_in_reply_to)
    - [3.1.9. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > model`](#oneOf_i2_oneOf_i0_model)
    - [3.1.10. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > latency_ms`](#oneOf_i2_oneOf_i0_latency_ms)
  - [3.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction`](#oneOf_i2_oneOf_i1)
    - [3.2.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > v`](#oneOf_i2_oneOf_i1_v)
    - [3.2.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > type`](#oneOf_i2_oneOf_i1_type)
    - [3.2.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > request_id`](#oneOf_i2_oneOf_i1_request_id)
    - [3.2.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > action`](#oneOf_i2_oneOf_i1_action)
    - [3.2.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args`](#oneOf_i2_oneOf_i1_args)
      - [3.2.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args > player`](#oneOf_i2_oneOf_i1_args_player)
      - [3.2.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args > affinity_delta`](#oneOf_i2_oneOf_i1_args_affinity_delta)
      - [3.2.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args > reason`](#oneOf_i2_oneOf_i1_args_reason)
    - [3.2.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > timeout_ms`](#oneOf_i2_oneOf_i1_timeout_ms)
    - [3.2.7. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > in_reply_to`](#oneOf_i2_oneOf_i1_in_reply_to)
  - [3.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction`](#oneOf_i2_oneOf_i2)
    - [3.3.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > v`](#oneOf_i2_oneOf_i2_v)
    - [3.3.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > type`](#oneOf_i2_oneOf_i2_type)
    - [3.3.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > request_id`](#oneOf_i2_oneOf_i2_request_id)
    - [3.3.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > action`](#oneOf_i2_oneOf_i2_action)
    - [3.3.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args`](#oneOf_i2_oneOf_i2_args)
      - [3.3.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > kind`](#oneOf_i2_oneOf_i2_args_kind)
      - [3.3.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > phase`](#oneOf_i2_oneOf_i2_args_phase)
      - [3.3.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > mood`](#oneOf_i2_oneOf_i2_args_mood)
      - [3.3.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > band`](#oneOf_i2_oneOf_i2_args_band)
      - [3.3.5.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > situation`](#oneOf_i2_oneOf_i2_args_situation)
        - [3.3.5.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > situation > anyOf > item 0`](#oneOf_i2_oneOf_i2_args_situation_anyOf_i0)
        - [3.3.5.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > situation > anyOf > item 1`](#oneOf_i2_oneOf_i2_args_situation_anyOf_i1)
      - [3.3.5.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > lines`](#oneOf_i2_oneOf_i2_args_lines)
        - [3.3.5.6.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > lines > lines items](#oneOf_i2_oneOf_i2_args_lines_items)
    - [3.3.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > timeout_ms`](#oneOf_i2_oneOf_i2_timeout_ms)
  - [3.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction`](#oneOf_i2_oneOf_i3)
    - [3.4.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > v`](#oneOf_i2_oneOf_i3_v)
    - [3.4.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > type`](#oneOf_i2_oneOf_i3_type)
    - [3.4.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > request_id`](#oneOf_i2_oneOf_i3_request_id)
    - [3.4.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > action`](#oneOf_i2_oneOf_i3_action)
    - [3.4.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args`](#oneOf_i2_oneOf_i3_args)
      - [3.4.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args > meeting_id`](#oneOf_i2_oneOf_i3_args_meeting_id)
      - [3.4.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args > lines`](#oneOf_i2_oneOf_i3_args_lines)
        - [3.4.5.2.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args > lines > lines items](#oneOf_i2_oneOf_i3_args_lines_items)
    - [3.4.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > timeout_ms`](#oneOf_i2_oneOf_i3_timeout_ms)
  - [3.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction`](#oneOf_i2_oneOf_i4)
    - [3.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > v`](#oneOf_i2_oneOf_i4_v)
    - [3.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > type`](#oneOf_i2_oneOf_i4_type)
    - [3.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > request_id`](#oneOf_i2_oneOf_i4_request_id)
    - [3.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > action`](#oneOf_i2_oneOf_i4_action)
    - [3.5.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args`](#oneOf_i2_oneOf_i4_args)
      - [3.5.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > meeting_id`](#oneOf_i2_oneOf_i4_args_meeting_id)
      - [3.5.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > answer`](#oneOf_i2_oneOf_i4_args_answer)
      - [3.5.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > end`](#oneOf_i2_oneOf_i4_args_end)
      - [3.5.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > line`](#oneOf_i2_oneOf_i4_args_line)
    - [3.5.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > timeout_ms`](#oneOf_i2_oneOf_i4_timeout_ms)
  - [3.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction`](#oneOf_i2_oneOf_i5)
    - [3.6.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > v`](#oneOf_i2_oneOf_i5_v)
    - [3.6.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > type`](#oneOf_i2_oneOf_i5_type)
    - [3.6.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > request_id`](#oneOf_i2_oneOf_i5_request_id)
    - [3.6.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > action`](#oneOf_i2_oneOf_i5_action)
    - [3.6.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > args`](#oneOf_i2_oneOf_i5_args)
      - [3.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > args > player`](#oneOf_i2_oneOf_i5_args_player)
      - [3.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > args > verdict`](#oneOf_i2_oneOf_i5_args_verdict)
    - [3.6.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > timeout_ms`](#oneOf_i2_oneOf_i5_timeout_ms)
  - [3.7. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction`](#oneOf_i2_oneOf_i6)
    - [3.7.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > v`](#oneOf_i2_oneOf_i6_v)
    - [3.7.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > type`](#oneOf_i2_oneOf_i6_type)
    - [3.7.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > request_id`](#oneOf_i2_oneOf_i6_request_id)
    - [3.7.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > action`](#oneOf_i2_oneOf_i6_action)
    - [3.7.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > args`](#oneOf_i2_oneOf_i6_args)
      - [3.7.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > args > player`](#oneOf_i2_oneOf_i6_args_player)
    - [3.7.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > timeout_ms`](#oneOf_i2_oneOf_i6_timeout_ms)
  - [3.8. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction`](#oneOf_i2_oneOf_i7)
    - [3.8.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > v`](#oneOf_i2_oneOf_i7_v)
    - [3.8.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > type`](#oneOf_i2_oneOf_i7_type)
    - [3.8.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > request_id`](#oneOf_i2_oneOf_i7_request_id)
    - [3.8.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > action`](#oneOf_i2_oneOf_i7_action)
    - [3.8.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > args`](#oneOf_i2_oneOf_i7_args)
      - [3.8.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > args > player`](#oneOf_i2_oneOf_i7_args_player)
    - [3.8.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > timeout_ms`](#oneOf_i2_oneOf_i7_timeout_ms)
  - [3.9. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction`](#oneOf_i2_oneOf_i8)
    - [3.9.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > v`](#oneOf_i2_oneOf_i8_v)
    - [3.9.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > type`](#oneOf_i2_oneOf_i8_type)
    - [3.9.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > request_id`](#oneOf_i2_oneOf_i8_request_id)
    - [3.9.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > action`](#oneOf_i2_oneOf_i8_action)
    - [3.9.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > args`](#oneOf_i2_oneOf_i8_args)
      - [3.9.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > args > sound`](#oneOf_i2_oneOf_i8_args_sound)
    - [3.9.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > timeout_ms`](#oneOf_i2_oneOf_i8_timeout_ms)
  - [3.10. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction`](#oneOf_i2_oneOf_i9)
    - [3.10.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > v`](#oneOf_i2_oneOf_i9_v)
    - [3.10.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > type`](#oneOf_i2_oneOf_i9_type)
    - [3.10.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > request_id`](#oneOf_i2_oneOf_i9_request_id)
    - [3.10.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > action`](#oneOf_i2_oneOf_i9_action)
    - [3.10.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args`](#oneOf_i2_oneOf_i9_args)
      - [3.10.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries`](#oneOf_i2_oneOf_i9_args_queries)
        - [3.10.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries > QueryItem](#oneOf_i2_oneOf_i9_args_queries_items)
          - [3.10.5.1.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries > QueryItem > kind`](#oneOf_i2_oneOf_i9_args_queries_items_kind)
          - [3.10.5.1.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries > QueryItem > arg`](#oneOf_i2_oneOf_i9_args_queries_items_arg)
    - [3.10.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > timeout_ms`](#oneOf_i2_oneOf_i9_timeout_ms)
  - [3.11. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction`](#oneOf_i2_oneOf_i10)
    - [3.11.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > v`](#oneOf_i2_oneOf_i10_v)
    - [3.11.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > type`](#oneOf_i2_oneOf_i10_type)
    - [3.11.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > request_id`](#oneOf_i2_oneOf_i10_request_id)
    - [3.11.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > action`](#oneOf_i2_oneOf_i10_action)
    - [3.11.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args`](#oneOf_i2_oneOf_i10_args)
      - [3.11.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries`](#oneOf_i2_oneOf_i10_args_entries)
        - [3.11.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries > BookEntry](#oneOf_i2_oneOf_i10_args_entries_items)
          - [3.11.5.1.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries > BookEntry > player_name`](#oneOf_i2_oneOf_i10_args_entries_items_player_name)
          - [3.11.5.1.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries > BookEntry > text`](#oneOf_i2_oneOf_i10_args_entries_items_text)
      - [3.11.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > pending`](#oneOf_i2_oneOf_i10_args_pending)
        - [3.11.5.2.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > pending > pending items](#oneOf_i2_oneOf_i10_args_pending_items)
    - [3.11.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > timeout_ms`](#oneOf_i2_oneOf_i10_timeout_ms)
  - [3.12. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction`](#oneOf_i2_oneOf_i11)
    - [3.12.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > v`](#oneOf_i2_oneOf_i11_v)
    - [3.12.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > type`](#oneOf_i2_oneOf_i11_type)
    - [3.12.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > request_id`](#oneOf_i2_oneOf_i11_request_id)
    - [3.12.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > action`](#oneOf_i2_oneOf_i11_action)
    - [3.12.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args`](#oneOf_i2_oneOf_i11_args)
      - [3.12.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries`](#oneOf_i2_oneOf_i11_args_entries)
        - [3.12.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries > DiaryEntry](#oneOf_i2_oneOf_i11_args_entries_items)
          - [3.12.5.1.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries > DiaryEntry > day`](#oneOf_i2_oneOf_i11_args_entries_items_day)
          - [3.12.5.1.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries > DiaryEntry > text`](#oneOf_i2_oneOf_i11_args_entries_items_text)
    - [3.12.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > timeout_ms`](#oneOf_i2_oneOf_i11_timeout_ms)
  - [3.13. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction`](#oneOf_i2_oneOf_i12)
    - [3.13.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > v`](#oneOf_i2_oneOf_i12_v)
    - [3.13.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > type`](#oneOf_i2_oneOf_i12_type)
    - [3.13.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > request_id`](#oneOf_i2_oneOf_i12_request_id)
    - [3.13.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > action`](#oneOf_i2_oneOf_i12_action)
    - [3.13.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args`](#oneOf_i2_oneOf_i12_args)
      - [3.13.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > day`](#oneOf_i2_oneOf_i12_args_day)
      - [3.13.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > edition`](#oneOf_i2_oneOf_i12_args_edition)
      - [3.13.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections`](#oneOf_i2_oneOf_i12_args_sections)
        - [3.13.5.3.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections > GazetteSection](#oneOf_i2_oneOf_i12_args_sections_items)
          - [3.13.5.3.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections > GazetteSection > kind`](#oneOf_i2_oneOf_i12_args_sections_items_kind)
          - [3.13.5.3.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections > GazetteSection > text`](#oneOf_i2_oneOf_i12_args_sections_items_text)
    - [3.13.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > timeout_ms`](#oneOf_i2_oneOf_i12_timeout_ms)
  - [3.14. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction`](#oneOf_i2_oneOf_i13)
    - [3.14.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > v`](#oneOf_i2_oneOf_i13_v)
    - [3.14.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > type`](#oneOf_i2_oneOf_i13_type)
    - [3.14.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > request_id`](#oneOf_i2_oneOf_i13_request_id)
    - [3.14.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > action`](#oneOf_i2_oneOf_i13_action)
    - [3.14.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args`](#oneOf_i2_oneOf_i13_args)
      - [3.14.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > goal_id`](#oneOf_i2_oneOf_i13_args_goal_id)
      - [3.14.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > player_name`](#oneOf_i2_oneOf_i13_args_player_name)
      - [3.14.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > item`](#oneOf_i2_oneOf_i13_args_item)
      - [3.14.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > amount`](#oneOf_i2_oneOf_i13_args_amount)
      - [3.14.5.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > days`](#oneOf_i2_oneOf_i13_args_days)
    - [3.14.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > timeout_ms`](#oneOf_i2_oneOf_i13_timeout_ms)
  - [3.15. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction`](#oneOf_i2_oneOf_i14)
    - [3.15.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > v`](#oneOf_i2_oneOf_i14_v)
    - [3.15.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > type`](#oneOf_i2_oneOf_i14_type)
    - [3.15.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > request_id`](#oneOf_i2_oneOf_i14_request_id)
    - [3.15.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > action`](#oneOf_i2_oneOf_i14_action)
    - [3.15.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > args`](#oneOf_i2_oneOf_i14_args)
      - [3.15.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > args > soldier_uuid`](#oneOf_i2_oneOf_i14_args_soldier_uuid)
      - [3.15.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > args > name`](#oneOf_i2_oneOf_i14_args_name)
    - [3.15.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > timeout_ms`](#oneOf_i2_oneOf_i14_timeout_ms)
- [4. Property `Machiavillager bridge protocol > oneOf > ActionStatus`](#oneOf_i3)
  - [4.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted`](#oneOf_i3_oneOf_i0)
    - [4.1.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > v`](#oneOf_i3_oneOf_i0_v)
    - [4.1.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > type`](#oneOf_i3_oneOf_i0_type)
    - [4.1.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > request_id`](#oneOf_i3_oneOf_i0_request_id)
    - [4.1.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > status`](#oneOf_i3_oneOf_i0_status)
  - [4.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running`](#oneOf_i3_oneOf_i1)
    - [4.2.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > v`](#oneOf_i3_oneOf_i1_v)
    - [4.2.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > type`](#oneOf_i3_oneOf_i1_type)
    - [4.2.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > request_id`](#oneOf_i3_oneOf_i1_request_id)
    - [4.2.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > status`](#oneOf_i3_oneOf_i1_status)
  - [4.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded`](#oneOf_i3_oneOf_i2)
    - [4.3.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > v`](#oneOf_i3_oneOf_i2_v)
    - [4.3.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > type`](#oneOf_i3_oneOf_i2_type)
    - [4.3.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > request_id`](#oneOf_i3_oneOf_i2_request_id)
    - [4.3.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > status`](#oneOf_i3_oneOf_i2_status)
    - [4.3.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > facts`](#oneOf_i3_oneOf_i2_facts)
      - [4.3.5.1. Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > facts > facts items](#oneOf_i3_oneOf_i2_facts_items)
  - [4.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed`](#oneOf_i3_oneOf_i3)
    - [4.4.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > v`](#oneOf_i3_oneOf_i3_v)
    - [4.4.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > type`](#oneOf_i3_oneOf_i3_type)
    - [4.4.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > request_id`](#oneOf_i3_oneOf_i3_request_id)
    - [4.4.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > status`](#oneOf_i3_oneOf_i3_status)
    - [4.4.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > reason`](#oneOf_i3_oneOf_i3_reason)
  - [4.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected`](#oneOf_i3_oneOf_i4)
    - [4.5.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > v`](#oneOf_i3_oneOf_i4_v)
    - [4.5.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > type`](#oneOf_i3_oneOf_i4_type)
    - [4.5.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > request_id`](#oneOf_i3_oneOf_i4_request_id)
    - [4.5.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > status`](#oneOf_i3_oneOf_i4_status)
    - [4.5.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > reason`](#oneOf_i3_oneOf_i4_reason)
  - [4.6. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted`](#oneOf_i3_oneOf_i5)
    - [4.6.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > v`](#oneOf_i3_oneOf_i5_v)
    - [4.6.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > type`](#oneOf_i3_oneOf_i5_type)
    - [4.6.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > request_id`](#oneOf_i3_oneOf_i5_request_id)
    - [4.6.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > status`](#oneOf_i3_oneOf_i5_status)
    - [4.6.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > spoken`](#oneOf_i3_oneOf_i5_spoken)
    - [4.6.6. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > of`](#oneOf_i3_oneOf_i5_of)
- [5. Property `Machiavillager bridge protocol > oneOf > item 4`](#oneOf_i4)
  - [5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent`](#oneOf_i4_oneOf_i0)
    - [5.1.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > v`](#oneOf_i4_oneOf_i0_v)
    - [5.1.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > type`](#oneOf_i4_oneOf_i0_type)
    - [5.1.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > event_id`](#oneOf_i4_oneOf_i0_event_id)
    - [5.1.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > event`](#oneOf_i4_oneOf_i0_event)
    - [5.1.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > occurred_at`](#oneOf_i4_oneOf_i0_occurred_at)
    - [5.1.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data`](#oneOf_i4_oneOf_i0_data)
      - [5.1.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > player_uuid`](#oneOf_i4_oneOf_i0_data_player_uuid)
      - [5.1.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > player_name`](#oneOf_i4_oneOf_i0_data_player_name)
      - [5.1.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > text`](#oneOf_i4_oneOf_i0_data_text)
      - [5.1.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > addressed`](#oneOf_i4_oneOf_i0_data_addressed)
      - [5.1.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc`](#oneOf_i4_oneOf_i0_data_npc)
        - [5.1.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > phase`](#oneOf_i4_oneOf_i0_data_npc_phase)
        - [5.1.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > mood`](#oneOf_i4_oneOf_i0_data_npc_mood)
        - [5.1.6.5.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > affinity`](#oneOf_i4_oneOf_i0_data_npc_affinity)
        - [5.1.6.5.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > independence`](#oneOf_i4_oneOf_i0_data_npc_independence)
        - [5.1.6.5.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > nearby_players`](#oneOf_i4_oneOf_i0_data_npc_nearby_players)
          - [5.1.6.5.5.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > nearby_players > nearby_players items](#oneOf_i4_oneOf_i0_data_npc_nearby_players_items)
        - [5.1.6.5.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > dimension`](#oneOf_i4_oneOf_i0_data_npc_dimension)
        - [5.1.6.5.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > x`](#oneOf_i4_oneOf_i0_data_npc_x)
        - [5.1.6.5.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > y`](#oneOf_i4_oneOf_i0_data_npc_y)
        - [5.1.6.5.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > z`](#oneOf_i4_oneOf_i0_data_npc_z)
        - [5.1.6.5.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > if_asked_to_come`](#oneOf_i4_oneOf_i0_data_npc_if_asked_to_come)
        - [5.1.6.5.11. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > insults_opt_out`](#oneOf_i4_oneOf_i0_data_npc_insults_opt_out)
        - [5.1.6.5.12. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > day`](#oneOf_i4_oneOf_i0_data_npc_day)
      - [5.1.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > stance`](#oneOf_i4_oneOf_i0_data_stance)
      - [5.1.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > stance_minutes_ago`](#oneOf_i4_oneOf_i0_data_stance_minutes_ago)
      - [5.1.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger`](#oneOf_i4_oneOf_i0_data_ledger)
        - [5.1.6.8.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > killed_him`](#oneOf_i4_oneOf_i0_data_ledger_killed_him)
        - [5.1.6.8.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > gifts`](#oneOf_i4_oneOf_i0_data_ledger_gifts)
        - [5.1.6.8.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > requests_delivered`](#oneOf_i4_oneOf_i0_data_ledger_requests_delivered)
        - [5.1.6.8.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > requests_failed`](#oneOf_i4_oneOf_i0_data_ledger_requests_failed)
        - [5.1.6.8.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > player_deaths`](#oneOf_i4_oneOf_i0_data_ledger_player_deaths)
        - [5.1.6.8.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > days_since_first_met`](#oneOf_i4_oneOf_i0_data_ledger_days_since_first_met)
        - [5.1.6.8.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > days_since_last_seen`](#oneOf_i4_oneOf_i0_data_ledger_days_since_last_seen)
      - [5.1.6.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > scheme`](#oneOf_i4_oneOf_i0_data_scheme)
    - [5.1.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > conversation_id`](#oneOf_i4_oneOf_i0_conversation_id)
  - [5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent`](#oneOf_i4_oneOf_i1)
    - [5.2.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > v`](#oneOf_i4_oneOf_i1_v)
    - [5.2.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > type`](#oneOf_i4_oneOf_i1_type)
    - [5.2.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > event_id`](#oneOf_i4_oneOf_i1_event_id)
    - [5.2.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > event`](#oneOf_i4_oneOf_i1_event)
    - [5.2.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > occurred_at`](#oneOf_i4_oneOf_i1_occurred_at)
    - [5.2.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > data`](#oneOf_i4_oneOf_i1_data)
      - [5.2.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > data > op`](#oneOf_i4_oneOf_i1_data_op)
      - [5.2.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > data > model`](#oneOf_i4_oneOf_i1_data_model)
  - [5.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent`](#oneOf_i4_oneOf_i2)
    - [5.3.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > v`](#oneOf_i4_oneOf_i2_v)
    - [5.3.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > type`](#oneOf_i4_oneOf_i2_type)
    - [5.3.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > event_id`](#oneOf_i4_oneOf_i2_event_id)
    - [5.3.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > event`](#oneOf_i4_oneOf_i2_event)
    - [5.3.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > occurred_at`](#oneOf_i4_oneOf_i2_occurred_at)
    - [5.3.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data`](#oneOf_i4_oneOf_i2_data)
      - [5.3.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > kind`](#oneOf_i4_oneOf_i2_data_kind)
      - [5.3.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > phase`](#oneOf_i4_oneOf_i2_data_phase)
      - [5.3.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > mood`](#oneOf_i4_oneOf_i2_data_mood)
      - [5.3.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > band`](#oneOf_i4_oneOf_i2_data_band)
      - [5.3.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > situation`](#oneOf_i4_oneOf_i2_data_situation)
        - [5.3.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > situation > anyOf > item 0`](#oneOf_i4_oneOf_i2_data_situation_anyOf_i0)
        - [5.3.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > situation > anyOf > item 1`](#oneOf_i4_oneOf_i2_data_situation_anyOf_i1)
  - [5.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent`](#oneOf_i4_oneOf_i3)
    - [5.4.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > v`](#oneOf_i4_oneOf_i3_v)
    - [5.4.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > type`](#oneOf_i4_oneOf_i3_type)
    - [5.4.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > event_id`](#oneOf_i4_oneOf_i3_event_id)
    - [5.4.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > event`](#oneOf_i4_oneOf_i3_event)
    - [5.4.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > occurred_at`](#oneOf_i4_oneOf_i3_occurred_at)
    - [5.4.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data`](#oneOf_i4_oneOf_i3_data)
      - [5.4.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > meeting_id`](#oneOf_i4_oneOf_i3_data_meeting_id)
      - [5.4.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > player_name`](#oneOf_i4_oneOf_i3_data_player_name)
      - [5.4.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > player_uuid`](#oneOf_i4_oneOf_i3_data_player_uuid)
      - [5.4.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > phase`](#oneOf_i4_oneOf_i3_data_phase)
      - [5.4.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > mood`](#oneOf_i4_oneOf_i3_data_mood)
      - [5.4.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > affinity`](#oneOf_i4_oneOf_i3_data_affinity)
      - [5.4.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > independence`](#oneOf_i4_oneOf_i3_data_independence)
      - [5.4.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > stance`](#oneOf_i4_oneOf_i3_data_stance)
      - [5.4.6.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > scheme`](#oneOf_i4_oneOf_i3_data_scheme)
      - [5.4.6.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > topics`](#oneOf_i4_oneOf_i3_data_topics)
        - [5.4.6.10.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > topics > topics items](#oneOf_i4_oneOf_i3_data_topics_items)
      - [5.4.6.11. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > village`](#oneOf_i4_oneOf_i3_data_village)
        - [5.4.6.11.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > village > x`](#oneOf_i4_oneOf_i3_data_village_x)
        - [5.4.6.11.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > village > z`](#oneOf_i4_oneOf_i3_data_village_z)
      - [5.4.6.12. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > gossip_about`](#oneOf_i4_oneOf_i3_data_gossip_about)
      - [5.4.6.13. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt`](#oneOf_i4_oneOf_i3_data_debt)
        - [5.4.6.13.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt > item`](#oneOf_i4_oneOf_i3_data_debt_item)
        - [5.4.6.13.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt > owed`](#oneOf_i4_oneOf_i3_data_debt_owed)
        - [5.4.6.13.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt > paid`](#oneOf_i4_oneOf_i3_data_debt_paid)
      - [5.4.6.14. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > request`](#oneOf_i4_oneOf_i3_data_request)
        - [5.4.6.14.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > request > item`](#oneOf_i4_oneOf_i3_data_request_item)
        - [5.4.6.14.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > request > amount`](#oneOf_i4_oneOf_i3_data_request_amount)
      - [5.4.6.15. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > last_request`](#oneOf_i4_oneOf_i3_data_last_request)
        - [5.4.6.15.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > last_request > item`](#oneOf_i4_oneOf_i3_data_last_request_item)
        - [5.4.6.15.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > last_request > outcome`](#oneOf_i4_oneOf_i3_data_last_request_outcome)
      - [5.4.6.16. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > ledger`](#oneOf_i4_oneOf_i3_data_ledger)
      - [5.4.6.17. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > side`](#oneOf_i4_oneOf_i3_data_side)
      - [5.4.6.18. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > ruler`](#oneOf_i4_oneOf_i3_data_ruler)
      - [5.4.6.19. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > format`](#oneOf_i4_oneOf_i3_data_format)
      - [5.4.6.20. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > traitor`](#oneOf_i4_oneOf_i3_data_traitor)
  - [5.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent`](#oneOf_i4_oneOf_i4)
    - [5.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > v`](#oneOf_i4_oneOf_i4_v)
    - [5.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > type`](#oneOf_i4_oneOf_i4_type)
    - [5.5.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > event_id`](#oneOf_i4_oneOf_i4_event_id)
    - [5.5.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > event`](#oneOf_i4_oneOf_i4_event)
    - [5.5.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > occurred_at`](#oneOf_i4_oneOf_i4_occurred_at)
    - [5.5.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data`](#oneOf_i4_oneOf_i4_data)
      - [5.5.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > meeting_id`](#oneOf_i4_oneOf_i4_data_meeting_id)
      - [5.5.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > player_name`](#oneOf_i4_oneOf_i4_data_player_name)
      - [5.5.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > player_uuid`](#oneOf_i4_oneOf_i4_data_player_uuid)
      - [5.5.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > phase`](#oneOf_i4_oneOf_i4_data_phase)
      - [5.5.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > mood`](#oneOf_i4_oneOf_i4_data_mood)
      - [5.5.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > affinity`](#oneOf_i4_oneOf_i4_data_affinity)
      - [5.5.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > independence`](#oneOf_i4_oneOf_i4_data_independence)
      - [5.5.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > stance`](#oneOf_i4_oneOf_i4_data_stance)
      - [5.5.6.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > scheme`](#oneOf_i4_oneOf_i4_data_scheme)
      - [5.5.6.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > text`](#oneOf_i4_oneOf_i4_data_text)
      - [5.5.6.11. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > open`](#oneOf_i4_oneOf_i4_data_open)
      - [5.5.6.12. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > talk`](#oneOf_i4_oneOf_i4_data_talk)
        - [5.5.6.12.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > talk > talk items](#oneOf_i4_oneOf_i4_data_talk_items)
  - [5.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent`](#oneOf_i4_oneOf_i5)
    - [5.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > v`](#oneOf_i4_oneOf_i5_v)
    - [5.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > type`](#oneOf_i4_oneOf_i5_type)
    - [5.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > event_id`](#oneOf_i4_oneOf_i5_event_id)
    - [5.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > event`](#oneOf_i4_oneOf_i5_event)
    - [5.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > occurred_at`](#oneOf_i4_oneOf_i5_occurred_at)
    - [5.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data`](#oneOf_i4_oneOf_i5_data)
      - [5.6.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > player_uuid`](#oneOf_i4_oneOf_i5_data_player_uuid)
      - [5.6.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > player_name`](#oneOf_i4_oneOf_i5_data_player_name)
      - [5.6.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > kind`](#oneOf_i4_oneOf_i5_data_kind)
      - [5.6.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > count`](#oneOf_i4_oneOf_i5_data_count)
        - [5.6.6.4.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > count > anyOf > item 0`](#oneOf_i4_oneOf_i5_data_count_anyOf_i0)
        - [5.6.6.4.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > count > anyOf > item 1`](#oneOf_i4_oneOf_i5_data_count_anyOf_i1)
      - [5.6.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > item`](#oneOf_i4_oneOf_i5_data_item)
        - [5.6.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > item > anyOf > item 0`](#oneOf_i4_oneOf_i5_data_item_anyOf_i0)
        - [5.6.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > item > anyOf > item 1`](#oneOf_i4_oneOf_i5_data_item_anyOf_i1)
      - [5.6.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > goal_id`](#oneOf_i4_oneOf_i5_data_goal_id)
        - [5.6.6.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > goal_id > anyOf > item 0`](#oneOf_i4_oneOf_i5_data_goal_id_anyOf_i0)
        - [5.6.6.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > goal_id > anyOf > item 1`](#oneOf_i4_oneOf_i5_data_goal_id_anyOf_i1)
      - [5.6.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > amount`](#oneOf_i4_oneOf_i5_data_amount)
        - [5.6.6.7.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > amount > anyOf > item 0`](#oneOf_i4_oneOf_i5_data_amount_anyOf_i0)
        - [5.6.6.7.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > amount > anyOf > item 1`](#oneOf_i4_oneOf_i5_data_amount_anyOf_i1)
      - [5.6.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > remaining`](#oneOf_i4_oneOf_i5_data_remaining)
        - [5.6.6.8.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > remaining > anyOf > item 0`](#oneOf_i4_oneOf_i5_data_remaining_anyOf_i0)
        - [5.6.6.8.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > remaining > anyOf > item 1`](#oneOf_i4_oneOf_i5_data_remaining_anyOf_i1)
  - [5.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent`](#oneOf_i4_oneOf_i6)
    - [5.7.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > v`](#oneOf_i4_oneOf_i6_v)
    - [5.7.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > type`](#oneOf_i4_oneOf_i6_type)
    - [5.7.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > event_id`](#oneOf_i4_oneOf_i6_event_id)
    - [5.7.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > event`](#oneOf_i4_oneOf_i6_event)
    - [5.7.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > occurred_at`](#oneOf_i4_oneOf_i6_occurred_at)
    - [5.7.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > data`](#oneOf_i4_oneOf_i6_data)
      - [5.7.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > data > language`](#oneOf_i4_oneOf_i6_data_language)
      - [5.7.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > data > profanity`](#oneOf_i4_oneOf_i6_data_profanity)
  - [5.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent`](#oneOf_i4_oneOf_i7)
    - [5.8.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > v`](#oneOf_i4_oneOf_i7_v)
    - [5.8.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > type`](#oneOf_i4_oneOf_i7_type)
    - [5.8.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > event_id`](#oneOf_i4_oneOf_i7_event_id)
    - [5.8.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > event`](#oneOf_i4_oneOf_i7_event)
    - [5.8.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > occurred_at`](#oneOf_i4_oneOf_i7_occurred_at)
    - [5.8.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > data`](#oneOf_i4_oneOf_i7_data)
  - [5.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent`](#oneOf_i4_oneOf_i8)
    - [5.9.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > v`](#oneOf_i4_oneOf_i8_v)
    - [5.9.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > type`](#oneOf_i4_oneOf_i8_type)
    - [5.9.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > event_id`](#oneOf_i4_oneOf_i8_event_id)
    - [5.9.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > event`](#oneOf_i4_oneOf_i8_event)
    - [5.9.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > occurred_at`](#oneOf_i4_oneOf_i8_occurred_at)
    - [5.9.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > data`](#oneOf_i4_oneOf_i8_data)
      - [5.9.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > data > soldier_uuid`](#oneOf_i4_oneOf_i8_data_soldier_uuid)
      - [5.9.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > data > rank`](#oneOf_i4_oneOf_i8_data_rank)
  - [5.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent`](#oneOf_i4_oneOf_i9)
    - [5.10.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > v`](#oneOf_i4_oneOf_i9_v)
    - [5.10.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > type`](#oneOf_i4_oneOf_i9_type)
    - [5.10.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > event_id`](#oneOf_i4_oneOf_i9_event_id)
    - [5.10.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > event`](#oneOf_i4_oneOf_i9_event)
    - [5.10.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > occurred_at`](#oneOf_i4_oneOf_i9_occurred_at)
    - [5.10.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data`](#oneOf_i4_oneOf_i9_data)
      - [5.10.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > player_uuid`](#oneOf_i4_oneOf_i9_data_player_uuid)
      - [5.10.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > player_name`](#oneOf_i4_oneOf_i9_data_player_name)
      - [5.10.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > lines`](#oneOf_i4_oneOf_i9_data_lines)
        - [5.10.6.3.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > lines > lines items](#oneOf_i4_oneOf_i9_data_lines_items)
- [6. Property `Machiavillager bridge protocol > oneOf > Error`](#oneOf_i5)
  - [6.1. Property `Machiavillager bridge protocol > oneOf > Error > v`](#oneOf_i5_v)
  - [6.2. Property `Machiavillager bridge protocol > oneOf > Error > type`](#oneOf_i5_type)
  - [6.3. Property `Machiavillager bridge protocol > oneOf > Error > code`](#oneOf_i5_code)
  - [6.4. Property `Machiavillager bridge protocol > oneOf > Error > detail`](#oneOf_i5_detail)

**Title:** Machiavillager bridge protocol

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** Messages exchanged between the Minecraft mod and the Python backend over one WebSocket. Every message is one JSON object with v and type. Design and wire rules: docs/decisions/0004-bridge-protocol.md.

| One of(Option)            |
| ------------------------- |
| [Hello](#oneOf_i0)        |
| [Welcome](#oneOf_i1)      |
| [item 2](#oneOf_i2)       |
| [ActionStatus](#oneOf_i3) |
| [item 4](#oneOf_i4)       |
| [Error](#oneOf_i5)        |

## <a name="oneOf_i0"></a>1. Property `Machiavillager bridge protocol > oneOf > Hello`

**Title:** Hello

|                           |               |
| ------------------------- | ------------- |
| **Type**                  | `object`      |
| **Required**              | No            |
| **Additional properties** | Not allowed   |
| **Defined in**            | #/$defs/Hello |

**Description:** Sent by the mod after connecting. Carries its mod version and the protocol it speaks.

| Property                                | Pattern | Type             | Deprecated | Definition | Title/Description |
| --------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i0_v )                     | No      | const            | No         | -          | V                 |
| + [type](#oneOf_i0_type )               | No      | const            | No         | -          | Type              |
| + [mod_version](#oneOf_i0_mod_version ) | No      | string           | No         | -          | Mod Version       |
| + [protocol](#oneOf_i0_protocol )       | No      | const            | No         | -          | Protocol          |
| - [world](#oneOf_i0_world )             | No      | string           | No         | -          | World             |
| - [language](#oneOf_i0_language )       | No      | string           | No         | -          | Language          |
| - [profanity](#oneOf_i0_profanity )     | No      | enum (of string) | No         | -          | Profanity         |

### <a name="oneOf_i0_v"></a>1.1. Property `Machiavillager bridge protocol > oneOf > Hello > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

### <a name="oneOf_i0_type"></a>1.2. Property `Machiavillager bridge protocol > oneOf > Hello > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "hello".

Specific value: `"hello"`

### <a name="oneOf_i0_mod_version"></a>1.3. Property `Machiavillager bridge protocol > oneOf > Hello > mod_version`

**Title:** Mod Version

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Version of the mod, read from its own metadata by the mod. Example: "0.1.0".

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 32 |

### <a name="oneOf_i0_protocol"></a>1.4. Property `Machiavillager bridge protocol > oneOf > Hello > protocol`

**Title:** Protocol

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Protocol version the mod speaks. Only 1 is accepted today.

Specific value: `1`

### <a name="oneOf_i0_world"></a>1.5. Property `Machiavillager bridge protocol > oneOf > Hello > world`

**Title:** World

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** The world the mod is in, as "<level name>-<seed>", so the backend keeps one memory file per world. Omitted when the mod has no world name. Explicit null is rejected. Example: "New World-1234567890".

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 100 |

### <a name="oneOf_i0_language"></a>1.6. Property `Machiavillager bridge protocol > oneOf > Hello > language`

**Title:** Language

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** The language he speaks in this game, chosen in the mod's settings. Example: "pt-BR". Absent: the backend's default.

| Restrictions                      |                                                                                                                                                 |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| **Max length**                    | 16                                                                                                                                              |
| **Must match regular expression** | ```^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z%5D%7B2%2C3%7D%28-%5BA-Za-z0-9%5D%7B2%2C8%7D%29%3F%24) |

### <a name="oneOf_i0_profanity"></a>1.7. Property `Machiavillager bridge protocol > oneOf > Hello > profanity`

**Title:** Profanity

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** How crude he is, chosen in the mod's settings: off, mild or full. Example: "full". Absent: the backend's default.

Must be one of:
* "off"
* "mild"
* "full"

## <a name="oneOf_i1"></a>2. Property `Machiavillager bridge protocol > oneOf > Welcome`

**Title:** Welcome

|                           |                 |
| ------------------------- | --------------- |
| **Type**                  | `object`        |
| **Required**              | No              |
| **Additional properties** | Not allowed     |
| **Defined in**            | #/$defs/Welcome |

**Description:** Sent by the backend in answer to hello when the protocol version is supported.

| Property                          | Pattern | Type            | Deprecated | Definition | Title/Description |
| --------------------------------- | ------- | --------------- | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i1_v )               | No      | const           | No         | -          | V                 |
| + [type](#oneOf_i1_type )         | No      | const           | No         | -          | Type              |
| + [protocol](#oneOf_i1_protocol ) | No      | const           | No         | -          | Protocol          |
| - [models](#oneOf_i1_models )     | No      | array of string | No         | -          | Models            |

### <a name="oneOf_i1_v"></a>2.1. Property `Machiavillager bridge protocol > oneOf > Welcome > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

### <a name="oneOf_i1_type"></a>2.2. Property `Machiavillager bridge protocol > oneOf > Welcome > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "welcome".

Specific value: `"welcome"`

### <a name="oneOf_i1_protocol"></a>2.3. Property `Machiavillager bridge protocol > oneOf > Welcome > protocol`

**Title:** Protocol

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Protocol version the backend agreed to speak. Always 1 today.

Specific value: `1`

### <a name="oneOf_i1_models"></a>2.4. Property `Machiavillager bridge protocol > oneOf > Welcome > models`

**Title:** Models

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | No                |

**Description:** Dev info: the models the backend can use, as provider:model, for the mod's command suggestions. Omitted unless the backend runs dev endpoints. Explicit null is rejected. Example: ["groq:qwen/qwen3.8-27b"].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | N/A                |
| **Max items**        | 16                 |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be        | Description |
| -------------------------------------- | ----------- |
| [models items](#oneOf_i1_models_items) | -           |

#### <a name="oneOf_i1_models_items"></a>2.4.1. Machiavillager bridge protocol > oneOf > Welcome > models > models items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 80 |

## <a name="oneOf_i2"></a>3. Property `Machiavillager bridge protocol > oneOf > item 2`

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

| One of(Option)                                      |
| --------------------------------------------------- |
| [SpeakAction](#oneOf_i2_oneOf_i0)                   |
| [SuggestRelationshipAction](#oneOf_i2_oneOf_i1)     |
| [DeliverLinesAction](#oneOf_i2_oneOf_i2)            |
| [DeliverMeetingAction](#oneOf_i2_oneOf_i3)          |
| [DeliverMeetingReplyAction](#oneOf_i2_oneOf_i4)     |
| [DeliverOverheardVerdictAction](#oneOf_i2_oneOf_i5) |
| [ComeToAction](#oneOf_i2_oneOf_i6)                  |
| [StopFollowingAction](#oneOf_i2_oneOf_i7)           |
| [PlaySoundAction](#oneOf_i2_oneOf_i8)               |
| [QueryAction](#oneOf_i2_oneOf_i9)                   |
| [DeliverBlackBookAction](#oneOf_i2_oneOf_i10)       |
| [DeliverDiaryAction](#oneOf_i2_oneOf_i11)           |
| [DeliverGazetteAction](#oneOf_i2_oneOf_i12)         |
| [TrackDebtAction](#oneOf_i2_oneOf_i13)              |
| [NameSoldierAction](#oneOf_i2_oneOf_i14)            |

### <a name="oneOf_i2_oneOf_i0"></a>3.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction`

**Title:** SpeakAction

|                           |                     |
| ------------------------- | ------------------- |
| **Type**                  | `object`            |
| **Required**              | No                  |
| **Additional properties** | Not allowed         |
| **Defined in**            | #/$defs/SpeakAction |

**Description:** Backend asks the mod to speak a short sequence of lines as one action.

| Property                                                 | Pattern | Type    | Deprecated | Definition           | Title/Description |
| -------------------------------------------------------- | ------- | ------- | ---------- | -------------------- | ----------------- |
| + [v](#oneOf_i2_oneOf_i0_v )                             | No      | const   | No         | -                    | V                 |
| + [type](#oneOf_i2_oneOf_i0_type )                       | No      | const   | No         | -                    | Type              |
| + [request_id](#oneOf_i2_oneOf_i0_request_id )           | No      | string  | No         | -                    | Request Id        |
| + [action](#oneOf_i2_oneOf_i0_action )                   | No      | const   | No         | -                    | Action            |
| + [args](#oneOf_i2_oneOf_i0_args )                       | No      | object  | No         | In #/$defs/SpeakArgs | SpeakArgs         |
| + [timeout_ms](#oneOf_i2_oneOf_i0_timeout_ms )           | No      | integer | No         | -                    | Timeout Ms        |
| - [conversation_id](#oneOf_i2_oneOf_i0_conversation_id ) | No      | string  | No         | -                    | Conversation Id   |
| - [in_reply_to](#oneOf_i2_oneOf_i0_in_reply_to )         | No      | string  | No         | -                    | In Reply To       |
| - [model](#oneOf_i2_oneOf_i0_model )                     | No      | string  | No         | -                    | Model             |
| - [latency_ms](#oneOf_i2_oneOf_i0_latency_ms )           | No      | integer | No         | -                    | Latency Ms        |

#### <a name="oneOf_i2_oneOf_i0_v"></a>3.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i0_type"></a>3.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i0_request_id"></a>3.1.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i0_action"></a>3.1.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. Only "speak" exists today.

Specific value: `"speak"`

#### <a name="oneOf_i2_oneOf_i0_args"></a>3.1.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args`

**Title:** SpeakArgs

|                           |                   |
| ------------------------- | ----------------- |
| **Type**                  | `object`          |
| **Required**              | Yes               |
| **Additional properties** | Not allowed       |
| **Defined in**            | #/$defs/SpeakArgs |

**Description:** Arguments for speak. See SpeakArgs.

| Property                                  | Pattern | Type            | Deprecated | Definition | Title/Description |
| ----------------------------------------- | ------- | --------------- | ---------- | ---------- | ----------------- |
| + [lines](#oneOf_i2_oneOf_i0_args_lines ) | No      | array of string | No         | -          | Lines             |
| - [to](#oneOf_i2_oneOf_i0_args_to )       | No      | string          | No         | -          | To                |

##### <a name="oneOf_i2_oneOf_i0_args_lines"></a>3.1.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args > lines`

**Title:** Lines

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | Yes               |

**Description:** What he says, in order. The mod paces the lines itself. Between 1 and 8 lines, each between 1 and 256 characters. Example: ["Hello, traveller."].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 1                  |
| **Max items**        | 8                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                    | Description |
| -------------------------------------------------- | ----------- |
| [lines items](#oneOf_i2_oneOf_i0_args_lines_items) | -           |

###### <a name="oneOf_i2_oneOf_i0_args_lines_items"></a>3.1.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args > lines > lines items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 256 |

##### <a name="oneOf_i2_oneOf_i0_args_to"></a>3.1.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > args > to`

**Title:** To

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |
| **Format**   | `uuid`   |

**Description:** Private recipient. Set only for speech meant for one player: the lines reach that player alone, at any distance, and are never spoken aloud. Omit it for normal speech nearby. Explicit null is rejected. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

#### <a name="oneOf_i2_oneOf_i0_timeout_ms"></a>3.1.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 30000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

#### <a name="oneOf_i2_oneOf_i0_conversation_id"></a>3.1.7. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > conversation_id`

**Title:** Conversation Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** Groups this speech with a conversation that the mod is tracking. Generated by the mod, see PlayerChatEvent. Omit it when the speech is not part of one. Explicit null is rejected.

| Restrictions                      |                                                                                                           |
| --------------------------------- | --------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^conv_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Econv_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i0_in_reply_to"></a>3.1.8. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > in_reply_to`

**Title:** In Reply To

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** The player_chat event this speech answers. Set it only for a reply, so the mod does not count the speech as unprompted: replies skip the unprompted-speech cooldown. Omit it for speech the backend starts on its own. Explicit null is rejected. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i0_model"></a>3.1.9. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > model`

**Title:** Model

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** Dev info: the model that wrote the lines, as provider:model, e.g. groq:qwen/qwen3.8-27b. The mod may show it. Omitted when no model wrote them, for example a canned line. Explicit null is rejected.

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 80 |

#### <a name="oneOf_i2_oneOf_i0_latency_ms"></a>3.1.10. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SpeakAction > latency_ms`

**Title:** Latency Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | No        |

**Description:** Dev info: how long the model took to answer, in milliseconds. Set together with model. Omitted when no model wrote the lines. Explicit null is rejected. Example: 480.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 0      |
| **Maximum**  | &le; 600000 |

### <a name="oneOf_i2_oneOf_i1"></a>3.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction`

**Title:** SuggestRelationshipAction

|                           |                                   |
| ------------------------- | --------------------------------- |
| **Type**                  | `object`                          |
| **Required**              | No                                |
| **Additional properties** | Not allowed                       |
| **Defined in**            | #/$defs/SuggestRelationshipAction |

**Description:** Backend suggests a bounded change to how he feels about one player. The mod validates it.

| Property                                         | Pattern | Type    | Deprecated | Definition                         | Title/Description       |
| ------------------------------------------------ | ------- | ------- | ---------- | ---------------------------------- | ----------------------- |
| + [v](#oneOf_i2_oneOf_i1_v )                     | No      | const   | No         | -                                  | V                       |
| + [type](#oneOf_i2_oneOf_i1_type )               | No      | const   | No         | -                                  | Type                    |
| + [request_id](#oneOf_i2_oneOf_i1_request_id )   | No      | string  | No         | -                                  | Request Id              |
| + [action](#oneOf_i2_oneOf_i1_action )           | No      | const   | No         | -                                  | Action                  |
| + [args](#oneOf_i2_oneOf_i1_args )               | No      | object  | No         | In #/$defs/SuggestRelationshipArgs | SuggestRelationshipArgs |
| + [timeout_ms](#oneOf_i2_oneOf_i1_timeout_ms )   | No      | integer | No         | -                                  | Timeout Ms              |
| - [in_reply_to](#oneOf_i2_oneOf_i1_in_reply_to ) | No      | string  | No         | -                                  | In Reply To             |

#### <a name="oneOf_i2_oneOf_i1_v"></a>3.2.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i1_type"></a>3.2.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i1_request_id"></a>3.2.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i1_action"></a>3.2.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "suggest_relationship" suggests a feeling change; the mod validates, caps and applies it.

Specific value: `"suggest_relationship"`

#### <a name="oneOf_i2_oneOf_i1_args"></a>3.2.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args`

**Title:** SuggestRelationshipArgs

|                           |                                 |
| ------------------------- | ------------------------------- |
| **Type**                  | `object`                        |
| **Required**              | Yes                             |
| **Additional properties** | Not allowed                     |
| **Defined in**            | #/$defs/SuggestRelationshipArgs |

**Description:** Arguments for suggest_relationship. See SuggestRelationshipArgs.

| Property                                                    | Pattern | Type    | Deprecated | Definition | Title/Description |
| ----------------------------------------------------------- | ------- | ------- | ---------- | ---------- | ----------------- |
| + [player](#oneOf_i2_oneOf_i1_args_player )                 | No      | string  | No         | -          | Player            |
| + [affinity_delta](#oneOf_i2_oneOf_i1_args_affinity_delta ) | No      | integer | No         | -          | Affinity Delta    |
| + [reason](#oneOf_i2_oneOf_i1_args_reason )                 | No      | string  | No         | -          | Reason            |

##### <a name="oneOf_i2_oneOf_i1_args_player"></a>3.2.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args > player`

**Title:** Player

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** The player who spoke, in canonical 8-4-4-4-12 form. Set by the backend from the player_chat event it answers. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i2_oneOf_i1_args_affinity_delta"></a>3.2.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args > affinity_delta`

**Title:** Affinity Delta

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How much his affinity for this player moves, from -10 to 10. Negative when the player threatened, humiliated or betrayed him; positive when the player earned his trust. 0 means no change and is never sent. Example: -6.

| Restrictions |          |
| ------------ | -------- |
| **Minimum**  | &ge; -10 |
| **Maximum**  | &le; 10  |

##### <a name="oneOf_i2_oneOf_i1_args_reason"></a>3.2.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > args > reason`

**Title:** Reason

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** What the player did, in a few words, 1 to 120 characters. Logged with the change; never shown to players. Example: "threatened him for real".

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 120 |

#### <a name="oneOf_i2_oneOf_i1_timeout_ms"></a>3.2.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 30000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

#### <a name="oneOf_i2_oneOf_i1_in_reply_to"></a>3.2.7. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > SuggestRelationshipAction > in_reply_to`

**Title:** In Reply To

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** The player_chat event this suggestion comes from. Always set for this action. Explicit null is rejected. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

### <a name="oneOf_i2_oneOf_i2"></a>3.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction`

**Title:** DeliverLinesAction

|                           |                            |
| ------------------------- | -------------------------- |
| **Type**                  | `object`                   |
| **Required**              | No                         |
| **Additional properties** | Not allowed                |
| **Defined in**            | #/$defs/DeliverLinesAction |

**Description:** Backend delivers a batch of lines for one key. The mod validates it and may reject it.

| Property                                       | Pattern | Type    | Deprecated | Definition                  | Title/Description |
| ---------------------------------------------- | ------- | ------- | ---------- | --------------------------- | ----------------- |
| + [v](#oneOf_i2_oneOf_i2_v )                   | No      | const   | No         | -                           | V                 |
| + [type](#oneOf_i2_oneOf_i2_type )             | No      | const   | No         | -                           | Type              |
| + [request_id](#oneOf_i2_oneOf_i2_request_id ) | No      | string  | No         | -                           | Request Id        |
| + [action](#oneOf_i2_oneOf_i2_action )         | No      | const   | No         | -                           | Action            |
| + [args](#oneOf_i2_oneOf_i2_args )             | No      | object  | No         | In #/$defs/DeliverLinesArgs | DeliverLinesArgs  |
| + [timeout_ms](#oneOf_i2_oneOf_i2_timeout_ms ) | No      | integer | No         | -                           | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i2_v"></a>3.3.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i2_type"></a>3.3.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i2_request_id"></a>3.3.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i2_action"></a>3.3.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "deliver_lines" adds a batch of lines to the pool the mod keeps for one key.

Specific value: `"deliver_lines"`

#### <a name="oneOf_i2_oneOf_i2_args"></a>3.3.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args`

**Title:** DeliverLinesArgs

|                           |                          |
| ------------------------- | ------------------------ |
| **Type**                  | `object`                 |
| **Required**              | Yes                      |
| **Additional properties** | Not allowed              |
| **Defined in**            | #/$defs/DeliverLinesArgs |

**Description:** Arguments for deliver_lines. See DeliverLinesArgs.

| Property                                          | Pattern | Type             | Deprecated | Definition | Title/Description |
| ------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [kind](#oneOf_i2_oneOf_i2_args_kind )           | No      | enum (of string) | No         | -          | Kind              |
| + [phase](#oneOf_i2_oneOf_i2_args_phase )         | No      | enum (of string) | No         | -          | Phase             |
| + [mood](#oneOf_i2_oneOf_i2_args_mood )           | No      | enum (of string) | No         | -          | Mood              |
| - [band](#oneOf_i2_oneOf_i2_args_band )           | No      | enum (of string) | No         | -          | Band              |
| - [situation](#oneOf_i2_oneOf_i2_args_situation ) | No      | Combination      | No         | -          | Situation         |
| + [lines](#oneOf_i2_oneOf_i2_args_lines )         | No      | array of string  | No         | -          | Lines             |

##### <a name="oneOf_i2_oneOf_i2_args_kind"></a>3.3.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > kind`

**Title:** Kind

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Which kind of line the batch is for, e.g. "bark", "hint" or "hurt". Set from the lines_needed event this answers. Example: "hint".

Must be one of:
* "bark"
* "hint"
* "mutter"
* "hurt"
* "teleport"
* "meeting_opening"
* "meeting_status"
* "meeting_village"
* "meeting_bond"
* "meeting_independence"
* "meeting_closing"
* "meeting_rude"

##### <a name="oneOf_i2_oneOf_i2_args_phase"></a>3.3.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > phase`

**Title:** Phase

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Which stage of his plan the batch is for. Set from the lines_needed event. Example: "seeds".

Must be one of:
* "partner"
* "seeds"
* "proposal"
* "regime"
* "war"

##### <a name="oneOf_i2_oneOf_i2_args_mood"></a>3.3.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > mood`

**Title:** Mood

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** How he feels for this batch. Set from the lines_needed event. Example: "bored".

Must be one of:
* "calm"
* "bored"
* "irritated"

##### <a name="oneOf_i2_oneOf_i2_args_band"></a>3.3.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > band`

**Title:** Band

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** How he feels about the player, as an affinity band, for the kinds that carry one. Set from the lines_needed event. Omitted for mutter. Example: "despised".

Must be one of:
* "despised"
* "distrusted"
* "neutral"
* "liked"
* "adored"

##### <a name="oneOf_i2_oneOf_i2_args_situation"></a>3.3.5.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > situation`

**Title:** Situation

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** The world around him when he mutters. Only for mutter; omitted when none. Example: "rain".

| Any of(Option)                                       |
| ---------------------------------------------------- |
| [item 0](#oneOf_i2_oneOf_i2_args_situation_anyOf_i0) |
| [item 1](#oneOf_i2_oneOf_i2_args_situation_anyOf_i1) |

###### <a name="oneOf_i2_oneOf_i2_args_situation_anyOf_i0"></a>3.3.5.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > situation > anyOf > item 0`

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

Must be one of:
* "night"
* "rain"
* "despised_near"
* "debtor_near"
* "failed_request_near"
* "delivered_request_near"
* "returned_near"

###### <a name="oneOf_i2_oneOf_i2_args_situation_anyOf_i1"></a>3.3.5.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > situation > anyOf > item 1`

|              |        |
| ------------ | ------ |
| **Type**     | `null` |
| **Required** | No     |

##### <a name="oneOf_i2_oneOf_i2_args_lines"></a>3.3.5.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > lines`

**Title:** Lines

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | Yes               |

**Description:** The batch, between 1 and 30 lines, each between 1 and 160 characters. A line may only use the placeholders {player}, {x} and {z}; any other brace is refused. The rule is ^(?:[^{}]|\{player\}|\{x\}|\{z\})+$, so "Hi {name}." is rejected. Example: ["{player}, the seeds need water."].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 1                  |
| **Max items**        | 30                 |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                    | Description |
| -------------------------------------------------- | ----------- |
| [lines items](#oneOf_i2_oneOf_i2_args_lines_items) | -           |

###### <a name="oneOf_i2_oneOf_i2_args_lines_items"></a>3.3.5.6.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > args > lines > lines items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions                      |                                                                                                                                                                            |
| --------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                                                                                                          |
| **Max length**                    | 160                                                                                                                                                                        |
| **Must match regular expression** | ```^(?:[^{}]\|\{player\}\|\{x\}\|\{z\})+$``` [Test](https://regex101.com/?regex=%5E%28%3F%3A%5B%5E%7B%7D%5D%7C%5C%7Bplayer%5C%7D%7C%5C%7Bx%5C%7D%7C%5C%7Bz%5C%7D%29%2B%24) |

#### <a name="oneOf_i2_oneOf_i2_timeout_ms"></a>3.3.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverLinesAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 30000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i3"></a>3.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction`

**Title:** DeliverMeetingAction

|                           |                              |
| ------------------------- | ---------------------------- |
| **Type**                  | `object`                     |
| **Required**              | No                           |
| **Additional properties** | Not allowed                  |
| **Defined in**            | #/$defs/DeliverMeetingAction |

**Description:** Backend delivers the whole talk of one meeting. The mod checks it and may reject it.

| Property                                       | Pattern | Type    | Deprecated | Definition                    | Title/Description  |
| ---------------------------------------------- | ------- | ------- | ---------- | ----------------------------- | ------------------ |
| + [v](#oneOf_i2_oneOf_i3_v )                   | No      | const   | No         | -                             | V                  |
| + [type](#oneOf_i2_oneOf_i3_type )             | No      | const   | No         | -                             | Type               |
| + [request_id](#oneOf_i2_oneOf_i3_request_id ) | No      | string  | No         | -                             | Request Id         |
| + [action](#oneOf_i2_oneOf_i3_action )         | No      | const   | No         | -                             | Action             |
| + [args](#oneOf_i2_oneOf_i3_args )             | No      | object  | No         | In #/$defs/DeliverMeetingArgs | DeliverMeetingArgs |
| + [timeout_ms](#oneOf_i2_oneOf_i3_timeout_ms ) | No      | integer | No         | -                             | Timeout Ms         |

#### <a name="oneOf_i2_oneOf_i3_v"></a>3.4.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i3_type"></a>3.4.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i3_request_id"></a>3.4.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i3_action"></a>3.4.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "deliver_meeting" gives the lines of one meeting; the mod speaks them in order instead of the pools.

Specific value: `"deliver_meeting"`

#### <a name="oneOf_i2_oneOf_i3_args"></a>3.4.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args`

**Title:** DeliverMeetingArgs

|                           |                            |
| ------------------------- | -------------------------- |
| **Type**                  | `object`                   |
| **Required**              | Yes                        |
| **Additional properties** | Not allowed                |
| **Defined in**            | #/$defs/DeliverMeetingArgs |

**Description:** Arguments for deliver_meeting. See DeliverMeetingArgs.

| Property                                            | Pattern | Type            | Deprecated | Definition | Title/Description |
| --------------------------------------------------- | ------- | --------------- | ---------- | ---------- | ----------------- |
| + [meeting_id](#oneOf_i2_oneOf_i3_args_meeting_id ) | No      | string          | No         | -          | Meeting Id        |
| + [lines](#oneOf_i2_oneOf_i3_args_lines )           | No      | array of string | No         | -          | Lines             |

##### <a name="oneOf_i2_oneOf_i3_args_meeting_id"></a>3.4.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args > meeting_id`

**Title:** Meeting Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The meeting this talk is for, echoed from the meeting_needed event. Set from that event. Example: "meet_01HZX8K2M9".

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 64 |

##### <a name="oneOf_i2_oneOf_i3_args_lines"></a>3.4.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args > lines`

**Title:** Lines

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | Yes               |

**Description:** The talk, one line per topic of the meeting, in the same order as the topics. Between 2 and 7 lines, each between 1 and 200 characters. Example: ["Sit down, Luciano.", "I have been counting seeds all week."].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 2                  |
| **Max items**        | 8                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                    | Description |
| -------------------------------------------------- | ----------- |
| [lines items](#oneOf_i2_oneOf_i3_args_lines_items) | -           |

###### <a name="oneOf_i2_oneOf_i3_args_lines_items"></a>3.4.5.2.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > args > lines > lines items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 200 |

#### <a name="oneOf_i2_oneOf_i3_timeout_ms"></a>3.4.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 30000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i4"></a>3.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction`

**Title:** DeliverMeetingReplyAction

|                           |                                   |
| ------------------------- | --------------------------------- |
| **Type**                  | `object`                          |
| **Required**              | No                                |
| **Additional properties** | Not allowed                       |
| **Defined in**            | #/$defs/DeliverMeetingReplyAction |

**Description:** Backend answers the player's reply to the closing question with one ending line.

| Property                                       | Pattern | Type    | Deprecated | Definition                         | Title/Description       |
| ---------------------------------------------- | ------- | ------- | ---------- | ---------------------------------- | ----------------------- |
| + [v](#oneOf_i2_oneOf_i4_v )                   | No      | const   | No         | -                                  | V                       |
| + [type](#oneOf_i2_oneOf_i4_type )             | No      | const   | No         | -                                  | Type                    |
| + [request_id](#oneOf_i2_oneOf_i4_request_id ) | No      | string  | No         | -                                  | Request Id              |
| + [action](#oneOf_i2_oneOf_i4_action )         | No      | const   | No         | -                                  | Action                  |
| + [args](#oneOf_i2_oneOf_i4_args )             | No      | object  | No         | In #/$defs/DeliverMeetingReplyArgs | DeliverMeetingReplyArgs |
| + [timeout_ms](#oneOf_i2_oneOf_i4_timeout_ms ) | No      | integer | No         | -                                  | Timeout Ms              |

#### <a name="oneOf_i2_oneOf_i4_v"></a>3.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i4_type"></a>3.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i4_request_id"></a>3.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i4_action"></a>3.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "deliver_meeting_reply" gives the line that replaces the closing line of the meeting; the mod speaks it and ends the talk.

Specific value: `"deliver_meeting_reply"`

#### <a name="oneOf_i2_oneOf_i4_args"></a>3.5.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args`

**Title:** DeliverMeetingReplyArgs

|                           |                                 |
| ------------------------- | ------------------------------- |
| **Type**                  | `object`                        |
| **Required**              | Yes                             |
| **Additional properties** | Not allowed                     |
| **Defined in**            | #/$defs/DeliverMeetingReplyArgs |

**Description:** Arguments for deliver_meeting_reply. See DeliverMeetingReplyArgs.

| Property                                            | Pattern | Type             | Deprecated | Definition | Title/Description |
| --------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [meeting_id](#oneOf_i2_oneOf_i4_args_meeting_id ) | No      | string           | No         | -          | Meeting Id        |
| + [answer](#oneOf_i2_oneOf_i4_args_answer )         | No      | enum (of string) | No         | -          | Answer            |
| - [end](#oneOf_i2_oneOf_i4_args_end )               | No      | boolean          | No         | -          | End               |
| + [line](#oneOf_i2_oneOf_i4_args_line )             | No      | string           | No         | -          | Line              |

##### <a name="oneOf_i2_oneOf_i4_args_meeting_id"></a>3.5.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > meeting_id`

**Title:** Meeting Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The meeting this reply is for, echoed from the meeting_reply event. Set from that event. Example: "meet_01HZX8K2M9".

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 64 |

##### <a name="oneOf_i2_oneOf_i4_args_answer"></a>3.5.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > answer`

**Title:** Answer

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** "agree": a clear yes. "refuse": a clear no or hostile. "unsure": a question, a joke, off topic or ambiguous. Set by the backend. Example: "agree".

Must be one of:
* "agree"
* "refuse"
* "unsure"

##### <a name="oneOf_i2_oneOf_i4_args_end"></a>3.5.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > end`

**Title:** End

|              |           |
| ------------ | --------- |
| **Type**     | `boolean` |
| **Required** | No        |
| **Default**  | `false`   |

**Description:** True when he is done with an open talk, so the line is his farewell and the floor closes after it. False keeps the floor open. Set by the backend. Example: false.

##### <a name="oneOf_i2_oneOf_i4_args_line"></a>3.5.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > args > line`

**Title:** Line

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** What he says in reaction to the answer, and his farewell, as one spoken line of 1 to 200 characters. Set by the backend. Example: "Good. Then keep up, do not be late.".

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 200 |

#### <a name="oneOf_i2_oneOf_i4_timeout_ms"></a>3.5.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverMeetingReplyAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 30000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i5"></a>3.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction`

**Title:** DeliverOverheardVerdictAction

|                           |                                       |
| ------------------------- | ------------------------------------- |
| **Type**                  | `object`                              |
| **Required**              | No                                    |
| **Additional properties** | Not allowed                           |
| **Defined in**            | #/$defs/DeliverOverheardVerdictAction |

**Description:** Backend says how overheard words stand on his rule. The mod decides what follows.

| Property                                       | Pattern | Type    | Deprecated | Definition                             | Title/Description           |
| ---------------------------------------------- | ------- | ------- | ---------- | -------------------------------------- | --------------------------- |
| + [v](#oneOf_i2_oneOf_i5_v )                   | No      | const   | No         | -                                      | V                           |
| + [type](#oneOf_i2_oneOf_i5_type )             | No      | const   | No         | -                                      | Type                        |
| + [request_id](#oneOf_i2_oneOf_i5_request_id ) | No      | string  | No         | -                                      | Request Id                  |
| + [action](#oneOf_i2_oneOf_i5_action )         | No      | const   | No         | -                                      | Action                      |
| + [args](#oneOf_i2_oneOf_i5_args )             | No      | object  | No         | In #/$defs/DeliverOverheardVerdictArgs | DeliverOverheardVerdictArgs |
| + [timeout_ms](#oneOf_i2_oneOf_i5_timeout_ms ) | No      | integer | No         | -                                      | Timeout Ms                  |

#### <a name="oneOf_i2_oneOf_i5_v"></a>3.6.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i5_type"></a>3.6.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i5_request_id"></a>3.6.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i5_action"></a>3.6.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "deliver_overheard_verdict" counts overheard words for or against him; the mod only counts them against a player who stands as loyal.

Specific value: `"deliver_overheard_verdict"`

#### <a name="oneOf_i2_oneOf_i5_args"></a>3.6.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > args`

**Title:** DeliverOverheardVerdictArgs

|                           |                                     |
| ------------------------- | ----------------------------------- |
| **Type**                  | `object`                            |
| **Required**              | Yes                                 |
| **Additional properties** | Not allowed                         |
| **Defined in**            | #/$defs/DeliverOverheardVerdictArgs |

**Description:** Arguments for deliver_overheard_verdict. See DeliverOverheardVerdictArgs.

| Property                                      | Pattern | Type             | Deprecated | Definition | Title/Description |
| --------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [player](#oneOf_i2_oneOf_i5_args_player )   | No      | string           | No         | -          | Player            |
| + [verdict](#oneOf_i2_oneOf_i5_args_verdict ) | No      | enum (of string) | No         | -          | Verdict           |

##### <a name="oneOf_i2_oneOf_i5_args_player"></a>3.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > args > player`

**Title:** Player

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** The player the informant overheard, in canonical 8-4-4-4-12 form. Set by the backend from the informant_report event. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i2_oneOf_i5_args_verdict"></a>3.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > args > verdict`

**Title:** Verdict

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** How the overheard words stand on his rule: "agree" for him, "refuse" against him, "unsure" for anything else. Example: "refuse".

Must be one of:
* "agree"
* "refuse"
* "unsure"

#### <a name="oneOf_i2_oneOf_i5_timeout_ms"></a>3.6.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverOverheardVerdictAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 30000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i6"></a>3.7. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction`

**Title:** ComeToAction

|                           |                      |
| ------------------------- | -------------------- |
| **Type**                  | `object`             |
| **Required**              | No                   |
| **Additional properties** | Not allowed          |
| **Defined in**            | #/$defs/ComeToAction |

**Description:** Backend asks him to go to a player who called him. The mod checks the same rule again.

| Property                                       | Pattern | Type    | Deprecated | Definition            | Title/Description |
| ---------------------------------------------- | ------- | ------- | ---------- | --------------------- | ----------------- |
| + [v](#oneOf_i2_oneOf_i6_v )                   | No      | const   | No         | -                     | V                 |
| + [type](#oneOf_i2_oneOf_i6_type )             | No      | const   | No         | -                     | Type              |
| + [request_id](#oneOf_i2_oneOf_i6_request_id ) | No      | string  | No         | -                     | Request Id        |
| + [action](#oneOf_i2_oneOf_i6_action )         | No      | const   | No         | -                     | Action            |
| + [args](#oneOf_i2_oneOf_i6_args )             | No      | object  | No         | In #/$defs/ComeToArgs | ComeToArgs        |
| + [timeout_ms](#oneOf_i2_oneOf_i6_timeout_ms ) | No      | integer | No         | -                     | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i6_v"></a>3.7.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i6_type"></a>3.7.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i6_request_id"></a>3.7.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i6_action"></a>3.7.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "come_to" makes him follow the player, teleporting next to them when far. Sent only when the snapshot said he comes.

Specific value: `"come_to"`

#### <a name="oneOf_i2_oneOf_i6_args"></a>3.7.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > args`

**Title:** ComeToArgs

|                           |                    |
| ------------------------- | ------------------ |
| **Type**                  | `object`           |
| **Required**              | Yes                |
| **Additional properties** | Not allowed        |
| **Defined in**            | #/$defs/ComeToArgs |

**Description:** Arguments for come_to. See ComeToArgs.

| Property                                    | Pattern | Type   | Deprecated | Definition | Title/Description |
| ------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [player](#oneOf_i2_oneOf_i6_args_player ) | No      | string | No         | -          | Player            |

##### <a name="oneOf_i2_oneOf_i6_args_player"></a>3.7.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > args > player`

**Title:** Player

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** The player who asked him to come, in canonical 8-4-4-4-12 form. Set by the backend from the player_chat event it answers. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

#### <a name="oneOf_i2_oneOf_i6_timeout_ms"></a>3.7.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > ComeToAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i7"></a>3.8. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction`

**Title:** StopFollowingAction

|                           |                             |
| ------------------------- | --------------------------- |
| **Type**                  | `object`                    |
| **Required**              | No                          |
| **Additional properties** | Not allowed                 |
| **Defined in**            | #/$defs/StopFollowingAction |

**Description:** Backend asks him to stop following a player. The mod refuses if he is not following them.

| Property                                       | Pattern | Type    | Deprecated | Definition                   | Title/Description |
| ---------------------------------------------- | ------- | ------- | ---------- | ---------------------------- | ----------------- |
| + [v](#oneOf_i2_oneOf_i7_v )                   | No      | const   | No         | -                            | V                 |
| + [type](#oneOf_i2_oneOf_i7_type )             | No      | const   | No         | -                            | Type              |
| + [request_id](#oneOf_i2_oneOf_i7_request_id ) | No      | string  | No         | -                            | Request Id        |
| + [action](#oneOf_i2_oneOf_i7_action )         | No      | const   | No         | -                            | Action            |
| + [args](#oneOf_i2_oneOf_i7_args )             | No      | object  | No         | In #/$defs/StopFollowingArgs | StopFollowingArgs |
| + [timeout_ms](#oneOf_i2_oneOf_i7_timeout_ms ) | No      | integer | No         | -                            | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i7_v"></a>3.8.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i7_type"></a>3.8.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i7_request_id"></a>3.8.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i7_action"></a>3.8.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "stop_following" ends his follow of the player and he stays where he is. Refused when he is not following that player.

Specific value: `"stop_following"`

#### <a name="oneOf_i2_oneOf_i7_args"></a>3.8.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > args`

**Title:** StopFollowingArgs

|                           |                           |
| ------------------------- | ------------------------- |
| **Type**                  | `object`                  |
| **Required**              | Yes                       |
| **Additional properties** | Not allowed               |
| **Defined in**            | #/$defs/StopFollowingArgs |

**Description:** Arguments for stop_following. See StopFollowingArgs.

| Property                                    | Pattern | Type   | Deprecated | Definition | Title/Description |
| ------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [player](#oneOf_i2_oneOf_i7_args_player ) | No      | string | No         | -          | Player            |

##### <a name="oneOf_i2_oneOf_i7_args_player"></a>3.8.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > args > player`

**Title:** Player

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** The player he is following, in canonical 8-4-4-4-12 form. Set by the backend from the player_chat event it answers. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

#### <a name="oneOf_i2_oneOf_i7_timeout_ms"></a>3.8.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > StopFollowingAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i8"></a>3.9. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction`

**Title:** PlaySoundAction

|                           |                         |
| ------------------------- | ----------------------- |
| **Type**                  | `object`                |
| **Required**              | No                      |
| **Additional properties** | Not allowed             |
| **Defined in**            | #/$defs/PlaySoundAction |

**Description:** Backend asks the mod to play one sound from the allowlist, near him.

| Property                                       | Pattern | Type    | Deprecated | Definition               | Title/Description |
| ---------------------------------------------- | ------- | ------- | ---------- | ------------------------ | ----------------- |
| + [v](#oneOf_i2_oneOf_i8_v )                   | No      | const   | No         | -                        | V                 |
| + [type](#oneOf_i2_oneOf_i8_type )             | No      | const   | No         | -                        | Type              |
| + [request_id](#oneOf_i2_oneOf_i8_request_id ) | No      | string  | No         | -                        | Request Id        |
| + [action](#oneOf_i2_oneOf_i8_action )         | No      | const   | No         | -                        | Action            |
| + [args](#oneOf_i2_oneOf_i8_args )             | No      | object  | No         | In #/$defs/PlaySoundArgs | PlaySoundArgs     |
| + [timeout_ms](#oneOf_i2_oneOf_i8_timeout_ms ) | No      | integer | No         | -                        | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i8_v"></a>3.9.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i8_type"></a>3.9.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i8_request_id"></a>3.9.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i8_action"></a>3.9.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "play_sound" plays one named sound near him. The mod refuses a sound outside its list.

Specific value: `"play_sound"`

#### <a name="oneOf_i2_oneOf_i8_args"></a>3.9.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > args`

**Title:** PlaySoundArgs

|                           |                       |
| ------------------------- | --------------------- |
| **Type**                  | `object`              |
| **Required**              | Yes                   |
| **Additional properties** | Not allowed           |
| **Defined in**            | #/$defs/PlaySoundArgs |

**Description:** Arguments for play_sound. See PlaySoundArgs.

| Property                                  | Pattern | Type             | Deprecated | Definition | Title/Description |
| ----------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [sound](#oneOf_i2_oneOf_i8_args_sound ) | No      | enum (of string) | No         | -          | Sound             |

##### <a name="oneOf_i2_oneOf_i8_args_sound"></a>3.9.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > args > sound`

**Title:** Sound

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** The sound to play: villager_yes, villager_no, villager_celebrate, bell or thunder. Any other name is refused. Example: "bell".

Must be one of:
* "villager_yes"
* "villager_no"
* "villager_celebrate"
* "bell"
* "thunder"

#### <a name="oneOf_i2_oneOf_i8_timeout_ms"></a>3.9.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > PlaySoundAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i9"></a>3.10. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction`

**Title:** QueryAction

|                           |                     |
| ------------------------- | ------------------- |
| **Type**                  | `object`            |
| **Required**              | No                  |
| **Additional properties** | Not allowed         |
| **Defined in**            | #/$defs/QueryAction |

**Description:** Backend asks what he can see in the world. The mod answers with facts in the status.

| Property                                       | Pattern | Type    | Deprecated | Definition           | Title/Description |
| ---------------------------------------------- | ------- | ------- | ---------- | -------------------- | ----------------- |
| + [v](#oneOf_i2_oneOf_i9_v )                   | No      | const   | No         | -                    | V                 |
| + [type](#oneOf_i2_oneOf_i9_type )             | No      | const   | No         | -                    | Type              |
| + [request_id](#oneOf_i2_oneOf_i9_request_id ) | No      | string  | No         | -                    | Request Id        |
| + [action](#oneOf_i2_oneOf_i9_action )         | No      | const   | No         | -                    | Action            |
| + [args](#oneOf_i2_oneOf_i9_args )             | No      | object  | No         | In #/$defs/QueryArgs | QueryArgs         |
| + [timeout_ms](#oneOf_i2_oneOf_i9_timeout_ms ) | No      | integer | No         | -                    | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i9_v"></a>3.10.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i9_type"></a>3.10.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i9_request_id"></a>3.10.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i9_action"></a>3.10.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "query" asks the mod for real facts about the world. The answer comes in the facts of the succeeded status.

Specific value: `"query"`

#### <a name="oneOf_i2_oneOf_i9_args"></a>3.10.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args`

**Title:** QueryArgs

|                           |                   |
| ------------------------- | ----------------- |
| **Type**                  | `object`          |
| **Required**              | Yes               |
| **Additional properties** | Not allowed       |
| **Defined in**            | #/$defs/QueryArgs |

**Description:** Arguments for query. See QueryArgs.

| Property                                      | Pattern | Type  | Deprecated | Definition | Title/Description |
| --------------------------------------------- | ------- | ----- | ---------- | ---------- | ----------------- |
| + [queries](#oneOf_i2_oneOf_i9_args_queries ) | No      | array | No         | -          | Queries           |

##### <a name="oneOf_i2_oneOf_i9_args_queries"></a>3.10.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries`

**Title:** Queries

|              |         |
| ------------ | ------- |
| **Type**     | `array` |
| **Required** | Yes     |

**Description:** What to look at, in order. Between 1 and 3 items. Example: [{"kind": "village"}, {"kind": "ore", "arg": "diamond"}].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 1                  |
| **Max items**        | 3                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                    | Description                        |
| -------------------------------------------------- | ---------------------------------- |
| [QueryItem](#oneOf_i2_oneOf_i9_args_queries_items) | One thing to look at in the world. |

###### <a name="oneOf_i2_oneOf_i9_args_queries_items"></a>3.10.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries > QueryItem

**Title:** QueryItem

|                           |                   |
| ------------------------- | ----------------- |
| **Type**                  | `object`          |
| **Required**              | No                |
| **Additional properties** | Not allowed       |
| **Defined in**            | #/$defs/QueryItem |

**Description:** One thing to look at in the world.

| Property                                              | Pattern | Type             | Deprecated | Definition | Title/Description |
| ----------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [kind](#oneOf_i2_oneOf_i9_args_queries_items_kind ) | No      | enum (of string) | No         | -          | Kind              |
| - [arg](#oneOf_i2_oneOf_i9_args_queries_items_arg )   | No      | string           | No         | -          | Arg               |

###### <a name="oneOf_i2_oneOf_i9_args_queries_items_kind"></a>3.10.5.1.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries > QueryItem > kind`

**Title:** Kind

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** What to look at: "village", "structure", "ore", "recipe", "nearby" (mobs and players around him), "player" (the one talking to him) or "world" (biome, time, weather). Example: "ore".

Must be one of:
* "village"
* "structure"
* "ore"
* "recipe"
* "nearby"
* "player"
* "world"

###### <a name="oneOf_i2_oneOf_i9_args_queries_items_arg"></a>3.10.5.1.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > args > queries > QueryItem > arg`

**Title:** Arg

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** What to look for, between 1 and 40 characters: the structure name, the ore name or the item id of the recipe, in English lowercase; for "player", that player's uuid. Not used by "village", "nearby" and "world". Explicit null is rejected. Example: "diamond".

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 40 |

#### <a name="oneOf_i2_oneOf_i9_timeout_ms"></a>3.10.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > QueryAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 1500.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i10"></a>3.11. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction`

**Title:** DeliverBlackBookAction

|                           |                                |
| ------------------------- | ------------------------------ |
| **Type**                  | `object`                       |
| **Required**              | No                             |
| **Additional properties** | Not allowed                    |
| **Defined in**            | #/$defs/DeliverBlackBookAction |

**Description:** Backend sends his Black Book; the mod stores it and drops a copy when he dies.

| Property                                        | Pattern | Type    | Deprecated | Definition                      | Title/Description    |
| ----------------------------------------------- | ------- | ------- | ---------- | ------------------------------- | -------------------- |
| + [v](#oneOf_i2_oneOf_i10_v )                   | No      | const   | No         | -                               | V                    |
| + [type](#oneOf_i2_oneOf_i10_type )             | No      | const   | No         | -                               | Type                 |
| + [request_id](#oneOf_i2_oneOf_i10_request_id ) | No      | string  | No         | -                               | Request Id           |
| + [action](#oneOf_i2_oneOf_i10_action )         | No      | const   | No         | -                               | Action               |
| + [args](#oneOf_i2_oneOf_i10_args )             | No      | object  | No         | In #/$defs/DeliverBlackBookArgs | DeliverBlackBookArgs |
| + [timeout_ms](#oneOf_i2_oneOf_i10_timeout_ms ) | No      | integer | No         | -                               | Timeout Ms           |

#### <a name="oneOf_i2_oneOf_i10_v"></a>3.11.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i10_type"></a>3.11.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i10_request_id"></a>3.11.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i10_action"></a>3.11.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "deliver_black_book" replaces his private notes about players. The mod answers succeeded at once.

Specific value: `"deliver_black_book"`

#### <a name="oneOf_i2_oneOf_i10_args"></a>3.11.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args`

**Title:** DeliverBlackBookArgs

|                           |                              |
| ------------------------- | ---------------------------- |
| **Type**                  | `object`                     |
| **Required**              | Yes                          |
| **Additional properties** | Not allowed                  |
| **Defined in**            | #/$defs/DeliverBlackBookArgs |

**Description:** Arguments for deliver_black_book. See DeliverBlackBookArgs.

| Property                                       | Pattern | Type            | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | --------------- | ---------- | ---------- | ----------------- |
| + [entries](#oneOf_i2_oneOf_i10_args_entries ) | No      | array           | No         | -          | Entries           |
| - [pending](#oneOf_i2_oneOf_i10_args_pending ) | No      | array of string | No         | -          | Pending           |

##### <a name="oneOf_i2_oneOf_i10_args_entries"></a>3.11.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries`

**Title:** Entries

|              |         |
| ------------ | ------- |
| **Type**     | `array` |
| **Required** | Yes     |

**Description:** Every entry of the book, 0 to 16, one per player. Replaces the old book.

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | N/A                |
| **Max items**        | 16                 |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                     | Description                                                         |
| --------------------------------------------------- | ------------------------------------------------------------------- |
| [BookEntry](#oneOf_i2_oneOf_i10_args_entries_items) | One page of his Black Book: what he privately thinks of one player. |

###### <a name="oneOf_i2_oneOf_i10_args_entries_items"></a>3.11.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries > BookEntry

**Title:** BookEntry

|                           |                   |
| ------------------------- | ----------------- |
| **Type**                  | `object`          |
| **Required**              | No                |
| **Additional properties** | Not allowed       |
| **Defined in**            | #/$defs/BookEntry |

**Description:** One page of his Black Book: what he privately thinks of one player.

| Property                                                             | Pattern | Type   | Deprecated | Definition | Title/Description |
| -------------------------------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [player_name](#oneOf_i2_oneOf_i10_args_entries_items_player_name ) | No      | string | No         | -          | Player Name       |
| + [text](#oneOf_i2_oneOf_i10_args_entries_items_text )               | No      | string | No         | -          | Text              |

###### <a name="oneOf_i2_oneOf_i10_args_entries_items_player_name"></a>3.11.5.1.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries > BookEntry > player_name`

**Title:** Player Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The player the entry is about, 1 to 16 characters. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

###### <a name="oneOf_i2_oneOf_i10_args_entries_items_text"></a>3.11.5.1.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > entries > BookEntry > text`

**Title:** Text

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** His private note about the player, in his voice, 1 to 900 characters. Never logged at INFO. Example: "Gave me a pie. Suspicious generosity."

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 900 |

##### <a name="oneOf_i2_oneOf_i10_args_pending"></a>3.11.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > pending`

**Title:** Pending

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | No                |

**Description:** The texts of his unfinished goals, 0 to 5, each 1 to 200 characters. They become the last page of the book. Optional: an older backend sends none, so the page is left out.

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | N/A                |
| **Max items**        | 5                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                         | Description |
| ------------------------------------------------------- | ----------- |
| [pending items](#oneOf_i2_oneOf_i10_args_pending_items) | -           |

###### <a name="oneOf_i2_oneOf_i10_args_pending_items"></a>3.11.5.2.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > args > pending > pending items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 200 |

#### <a name="oneOf_i2_oneOf_i10_timeout_ms"></a>3.11.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverBlackBookAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i11"></a>3.12. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction`

**Title:** DeliverDiaryAction

|                           |                            |
| ------------------------- | -------------------------- |
| **Type**                  | `object`                   |
| **Required**              | No                         |
| **Additional properties** | Not allowed                |
| **Defined in**            | #/$defs/DeliverDiaryAction |

**Description:** Backend sends his Emperor's Diary; the mod stores it and drops a copy when he dies.

| Property                                        | Pattern | Type    | Deprecated | Definition                  | Title/Description |
| ----------------------------------------------- | ------- | ------- | ---------- | --------------------------- | ----------------- |
| + [v](#oneOf_i2_oneOf_i11_v )                   | No      | const   | No         | -                           | V                 |
| + [type](#oneOf_i2_oneOf_i11_type )             | No      | const   | No         | -                           | Type              |
| + [request_id](#oneOf_i2_oneOf_i11_request_id ) | No      | string  | No         | -                           | Request Id        |
| + [action](#oneOf_i2_oneOf_i11_action )         | No      | const   | No         | -                           | Action            |
| + [args](#oneOf_i2_oneOf_i11_args )             | No      | object  | No         | In #/$defs/DeliverDiaryArgs | DeliverDiaryArgs  |
| + [timeout_ms](#oneOf_i2_oneOf_i11_timeout_ms ) | No      | integer | No         | -                           | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i11_v"></a>3.12.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i11_type"></a>3.12.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i11_request_id"></a>3.12.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i11_action"></a>3.12.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "deliver_diary" replaces his diary, one entry per game day. The mod answers succeeded at once.

Specific value: `"deliver_diary"`

#### <a name="oneOf_i2_oneOf_i11_args"></a>3.12.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args`

**Title:** DeliverDiaryArgs

|                           |                          |
| ------------------------- | ------------------------ |
| **Type**                  | `object`                 |
| **Required**              | Yes                      |
| **Additional properties** | Not allowed              |
| **Defined in**            | #/$defs/DeliverDiaryArgs |

**Description:** Arguments for deliver_diary. See DeliverDiaryArgs.

| Property                                       | Pattern | Type  | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | ----- | ---------- | ---------- | ----------------- |
| + [entries](#oneOf_i2_oneOf_i11_args_entries ) | No      | array | No         | -          | Entries           |

##### <a name="oneOf_i2_oneOf_i11_args_entries"></a>3.12.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries`

**Title:** Entries

|              |         |
| ------------ | ------- |
| **Type**     | `array` |
| **Required** | Yes     |

**Description:** Every entry of the diary, 0 to 60, one per day. Replaces the old diary.

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | N/A                |
| **Max items**        | 60                 |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                      | Description                                                             |
| ---------------------------------------------------- | ----------------------------------------------------------------------- |
| [DiaryEntry](#oneOf_i2_oneOf_i11_args_entries_items) | One day of his Emperor's Diary: what he wrote about that Minecraft day. |

###### <a name="oneOf_i2_oneOf_i11_args_entries_items"></a>3.12.5.1.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries > DiaryEntry

**Title:** DiaryEntry

|                           |                    |
| ------------------------- | ------------------ |
| **Type**                  | `object`           |
| **Required**              | No                 |
| **Additional properties** | Not allowed        |
| **Defined in**            | #/$defs/DiaryEntry |

**Description:** One day of his Emperor's Diary: what he wrote about that Minecraft day.

| Property                                               | Pattern | Type    | Deprecated | Definition | Title/Description |
| ------------------------------------------------------ | ------- | ------- | ---------- | ---------- | ----------------- |
| + [day](#oneOf_i2_oneOf_i11_args_entries_items_day )   | No      | integer | No         | -          | Day               |
| + [text](#oneOf_i2_oneOf_i11_args_entries_items_text ) | No      | string  | No         | -          | Text              |

###### <a name="oneOf_i2_oneOf_i11_args_entries_items_day"></a>3.12.5.1.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries > DiaryEntry > day`

**Title:** Day

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The Minecraft day the entry is about, counted from 0. Example: 4.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

###### <a name="oneOf_i2_oneOf_i11_args_entries_items_text"></a>3.12.5.1.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > args > entries > DiaryEntry > text`

**Title:** Text

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** His diary entry for that day, in his voice, 1 to 600 characters. Never logged at INFO. Example: "Day four. The villagers brought bread and the hall smells of it."

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 600 |

#### <a name="oneOf_i2_oneOf_i11_timeout_ms"></a>3.12.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverDiaryAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i12"></a>3.13. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction`

**Title:** DeliverGazetteAction

|                           |                              |
| ------------------------- | ---------------------------- |
| **Type**                  | `object`                     |
| **Required**              | No                           |
| **Additional properties** | Not allowed                  |
| **Defined in**            | #/$defs/DeliverGazetteAction |

**Description:** Backend sends a Gazette edition; the mod keeps the latest and puts it on the lectern.

| Property                                        | Pattern | Type    | Deprecated | Definition                    | Title/Description  |
| ----------------------------------------------- | ------- | ------- | ---------- | ----------------------------- | ------------------ |
| + [v](#oneOf_i2_oneOf_i12_v )                   | No      | const   | No         | -                             | V                  |
| + [type](#oneOf_i2_oneOf_i12_type )             | No      | const   | No         | -                             | Type               |
| + [request_id](#oneOf_i2_oneOf_i12_request_id ) | No      | string  | No         | -                             | Request Id         |
| + [action](#oneOf_i2_oneOf_i12_action )         | No      | const   | No         | -                             | Action             |
| + [args](#oneOf_i2_oneOf_i12_args )             | No      | object  | No         | In #/$defs/DeliverGazetteArgs | DeliverGazetteArgs |
| + [timeout_ms](#oneOf_i2_oneOf_i12_timeout_ms ) | No      | integer | No         | -                             | Timeout Ms         |

#### <a name="oneOf_i2_oneOf_i12_v"></a>3.13.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i12_type"></a>3.13.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i12_request_id"></a>3.13.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i12_action"></a>3.13.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "deliver_gazette" replaces the edition the village reads. The mod answers succeeded at once.

Specific value: `"deliver_gazette"`

#### <a name="oneOf_i2_oneOf_i12_args"></a>3.13.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args`

**Title:** DeliverGazetteArgs

|                           |                            |
| ------------------------- | -------------------------- |
| **Type**                  | `object`                   |
| **Required**              | Yes                        |
| **Additional properties** | Not allowed                |
| **Defined in**            | #/$defs/DeliverGazetteArgs |

**Description:** Arguments for deliver_gazette. See DeliverGazetteArgs.

| Property                                         | Pattern | Type    | Deprecated | Definition | Title/Description |
| ------------------------------------------------ | ------- | ------- | ---------- | ---------- | ----------------- |
| + [day](#oneOf_i2_oneOf_i12_args_day )           | No      | integer | No         | -          | Day               |
| + [edition](#oneOf_i2_oneOf_i12_args_edition )   | No      | integer | No         | -          | Edition           |
| + [sections](#oneOf_i2_oneOf_i12_args_sections ) | No      | array   | No         | -          | Sections          |

##### <a name="oneOf_i2_oneOf_i12_args_day"></a>3.13.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > day`

**Title:** Day

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The Minecraft day the edition is about, counted from 0. Example: 12.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

##### <a name="oneOf_i2_oneOf_i12_args_edition"></a>3.13.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > edition`

**Title:** Edition

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The edition number, counted from 1. Example: 3.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 1 |

##### <a name="oneOf_i2_oneOf_i12_args_sections"></a>3.13.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections`

**Title:** Sections

|              |         |
| ------------ | ------- |
| **Type**     | `array` |
| **Required** | Yes     |

**Description:** The sections of the edition, 1 to 4, in reading order.

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 1                  |
| **Max items**        | 4                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                           | Description                                                          |
| --------------------------------------------------------- | -------------------------------------------------------------------- |
| [GazetteSection](#oneOf_i2_oneOf_i12_args_sections_items) | One section of a Gazette edition: what he wants the village to read. |

###### <a name="oneOf_i2_oneOf_i12_args_sections_items"></a>3.13.5.3.1. Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections > GazetteSection

**Title:** GazetteSection

|                           |                        |
| ------------------------- | ---------------------- |
| **Type**                  | `object`               |
| **Required**              | No                     |
| **Additional properties** | Not allowed            |
| **Defined in**            | #/$defs/GazetteSection |

**Description:** One section of a Gazette edition: what he wants the village to read.

| Property                                                | Pattern | Type             | Deprecated | Definition | Title/Description |
| ------------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [kind](#oneOf_i2_oneOf_i12_args_sections_items_kind ) | No      | enum (of string) | No         | -          | Kind              |
| + [text](#oneOf_i2_oneOf_i12_args_sections_items_text ) | No      | string           | No         | -          | Text              |

###### <a name="oneOf_i2_oneOf_i12_args_sections_items_kind"></a>3.13.5.3.1.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections > GazetteSection > kind`

**Title:** Kind

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** "front" is the front page, "palace" what he saw, "source" an anonymous source and "wanted" the wanted and debts. The mod writes the headings.

Must be one of:
* "front"
* "palace"
* "source"
* "wanted"

###### <a name="oneOf_i2_oneOf_i12_args_sections_items_text"></a>3.13.5.3.1.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > args > sections > GazetteSection > text`

**Title:** Text

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The section text in his voice, 1 to 450 characters. Never logged at INFO. Example: "Bread output is up. So is loyalty."

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 450 |

#### <a name="oneOf_i2_oneOf_i12_timeout_ms"></a>3.13.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > DeliverGazetteAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i13"></a>3.14. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction`

**Title:** TrackDebtAction

|                           |                         |
| ------------------------- | ----------------------- |
| **Type**                  | `object`                |
| **Required**              | No                      |
| **Additional properties** | Not allowed             |
| **Defined in**            | #/$defs/TrackDebtAction |

**Description:** Backend starts a debt: the mod keeps it, takes payments and enforces the deadline.

| Property                                        | Pattern | Type    | Deprecated | Definition               | Title/Description |
| ----------------------------------------------- | ------- | ------- | ---------- | ------------------------ | ----------------- |
| + [v](#oneOf_i2_oneOf_i13_v )                   | No      | const   | No         | -                        | V                 |
| + [type](#oneOf_i2_oneOf_i13_type )             | No      | const   | No         | -                        | Type              |
| + [request_id](#oneOf_i2_oneOf_i13_request_id ) | No      | string  | No         | -                        | Request Id        |
| + [action](#oneOf_i2_oneOf_i13_action )         | No      | const   | No         | -                        | Action            |
| + [args](#oneOf_i2_oneOf_i13_args )             | No      | object  | No         | In #/$defs/TrackDebtArgs | TrackDebtArgs     |
| + [timeout_ms](#oneOf_i2_oneOf_i13_timeout_ms ) | No      | integer | No         | -                        | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i13_v"></a>3.14.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i13_type"></a>3.14.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i13_request_id"></a>3.14.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i13_action"></a>3.14.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "track_debt" starts a debt the player owes him. The mod refuses a name it cannot find.

Specific value: `"track_debt"`

#### <a name="oneOf_i2_oneOf_i13_args"></a>3.14.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args`

**Title:** TrackDebtArgs

|                           |                       |
| ------------------------- | --------------------- |
| **Type**                  | `object`              |
| **Required**              | Yes                   |
| **Additional properties** | Not allowed           |
| **Defined in**            | #/$defs/TrackDebtArgs |

**Description:** Arguments for track_debt. See TrackDebtArgs.

| Property                                               | Pattern | Type    | Deprecated | Definition | Title/Description |
| ------------------------------------------------------ | ------- | ------- | ---------- | ---------- | ----------------- |
| + [goal_id](#oneOf_i2_oneOf_i13_args_goal_id )         | No      | integer | No         | -          | Goal Id           |
| + [player_name](#oneOf_i2_oneOf_i13_args_player_name ) | No      | string  | No         | -          | Player Name       |
| + [item](#oneOf_i2_oneOf_i13_args_item )               | No      | string  | No         | -          | Item              |
| + [amount](#oneOf_i2_oneOf_i13_args_amount )           | No      | integer | No         | -          | Amount            |
| + [days](#oneOf_i2_oneOf_i13_args_days )               | No      | integer | No         | -          | Days              |

##### <a name="oneOf_i2_oneOf_i13_args_goal_id"></a>3.14.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > goal_id`

**Title:** Goal Id

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The id of the goal the debt belongs to, as the backend gave it. Echoed back on the paid_debt and debt_overdue events. Example: 3.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 1 |

##### <a name="oneOf_i2_oneOf_i13_args_player_name"></a>3.14.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > player_name`

**Title:** Player Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The player who owes him, by in-game name, 1 to 16 characters. The mod finds the player online or in its name cache. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i2_oneOf_i13_args_item"></a>3.14.5.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > item`

**Title:** Item

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The item the player owes him: a namespaced Minecraft item id the mod allows. The mod refuses the rest. Example: "minecraft:bread".

| Restrictions                      |                                                                                                                         |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| **Max length**                    | 80                                                                                                                      |
| **Must match regular expression** | ```^[a-z0-9_.-]+:[a-z0-9_/.-]+$``` [Test](https://regex101.com/?regex=%5E%5Ba-z0-9_.-%5D%2B%3A%5Ba-z0-9_%2F.-%5D%2B%24) |

##### <a name="oneOf_i2_oneOf_i13_args_amount"></a>3.14.5.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > amount`

**Title:** Amount

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many of the item the player owes him, from 1 to 64. Example: 10.

| Restrictions |         |
| ------------ | ------- |
| **Minimum**  | &ge; 1  |
| **Maximum**  | &le; 64 |

##### <a name="oneOf_i2_oneOf_i13_args_days"></a>3.14.5.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > args > days`

**Title:** Days

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many Minecraft days the player has before the request runs out, from 1 to 7. Example: 2.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 1 |
| **Maximum**  | &le; 7 |

#### <a name="oneOf_i2_oneOf_i13_timeout_ms"></a>3.14.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > TrackDebtAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

### <a name="oneOf_i2_oneOf_i14"></a>3.15. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction`

**Title:** NameSoldierAction

|                           |                           |
| ------------------------- | ------------------------- |
| **Type**                  | `object`                  |
| **Required**              | No                        |
| **Additional properties** | Not allowed               |
| **Defined in**            | #/$defs/NameSoldierAction |

**Description:** Backend names a soldier who has none. The mod refuses an unknown soldier or a bad name.

| Property                                        | Pattern | Type    | Deprecated | Definition                 | Title/Description |
| ----------------------------------------------- | ------- | ------- | ---------- | -------------------------- | ----------------- |
| + [v](#oneOf_i2_oneOf_i14_v )                   | No      | const   | No         | -                          | V                 |
| + [type](#oneOf_i2_oneOf_i14_type )             | No      | const   | No         | -                          | Type              |
| + [request_id](#oneOf_i2_oneOf_i14_request_id ) | No      | string  | No         | -                          | Request Id        |
| + [action](#oneOf_i2_oneOf_i14_action )         | No      | const   | No         | -                          | Action            |
| + [args](#oneOf_i2_oneOf_i14_args )             | No      | object  | No         | In #/$defs/NameSoldierArgs | NameSoldierArgs   |
| + [timeout_ms](#oneOf_i2_oneOf_i14_timeout_ms ) | No      | integer | No         | -                          | Timeout Ms        |

#### <a name="oneOf_i2_oneOf_i14_v"></a>3.15.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i2_oneOf_i14_type"></a>3.15.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action".

Specific value: `"action"`

#### <a name="oneOf_i2_oneOf_i14_request_id"></a>3.15.3. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the backend: act_ followed by 16 random hex characters. Unique per action; every action_status for this action echoes it. Example: act_3fa9c01b7e2d4f60.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i2_oneOf_i14_action"></a>3.15.4. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > action`

**Title:** Action

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the allowlisted action. "name_soldier" gives a new soldier its name. The mod refuses a soldier it cannot find or one that already has a name.

Specific value: `"name_soldier"`

#### <a name="oneOf_i2_oneOf_i14_args"></a>3.15.5. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > args`

**Title:** NameSoldierArgs

|                           |                         |
| ------------------------- | ----------------------- |
| **Type**                  | `object`                |
| **Required**              | Yes                     |
| **Additional properties** | Not allowed             |
| **Defined in**            | #/$defs/NameSoldierArgs |

**Description:** Arguments for name_soldier. See NameSoldierArgs.

| Property                                                 | Pattern | Type   | Deprecated | Definition | Title/Description |
| -------------------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [soldier_uuid](#oneOf_i2_oneOf_i14_args_soldier_uuid ) | No      | string | No         | -          | Soldier Uuid      |
| + [name](#oneOf_i2_oneOf_i14_args_name )                 | No      | string | No         | -          | Name              |

##### <a name="oneOf_i2_oneOf_i14_args_soldier_uuid"></a>3.15.5.1. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > args > soldier_uuid`

**Title:** Soldier Uuid

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** Minecraft UUID of the soldier, as the soldier_recruited event gave it. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i2_oneOf_i14_args_name"></a>3.15.5.2. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > args > name`

**Title:** Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The name he gives the soldier, 1 to 24 characters, no emoji. Example: "Brutus Cornbreaker".

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 24 |

#### <a name="oneOf_i2_oneOf_i14_timeout_ms"></a>3.15.6. Property `Machiavillager bridge protocol > oneOf > item 2 > oneOf > NameSoldierAction > timeout_ms`

**Title:** Timeout Ms

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How long the mod may take before the action is reported as failed with reason timeout, in milliseconds. Between 100 and 120000. Example: 5000.

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 100    |
| **Maximum**  | &le; 120000 |

## <a name="oneOf_i3"></a>4. Property `Machiavillager bridge protocol > oneOf > ActionStatus`

**Title:** ActionStatus

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** Mod reports how an action request is going. The status selects the shape.

| One of(Option)                    |
| --------------------------------- |
| [Accepted](#oneOf_i3_oneOf_i0)    |
| [Running](#oneOf_i3_oneOf_i1)     |
| [Succeeded](#oneOf_i3_oneOf_i2)   |
| [Failed](#oneOf_i3_oneOf_i3)      |
| [Rejected](#oneOf_i3_oneOf_i4)    |
| [Interrupted](#oneOf_i3_oneOf_i5) |

### <a name="oneOf_i3_oneOf_i0"></a>4.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted`

**Title:** Accepted

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `object`         |
| **Required**              | No               |
| **Additional properties** | Not allowed      |
| **Defined in**            | #/$defs/Accepted |

**Description:** The mod took the request and will try to run it.

| Property                                       | Pattern | Type   | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i3_oneOf_i0_v )                   | No      | const  | No         | -          | V                 |
| + [type](#oneOf_i3_oneOf_i0_type )             | No      | const  | No         | -          | Type              |
| + [request_id](#oneOf_i3_oneOf_i0_request_id ) | No      | string | No         | -          | Request Id        |
| + [status](#oneOf_i3_oneOf_i0_status )         | No      | const  | No         | -          | Status            |

#### <a name="oneOf_i3_oneOf_i0_v"></a>4.1.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i3_oneOf_i0_type"></a>4.1.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action_status".

Specific value: `"action_status"`

#### <a name="oneOf_i3_oneOf_i0_request_id"></a>4.1.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The request_id of the action this status is about. Echoed from the action.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i3_oneOf_i0_status"></a>4.1.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Accepted > status`

**Title:** Status

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Progress. "accepted": the mod took the action and will try to run it.

Specific value: `"accepted"`

### <a name="oneOf_i3_oneOf_i1"></a>4.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running`

**Title:** Running

|                           |                 |
| ------------------------- | --------------- |
| **Type**                  | `object`        |
| **Required**              | No              |
| **Additional properties** | Not allowed     |
| **Defined in**            | #/$defs/Running |

**Description:** The mod has started performing the action.

| Property                                       | Pattern | Type   | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i3_oneOf_i1_v )                   | No      | const  | No         | -          | V                 |
| + [type](#oneOf_i3_oneOf_i1_type )             | No      | const  | No         | -          | Type              |
| + [request_id](#oneOf_i3_oneOf_i1_request_id ) | No      | string | No         | -          | Request Id        |
| + [status](#oneOf_i3_oneOf_i1_status )         | No      | const  | No         | -          | Status            |

#### <a name="oneOf_i3_oneOf_i1_v"></a>4.2.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i3_oneOf_i1_type"></a>4.2.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action_status".

Specific value: `"action_status"`

#### <a name="oneOf_i3_oneOf_i1_request_id"></a>4.2.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The request_id of the action this status is about. Echoed from the action.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i3_oneOf_i1_status"></a>4.2.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Running > status`

**Title:** Status

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Progress. "running": the mod has started the action.

Specific value: `"running"`

### <a name="oneOf_i3_oneOf_i2"></a>4.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded`

**Title:** Succeeded

|                           |                   |
| ------------------------- | ----------------- |
| **Type**                  | `object`          |
| **Required**              | No                |
| **Additional properties** | Not allowed       |
| **Defined in**            | #/$defs/Succeeded |

**Description:** The action finished. Nothing else to report.

| Property                                       | Pattern | Type            | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | --------------- | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i3_oneOf_i2_v )                   | No      | const           | No         | -          | V                 |
| + [type](#oneOf_i3_oneOf_i2_type )             | No      | const           | No         | -          | Type              |
| + [request_id](#oneOf_i3_oneOf_i2_request_id ) | No      | string          | No         | -          | Request Id        |
| + [status](#oneOf_i3_oneOf_i2_status )         | No      | const           | No         | -          | Status            |
| - [facts](#oneOf_i3_oneOf_i2_facts )           | No      | array of string | No         | -          | Facts             |

#### <a name="oneOf_i3_oneOf_i2_v"></a>4.3.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i3_oneOf_i2_type"></a>4.3.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action_status".

Specific value: `"action_status"`

#### <a name="oneOf_i3_oneOf_i2_request_id"></a>4.3.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The request_id of the action this status is about. Echoed from the action.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i3_oneOf_i2_status"></a>4.3.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > status`

**Title:** Status

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Terminal. "succeeded": the action finished. Only a query carries facts.

Specific value: `"succeeded"`

#### <a name="oneOf_i3_oneOf_i2_facts"></a>4.3.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > facts`

**Title:** Facts

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | No                |

**Description:** What the mod saw, one short fact per item, between 1 and 160 characters, at most 8. Set only when the action was a query. An empty answer is still a fact, for example that nothing was found. Explicit null is rejected. Example: ["nearest village at x=-1569 z=-334, about 212 blocks NE"].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | N/A                |
| **Max items**        | 8                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be               | Description |
| --------------------------------------------- | ----------- |
| [facts items](#oneOf_i3_oneOf_i2_facts_items) | -           |

##### <a name="oneOf_i3_oneOf_i2_facts_items"></a>4.3.5.1. Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Succeeded > facts > facts items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 160 |

### <a name="oneOf_i3_oneOf_i3"></a>4.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed`

**Title:** Failed

|                           |                |
| ------------------------- | -------------- |
| **Type**                  | `object`       |
| **Required**              | No             |
| **Additional properties** | Not allowed    |
| **Defined in**            | #/$defs/Failed |

**Description:** The action could not be completed. The reason says why.

| Property                                       | Pattern | Type   | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i3_oneOf_i3_v )                   | No      | const  | No         | -          | V                 |
| + [type](#oneOf_i3_oneOf_i3_type )             | No      | const  | No         | -          | Type              |
| + [request_id](#oneOf_i3_oneOf_i3_request_id ) | No      | string | No         | -          | Request Id        |
| + [status](#oneOf_i3_oneOf_i3_status )         | No      | const  | No         | -          | Status            |
| + [reason](#oneOf_i3_oneOf_i3_reason )         | No      | string | No         | -          | Reason            |

#### <a name="oneOf_i3_oneOf_i3_v"></a>4.4.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i3_oneOf_i3_type"></a>4.4.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action_status".

Specific value: `"action_status"`

#### <a name="oneOf_i3_oneOf_i3_request_id"></a>4.4.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The request_id of the action this status is about. Echoed from the action.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i3_oneOf_i3_status"></a>4.4.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > status`

**Title:** Status

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Terminal. "failed": the action could not be completed.

Specific value: `"failed"`

#### <a name="oneOf_i3_oneOf_i3_reason"></a>4.4.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Failed > reason`

**Title:** Reason

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Why the action failed, in up to 200 characters. Set by the mod, or by the backend when the mod disconnects ("disconnected") or does not answer in time ("timeout"). Example: "disconnected".

| Restrictions   |     |
| -------------- | --- |
| **Max length** | 200 |

### <a name="oneOf_i3_oneOf_i4"></a>4.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected`

**Title:** Rejected

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `object`         |
| **Required**              | No               |
| **Additional properties** | Not allowed      |
| **Defined in**            | #/$defs/Rejected |

**Description:** The mod refused the request before starting it. The reason says why.

| Property                                       | Pattern | Type   | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | ------ | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i3_oneOf_i4_v )                   | No      | const  | No         | -          | V                 |
| + [type](#oneOf_i3_oneOf_i4_type )             | No      | const  | No         | -          | Type              |
| + [request_id](#oneOf_i3_oneOf_i4_request_id ) | No      | string | No         | -          | Request Id        |
| + [status](#oneOf_i3_oneOf_i4_status )         | No      | const  | No         | -          | Status            |
| + [reason](#oneOf_i3_oneOf_i4_reason )         | No      | string | No         | -          | Reason            |

#### <a name="oneOf_i3_oneOf_i4_v"></a>4.5.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i3_oneOf_i4_type"></a>4.5.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action_status".

Specific value: `"action_status"`

#### <a name="oneOf_i3_oneOf_i4_request_id"></a>4.5.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The request_id of the action this status is about. Echoed from the action.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i3_oneOf_i4_status"></a>4.5.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > status`

**Title:** Status

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Terminal. "rejected": the mod refused the action before starting it.

Specific value: `"rejected"`

#### <a name="oneOf_i3_oneOf_i4_reason"></a>4.5.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Rejected > reason`

**Title:** Reason

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Why the mod refused the action, in up to 200 characters. Example: "unknown action: run_command".

| Restrictions   |     |
| -------------- | --- |
| **Max length** | 200 |

### <a name="oneOf_i3_oneOf_i5"></a>4.6. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted`

**Title:** Interrupted

|                           |                     |
| ------------------------- | ------------------- |
| **Type**                  | `object`            |
| **Required**              | No                  |
| **Additional properties** | Not allowed         |
| **Defined in**            | #/$defs/Interrupted |

**Description:** The action started but stopped early. Reports how many lines were spoken.

| Property                                       | Pattern | Type    | Deprecated | Definition | Title/Description |
| ---------------------------------------------- | ------- | ------- | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i3_oneOf_i5_v )                   | No      | const   | No         | -          | V                 |
| + [type](#oneOf_i3_oneOf_i5_type )             | No      | const   | No         | -          | Type              |
| + [request_id](#oneOf_i3_oneOf_i5_request_id ) | No      | string  | No         | -          | Request Id        |
| + [status](#oneOf_i3_oneOf_i5_status )         | No      | const   | No         | -          | Status            |
| + [spoken](#oneOf_i3_oneOf_i5_spoken )         | No      | integer | No         | -          | Spoken            |
| + [of](#oneOf_i3_oneOf_i5_of )                 | No      | integer | No         | -          | Of                |

#### <a name="oneOf_i3_oneOf_i5_v"></a>4.6.1. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i3_oneOf_i5_type"></a>4.6.2. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "action_status".

Specific value: `"action_status"`

#### <a name="oneOf_i3_oneOf_i5_request_id"></a>4.6.3. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > request_id`

**Title:** Request Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The request_id of the action this status is about. Echoed from the action.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^act_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eact_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i3_oneOf_i5_status"></a>4.6.4. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > status`

**Title:** Status

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Terminal. "interrupted": the action started and stopped early, because a player talked over him.

Specific value: `"interrupted"`

#### <a name="oneOf_i3_oneOf_i5_spoken"></a>4.6.5. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > spoken`

**Title:** Spoken

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many lines were spoken before the interruption. 0 or more. Example: 2.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

#### <a name="oneOf_i3_oneOf_i5_of"></a>4.6.6. Property `Machiavillager bridge protocol > oneOf > ActionStatus > oneOf > Interrupted > of`

**Title:** Of

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many lines the action asked for, between 1 and 8. Example: 5.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 1 |
| **Maximum**  | &le; 8 |

## <a name="oneOf_i4"></a>5. Property `Machiavillager bridge protocol > oneOf > item 4`

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

| One of(Option)                              |
| ------------------------------------------- |
| [PlayerChatEvent](#oneOf_i4_oneOf_i0)       |
| [DevModelEvent](#oneOf_i4_oneOf_i1)         |
| [LinesNeededEvent](#oneOf_i4_oneOf_i2)      |
| [MeetingNeededEvent](#oneOf_i4_oneOf_i3)    |
| [MeetingReplyEvent](#oneOf_i4_oneOf_i4)     |
| [GameEventEvent](#oneOf_i4_oneOf_i5)        |
| [SettingsChangedEvent](#oneOf_i4_oneOf_i6)  |
| [MemoryWipedEvent](#oneOf_i4_oneOf_i7)      |
| [SoldierRecruitedEvent](#oneOf_i4_oneOf_i8) |
| [InformantReportEvent](#oneOf_i4_oneOf_i9)  |

### <a name="oneOf_i4_oneOf_i0"></a>5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent`

**Title:** PlayerChatEvent

|                           |                         |
| ------------------------- | ----------------------- |
| **Type**                  | `object`                |
| **Required**              | No                      |
| **Additional properties** | Not allowed             |
| **Defined in**            | #/$defs/PlayerChatEvent |

**Description:** Mod reports that a player spoke. No reply is expected; the backend decides whether to act.

| Property                                                 | Pattern | Type   | Deprecated | Definition                | Title/Description |
| -------------------------------------------------------- | ------- | ------ | ---------- | ------------------------- | ----------------- |
| + [v](#oneOf_i4_oneOf_i0_v )                             | No      | const  | No         | -                         | V                 |
| + [type](#oneOf_i4_oneOf_i0_type )                       | No      | const  | No         | -                         | Type              |
| + [event_id](#oneOf_i4_oneOf_i0_event_id )               | No      | string | No         | -                         | Event Id          |
| + [event](#oneOf_i4_oneOf_i0_event )                     | No      | const  | No         | -                         | Event             |
| + [occurred_at](#oneOf_i4_oneOf_i0_occurred_at )         | No      | string | No         | -                         | Occurred At       |
| + [data](#oneOf_i4_oneOf_i0_data )                       | No      | object | No         | In #/$defs/PlayerChatData | PlayerChatData    |
| - [conversation_id](#oneOf_i4_oneOf_i0_conversation_id ) | No      | string | No         | -                         | Conversation Id   |

#### <a name="oneOf_i4_oneOf_i0_v"></a>5.1.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i0_type"></a>5.1.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i0_event_id"></a>5.1.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i0_event"></a>5.1.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. Only "player_chat" exists today.

Specific value: `"player_chat"`

#### <a name="oneOf_i4_oneOf_i0_occurred_at"></a>5.1.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod saw the chat, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i0_data"></a>5.1.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data`

**Title:** PlayerChatData

|                           |                        |
| ------------------------- | ---------------------- |
| **Type**                  | `object`               |
| **Required**              | Yes                    |
| **Additional properties** | Not allowed            |
| **Defined in**            | #/$defs/PlayerChatData |

**Description:** Who said what. See PlayerChatData.

| Property                                                            | Pattern | Type             | Deprecated | Definition              | Title/Description  |
| ------------------------------------------------------------------- | ------- | ---------------- | ---------- | ----------------------- | ------------------ |
| + [player_uuid](#oneOf_i4_oneOf_i0_data_player_uuid )               | No      | string           | No         | -                       | Player Uuid        |
| + [player_name](#oneOf_i4_oneOf_i0_data_player_name )               | No      | string           | No         | -                       | Player Name        |
| + [text](#oneOf_i4_oneOf_i0_data_text )                             | No      | string           | No         | -                       | Text               |
| + [addressed](#oneOf_i4_oneOf_i0_data_addressed )                   | No      | enum (of string) | No         | -                       | Addressed          |
| - [npc](#oneOf_i4_oneOf_i0_data_npc )                               | No      | object           | No         | In #/$defs/NpcSnapshot  | NpcSnapshot        |
| - [stance](#oneOf_i4_oneOf_i0_data_stance )                         | No      | enum (of string) | No         | -                       | Stance             |
| - [stance_minutes_ago](#oneOf_i4_oneOf_i0_data_stance_minutes_ago ) | No      | integer          | No         | -                       | Stance Minutes Ago |
| - [ledger](#oneOf_i4_oneOf_i0_data_ledger )                         | No      | object           | No         | In #/$defs/PlayerLedger | PlayerLedger       |
| - [scheme](#oneOf_i4_oneOf_i0_data_scheme )                         | No      | enum (of string) | No         | -                       | Scheme             |

##### <a name="oneOf_i4_oneOf_i0_data_player_uuid"></a>5.1.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > player_uuid`

**Title:** Player Uuid

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** Minecraft UUID of the player who spoke, in canonical 8-4-4-4-12 form. Set by the mod. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i4_oneOf_i0_data_player_name"></a>5.1.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > player_name`

**Title:** Player Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The player's in-game name, 1 to 16 characters. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i4_oneOf_i0_data_text"></a>5.1.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > text`

**Title:** Text

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** What the player typed, 1 to 256 characters. Set by the mod. Chat text is never logged at INFO. Example: "hi".

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 256 |

##### <a name="oneOf_i4_oneOf_i0_data_addressed"></a>5.1.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > addressed`

**Title:** Addressed

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Why the mod forwarded this line. Set by the mod. "name": the player used his name. "conversation": the line continues a conversation the mod is tracking. "near": nearby speech without his name. "butt_in": the player talked over him while he was speaking. "private": the @m channel. The text is private and is never voice.

Must be one of:
* "name"
* "conversation"
* "near"
* "butt_in"
* "private"

##### <a name="oneOf_i4_oneOf_i0_data_npc"></a>5.1.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc`

**Title:** NpcSnapshot

|                           |                     |
| ------------------------- | ------------------- |
| **Type**                  | `object`            |
| **Required**              | No                  |
| **Additional properties** | Not allowed         |
| **Defined in**            | #/$defs/NpcSnapshot |

**Description:** His state when the player spoke. Set by the mod. Optional: without it the backend answers without game state.

| Property                                                            | Pattern | Type             | Deprecated | Definition | Title/Description |
| ------------------------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [phase](#oneOf_i4_oneOf_i0_data_npc_phase )                       | No      | enum (of string) | No         | -          | Phase             |
| + [mood](#oneOf_i4_oneOf_i0_data_npc_mood )                         | No      | enum (of string) | No         | -          | Mood              |
| + [affinity](#oneOf_i4_oneOf_i0_data_npc_affinity )                 | No      | integer          | No         | -          | Affinity          |
| + [independence](#oneOf_i4_oneOf_i0_data_npc_independence )         | No      | integer          | No         | -          | Independence      |
| - [nearby_players](#oneOf_i4_oneOf_i0_data_npc_nearby_players )     | No      | array of string  | No         | -          | Nearby Players    |
| + [dimension](#oneOf_i4_oneOf_i0_data_npc_dimension )               | No      | string           | No         | -          | Dimension         |
| + [x](#oneOf_i4_oneOf_i0_data_npc_x )                               | No      | integer          | No         | -          | X                 |
| + [y](#oneOf_i4_oneOf_i0_data_npc_y )                               | No      | integer          | No         | -          | Y                 |
| + [z](#oneOf_i4_oneOf_i0_data_npc_z )                               | No      | integer          | No         | -          | Z                 |
| + [if_asked_to_come](#oneOf_i4_oneOf_i0_data_npc_if_asked_to_come ) | No      | enum (of string) | No         | -          | If Asked To Come  |
| - [insults_opt_out](#oneOf_i4_oneOf_i0_data_npc_insults_opt_out )   | No      | boolean          | No         | -          | Insults Opt Out   |
| - [day](#oneOf_i4_oneOf_i0_data_npc_day )                           | No      | integer          | No         | -          | Day               |

###### <a name="oneOf_i4_oneOf_i0_data_npc_phase"></a>5.1.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > phase`

**Title:** Phase

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Which stage of his plan he is in. Set by the mod from its Phase enum, lowercased. Example: "seeds".

Must be one of:
* "partner"
* "seeds"
* "proposal"
* "regime"
* "war"

###### <a name="oneOf_i4_oneOf_i0_data_npc_mood"></a>5.1.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > mood`

**Title:** Mood

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** How he feels right now. Set by the mod from its Mood enum, lowercased. Example: "bored".

Must be one of:
* "calm"
* "bored"
* "irritated"

###### <a name="oneOf_i4_oneOf_i0_data_npc_affinity"></a>5.1.6.5.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > affinity`

**Title:** Affinity

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How much he likes the player who spoke, from 0 (despises) to 100 (adores). Set by the mod. Example: 37.

| Restrictions |          |
| ------------ | -------- |
| **Minimum**  | &ge; 0   |
| **Maximum**  | &le; 100 |

###### <a name="oneOf_i4_oneOf_i0_data_npc_independence"></a>5.1.6.5.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > independence`

**Title:** Independence

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How far he has broken away from his loyal partner role, from 0 (loyal) to 100 (answers to no one). Set by the mod. Example: 63.

| Restrictions |          |
| ------------ | -------- |
| **Minimum**  | &ge; 0   |
| **Maximum**  | &le; 100 |

###### <a name="oneOf_i4_oneOf_i0_data_npc_nearby_players"></a>5.1.6.5.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > nearby_players`

**Title:** Nearby Players

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | No                |

**Description:** Names of the players within reach of him, up to 16. Empty when nobody is near. Set by the mod. Example: ["Luciano", "Ana"].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | N/A                |
| **Max items**        | 16                 |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                                          | Description |
| ------------------------------------------------------------------------ | ----------- |
| [nearby_players items](#oneOf_i4_oneOf_i0_data_npc_nearby_players_items) | -           |

###### <a name="oneOf_i4_oneOf_i0_data_npc_nearby_players_items"></a>5.1.6.5.5.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > nearby_players > nearby_players items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

###### <a name="oneOf_i4_oneOf_i0_data_npc_dimension"></a>5.1.6.5.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > dimension`

**Title:** Dimension

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The dimension he is in, as a namespaced id. Set by the mod. Example: "minecraft:the_nether".

| Restrictions                      |                                                                                                                         |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| **Min length**                    | 3                                                                                                                       |
| **Max length**                    | 64                                                                                                                      |
| **Must match regular expression** | ```^[a-z0-9_.-]+:[a-z0-9_./-]+$``` [Test](https://regex101.com/?regex=%5E%5Ba-z0-9_.-%5D%2B%3A%5Ba-z0-9_.%2F-%5D%2B%24) |

###### <a name="oneOf_i4_oneOf_i0_data_npc_x"></a>5.1.6.5.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > x`

**Title:** X

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** His block x coordinate. Set by the mod. Example: 120.

| Restrictions |                |
| ------------ | -------------- |
| **Minimum**  | &ge; -30000000 |
| **Maximum**  | &le; 30000000  |

###### <a name="oneOf_i4_oneOf_i0_data_npc_y"></a>5.1.6.5.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > y`

**Title:** Y

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** His block y coordinate. Set by the mod. Example: 64.

| Restrictions |            |
| ------------ | ---------- |
| **Minimum**  | &ge; -2048 |
| **Maximum**  | &le; 2048  |

###### <a name="oneOf_i4_oneOf_i0_data_npc_z"></a>5.1.6.5.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > z`

**Title:** Z

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** His block z coordinate. Set by the mod. Example: -340.

| Restrictions |                |
| ------------ | -------------- |
| **Minimum**  | &ge; -30000000 |
| **Maximum**  | &le; 30000000  |

###### <a name="oneOf_i4_oneOf_i0_data_npc_if_asked_to_come"></a>5.1.6.5.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > if_asked_to_come`

**Title:** If Asked To Come

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** What he does if the player who spoke asks him to come, decided by the mod. "comes": he is calm and cares about the player, so a come_to would be accepted. "refuses": he is not calm or does not care enough. "other_dimension": the player is in another dimension, and he never crosses one. "just_came": he would go, but he went to this player less than 30 seconds ago, so a come_to would be refused. Example: "comes".

Must be one of:
* "comes"
* "refuses"
* "other_dimension"
* "just_came"

###### <a name="oneOf_i4_oneOf_i0_data_npc_insults_opt_out"></a>5.1.6.5.11. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > insults_opt_out`

**Title:** Insults Opt Out

|              |           |
| ------------ | --------- |
| **Type**     | `boolean` |
| **Required** | No        |
| **Default**  | `false`   |

**Description:** Whether the player who spoke asked him not to insult them, with the mod's insults command. Set by the mod; absent means false. Example: true.

###### <a name="oneOf_i4_oneOf_i0_data_npc_day"></a>5.1.6.5.12. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > npc > day`

**Title:** Day

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | No        |

**Description:** The Minecraft day he is in, counted from the overworld day time. Set by the mod. Optional: without it the backend does not say when a request is due. Example: 4.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

##### <a name="oneOf_i4_oneOf_i0_data_stance"></a>5.1.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > stance`

**Title:** Stance

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** Where this player stands on his plan. Set by the mod when it knows. Optional: without it the backend uses the affinity rules only. "undecided", "ally" or "dissident". Explicit null is rejected. Example: "ally".

Must be one of:
* "undecided"
* "ally"
* "dissident"

##### <a name="oneOf_i4_oneOf_i0_data_stance_minutes_ago"></a>5.1.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > stance_minutes_ago`

**Title:** Stance Minutes Ago

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | No        |

**Description:** Minutes since this player last answered his proposal. Set by the mod, and only sent with stance. Optional: without it the backend does not say when. Explicit null is rejected. Example: 12.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

##### <a name="oneOf_i4_oneOf_i0_data_ledger"></a>5.1.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger`

**Title:** PlayerLedger

|                           |                      |
| ------------------------- | -------------------- |
| **Type**                  | `object`             |
| **Required**              | No                   |
| **Additional properties** | Not allowed          |
| **Defined in**            | #/$defs/PlayerLedger |

**Description:** What he has counted about this player. Set by the mod when it has a ledger of them. Optional: without it the backend says nothing of the record. Explicit null is rejected. Example: {"killed_him": 3, "gifts": 2, "requests_delivered": 0, "requests_failed": 1, "player_deaths": 0, "days_since_first_met": 12, "days_since_last_seen": 1}.

| Property                                                                       | Pattern | Type    | Deprecated | Definition | Title/Description    |
| ------------------------------------------------------------------------------ | ------- | ------- | ---------- | ---------- | -------------------- |
| + [killed_him](#oneOf_i4_oneOf_i0_data_ledger_killed_him )                     | No      | integer | No         | -          | Killed Him           |
| + [gifts](#oneOf_i4_oneOf_i0_data_ledger_gifts )                               | No      | integer | No         | -          | Gifts                |
| + [requests_delivered](#oneOf_i4_oneOf_i0_data_ledger_requests_delivered )     | No      | integer | No         | -          | Requests Delivered   |
| + [requests_failed](#oneOf_i4_oneOf_i0_data_ledger_requests_failed )           | No      | integer | No         | -          | Requests Failed      |
| + [player_deaths](#oneOf_i4_oneOf_i0_data_ledger_player_deaths )               | No      | integer | No         | -          | Player Deaths        |
| + [days_since_first_met](#oneOf_i4_oneOf_i0_data_ledger_days_since_first_met ) | No      | integer | No         | -          | Days Since First Met |
| + [days_since_last_seen](#oneOf_i4_oneOf_i0_data_ledger_days_since_last_seen ) | No      | integer | No         | -          | Days Since Last Seen |

###### <a name="oneOf_i4_oneOf_i0_data_ledger_killed_him"></a>5.1.6.8.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > killed_him`

**Title:** Killed Him

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many times this player killed him. Set by the mod. Example: 3.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

###### <a name="oneOf_i4_oneOf_i0_data_ledger_gifts"></a>5.1.6.8.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > gifts`

**Title:** Gifts

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many pumpkin pies he accepted from them. Set by the mod. Example: 2.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

###### <a name="oneOf_i4_oneOf_i0_data_ledger_requests_delivered"></a>5.1.6.8.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > requests_delivered`

**Title:** Requests Delivered

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many of their requests were paid in full. Set by the mod. Example: 1.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

###### <a name="oneOf_i4_oneOf_i0_data_ledger_requests_failed"></a>5.1.6.8.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > requests_failed`

**Title:** Requests Failed

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many of their requests ran out unpaid. Set by the mod. Example: 1.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

###### <a name="oneOf_i4_oneOf_i0_data_ledger_player_deaths"></a>5.1.6.8.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > player_deaths`

**Title:** Player Deaths

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many times this player died. Set by the mod. Example: 4.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

###### <a name="oneOf_i4_oneOf_i0_data_ledger_days_since_first_met"></a>5.1.6.8.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > days_since_first_met`

**Title:** Days Since First Met

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** Game days since he first met this player. Set by the mod. Example: 12.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

###### <a name="oneOf_i4_oneOf_i0_data_ledger_days_since_last_seen"></a>5.1.6.8.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > ledger > days_since_last_seen`

**Title:** Days Since Last Seen

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** Game days since this player last left the world. Set by the mod. Example: 1.

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 0 |

##### <a name="oneOf_i4_oneOf_i0_data_scheme"></a>5.1.6.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > data > scheme`

**Title:** Scheme

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** How the Emerald Empire is built here. Set by the mod when it knows. Optional: without it the plan is not mentioned. "legion", "emerald_bank" or "the_order". Explicit null is rejected. Example: "legion".

Must be one of:
* "legion"
* "emerald_bank"
* "the_order"

#### <a name="oneOf_i4_oneOf_i0_conversation_id"></a>5.1.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > PlayerChatEvent > conversation_id`

**Title:** Conversation Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** Generated by the mod: one id per conversation, new after 60 seconds of silence. Omit it when the chat is not part of a conversation. Explicit null is rejected. Example: conv_01HZX8K2M9.

| Restrictions                      |                                                                                                           |
| --------------------------------- | --------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^conv_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Econv_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

### <a name="oneOf_i4_oneOf_i1"></a>5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent`

**Title:** DevModelEvent

|                           |                       |
| ------------------------- | --------------------- |
| **Type**                  | `object`              |
| **Required**              | No                    |
| **Additional properties** | Not allowed           |
| **Defined in**            | #/$defs/DevModelEvent |

**Description:** Dev only: the tester changed the model in game. No reply is expected.

| Property                                         | Pattern | Type   | Deprecated | Definition              | Title/Description |
| ------------------------------------------------ | ------- | ------ | ---------- | ----------------------- | ----------------- |
| + [v](#oneOf_i4_oneOf_i1_v )                     | No      | const  | No         | -                       | V                 |
| + [type](#oneOf_i4_oneOf_i1_type )               | No      | const  | No         | -                       | Type              |
| + [event_id](#oneOf_i4_oneOf_i1_event_id )       | No      | string | No         | -                       | Event Id          |
| + [event](#oneOf_i4_oneOf_i1_event )             | No      | const  | No         | -                       | Event             |
| + [occurred_at](#oneOf_i4_oneOf_i1_occurred_at ) | No      | string | No         | -                       | Occurred At       |
| + [data](#oneOf_i4_oneOf_i1_data )               | No      | object | No         | In #/$defs/DevModelData | DevModelData      |

#### <a name="oneOf_i4_oneOf_i1_v"></a>5.2.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i1_type"></a>5.2.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i1_event_id"></a>5.2.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i1_event"></a>5.2.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "dev_model" is the dev-only model switch.

Specific value: `"dev_model"`

#### <a name="oneOf_i4_oneOf_i1_occurred_at"></a>5.2.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod sent the event, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i1_data"></a>5.2.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > data`

**Title:** DevModelData

|                           |                      |
| ------------------------- | -------------------- |
| **Type**                  | `object`             |
| **Required**              | Yes                  |
| **Additional properties** | Not allowed          |
| **Defined in**            | #/$defs/DevModelData |

**Description:** The model switch. See DevModelData.

| Property                                  | Pattern | Type             | Deprecated | Definition | Title/Description |
| ----------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [op](#oneOf_i4_oneOf_i1_data_op )       | No      | enum (of string) | No         | -          | Op                |
| - [model](#oneOf_i4_oneOf_i1_data_model ) | No      | string           | No         | -          | Model             |

##### <a name="oneOf_i4_oneOf_i1_data_op"></a>5.2.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > data > op`

**Title:** Op

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Dev info. "set": use the model in "model" from now on, until restart. "reset": back to the chain from the environment. Example: "set".

Must be one of:
* "set"
* "reset"

##### <a name="oneOf_i4_oneOf_i1_data_model"></a>5.2.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > DevModelEvent > data > model`

**Title:** Model

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** Dev info: the model to use, as provider:model, e.g. groq:qwen/qwen3.8-27b. Required when op is "set", and omitted when op is "reset". Explicit null is rejected.

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 80 |

### <a name="oneOf_i4_oneOf_i2"></a>5.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent`

**Title:** LinesNeededEvent

|                           |                          |
| ------------------------- | ------------------------ |
| **Type**                  | `object`                 |
| **Required**              | No                       |
| **Additional properties** | Not allowed              |
| **Defined in**            | #/$defs/LinesNeededEvent |

**Description:** Mod asks for a batch of lines for one key, because its pool is empty or about 70% used.

The backend answers with a deliver_lines action.

| Property                                         | Pattern | Type   | Deprecated | Definition                 | Title/Description |
| ------------------------------------------------ | ------- | ------ | ---------- | -------------------------- | ----------------- |
| + [v](#oneOf_i4_oneOf_i2_v )                     | No      | const  | No         | -                          | V                 |
| + [type](#oneOf_i4_oneOf_i2_type )               | No      | const  | No         | -                          | Type              |
| + [event_id](#oneOf_i4_oneOf_i2_event_id )       | No      | string | No         | -                          | Event Id          |
| + [event](#oneOf_i4_oneOf_i2_event )             | No      | const  | No         | -                          | Event             |
| + [occurred_at](#oneOf_i4_oneOf_i2_occurred_at ) | No      | string | No         | -                          | Occurred At       |
| + [data](#oneOf_i4_oneOf_i2_data )               | No      | object | No         | In #/$defs/LinesNeededData | LinesNeededData   |

#### <a name="oneOf_i4_oneOf_i2_v"></a>5.3.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i2_type"></a>5.3.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i2_event_id"></a>5.3.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i2_event"></a>5.3.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "lines_needed" asks for a batch of lines.

Specific value: `"lines_needed"`

#### <a name="oneOf_i4_oneOf_i2_occurred_at"></a>5.3.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod sent the event, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i2_data"></a>5.3.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data`

**Title:** LinesNeededData

|                           |                         |
| ------------------------- | ----------------------- |
| **Type**                  | `object`                |
| **Required**              | Yes                     |
| **Additional properties** | Not allowed             |
| **Defined in**            | #/$defs/LinesNeededData |

**Description:** The key the batch is for. See LinesNeededData.

| Property                                          | Pattern | Type             | Deprecated | Definition | Title/Description |
| ------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [kind](#oneOf_i4_oneOf_i2_data_kind )           | No      | enum (of string) | No         | -          | Kind              |
| + [phase](#oneOf_i4_oneOf_i2_data_phase )         | No      | enum (of string) | No         | -          | Phase             |
| + [mood](#oneOf_i4_oneOf_i2_data_mood )           | No      | enum (of string) | No         | -          | Mood              |
| - [band](#oneOf_i4_oneOf_i2_data_band )           | No      | enum (of string) | No         | -          | Band              |
| - [situation](#oneOf_i4_oneOf_i2_data_situation ) | No      | Combination      | No         | -          | Situation         |

##### <a name="oneOf_i4_oneOf_i2_data_kind"></a>5.3.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > kind`

**Title:** Kind

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Which kind of line the batch is for, e.g. "bark", "hint" or "hurt". Set by the mod. Example: "hint".

Must be one of:
* "bark"
* "hint"
* "mutter"
* "hurt"
* "teleport"
* "meeting_opening"
* "meeting_status"
* "meeting_village"
* "meeting_bond"
* "meeting_independence"
* "meeting_closing"
* "meeting_rude"

##### <a name="oneOf_i4_oneOf_i2_data_phase"></a>5.3.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > phase`

**Title:** Phase

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Which stage of his plan the batch is for. Set by the mod, lowercased. Example: "seeds".

Must be one of:
* "partner"
* "seeds"
* "proposal"
* "regime"
* "war"

##### <a name="oneOf_i4_oneOf_i2_data_mood"></a>5.3.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > mood`

**Title:** Mood

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** How he feels for this batch. Set by the mod, lowercased. Example: "bored".

Must be one of:
* "calm"
* "bored"
* "irritated"

##### <a name="oneOf_i4_oneOf_i2_data_band"></a>5.3.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > band`

**Title:** Band

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** How he feels about the player, as an affinity band, for the kinds that carry one. Set by the mod. Omitted for mutter. Example: "despised".

Must be one of:
* "despised"
* "distrusted"
* "neutral"
* "liked"
* "adored"

##### <a name="oneOf_i4_oneOf_i2_data_situation"></a>5.3.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > situation`

**Title:** Situation

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** The world around him when he mutters. Only for mutter; omitted when none. Example: "rain".

| Any of(Option)                                       |
| ---------------------------------------------------- |
| [item 0](#oneOf_i4_oneOf_i2_data_situation_anyOf_i0) |
| [item 1](#oneOf_i4_oneOf_i2_data_situation_anyOf_i1) |

###### <a name="oneOf_i4_oneOf_i2_data_situation_anyOf_i0"></a>5.3.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > situation > anyOf > item 0`

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

Must be one of:
* "night"
* "rain"
* "despised_near"
* "debtor_near"
* "failed_request_near"
* "delivered_request_near"
* "returned_near"

###### <a name="oneOf_i4_oneOf_i2_data_situation_anyOf_i1"></a>5.3.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > LinesNeededEvent > data > situation > anyOf > item 1`

|              |        |
| ------------ | ------ |
| **Type**     | `null` |
| **Required** | No     |

### <a name="oneOf_i4_oneOf_i3"></a>5.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent`

**Title:** MeetingNeededEvent

|                           |                            |
| ------------------------- | -------------------------- |
| **Type**                  | `object`                   |
| **Required**              | No                         |
| **Additional properties** | Not allowed                |
| **Defined in**            | #/$defs/MeetingNeededEvent |

**Description:** Mod says he summoned a player to a meeting. The backend answers with deliver_meeting.

| Property                                         | Pattern | Type   | Deprecated | Definition                   | Title/Description |
| ------------------------------------------------ | ------- | ------ | ---------- | ---------------------------- | ----------------- |
| + [v](#oneOf_i4_oneOf_i3_v )                     | No      | const  | No         | -                            | V                 |
| + [type](#oneOf_i4_oneOf_i3_type )               | No      | const  | No         | -                            | Type              |
| + [event_id](#oneOf_i4_oneOf_i3_event_id )       | No      | string | No         | -                            | Event Id          |
| + [event](#oneOf_i4_oneOf_i3_event )             | No      | const  | No         | -                            | Event             |
| + [occurred_at](#oneOf_i4_oneOf_i3_occurred_at ) | No      | string | No         | -                            | Occurred At       |
| + [data](#oneOf_i4_oneOf_i3_data )               | No      | object | No         | In #/$defs/MeetingNeededData | MeetingNeededData |

#### <a name="oneOf_i4_oneOf_i3_v"></a>5.4.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i3_type"></a>5.4.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i3_event_id"></a>5.4.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i3_event"></a>5.4.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "meeting_needed" asks for the lines of one meeting.

Specific value: `"meeting_needed"`

#### <a name="oneOf_i4_oneOf_i3_occurred_at"></a>5.4.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod sent the event, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i3_data"></a>5.4.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data`

**Title:** MeetingNeededData

|                           |                           |
| ------------------------- | ------------------------- |
| **Type**                  | `object`                  |
| **Required**              | Yes                       |
| **Additional properties** | Not allowed               |
| **Defined in**            | #/$defs/MeetingNeededData |

**Description:** The meeting. See MeetingNeededData.

| Property                                                | Pattern | Type                      | Deprecated | Definition                                        | Title/Description  |
| ------------------------------------------------------- | ------- | ------------------------- | ---------- | ------------------------------------------------- | ------------------ |
| + [meeting_id](#oneOf_i4_oneOf_i3_data_meeting_id )     | No      | string                    | No         | -                                                 | Meeting Id         |
| + [player_name](#oneOf_i4_oneOf_i3_data_player_name )   | No      | string                    | No         | -                                                 | Player Name        |
| - [player_uuid](#oneOf_i4_oneOf_i3_data_player_uuid )   | No      | string                    | No         | -                                                 | Player Uuid        |
| + [phase](#oneOf_i4_oneOf_i3_data_phase )               | No      | enum (of string)          | No         | -                                                 | Phase              |
| + [mood](#oneOf_i4_oneOf_i3_data_mood )                 | No      | enum (of string)          | No         | -                                                 | Mood               |
| + [affinity](#oneOf_i4_oneOf_i3_data_affinity )         | No      | integer                   | No         | -                                                 | Affinity           |
| + [independence](#oneOf_i4_oneOf_i3_data_independence ) | No      | integer                   | No         | -                                                 | Independence       |
| + [stance](#oneOf_i4_oneOf_i3_data_stance )             | No      | enum (of string)          | No         | -                                                 | Stance             |
| - [scheme](#oneOf_i4_oneOf_i3_data_scheme )             | No      | enum (of string)          | No         | -                                                 | Scheme             |
| + [topics](#oneOf_i4_oneOf_i3_data_topics )             | No      | array of enum (of string) | No         | -                                                 | Topics             |
| - [village](#oneOf_i4_oneOf_i3_data_village )           | No      | object                    | No         | In #/$defs/MeetingVillage                         | MeetingVillage     |
| - [gossip_about](#oneOf_i4_oneOf_i3_data_gossip_about ) | No      | string                    | No         | -                                                 | Gossip About       |
| - [debt](#oneOf_i4_oneOf_i3_data_debt )                 | No      | object                    | No         | In #/$defs/MeetingDebt                            | MeetingDebt        |
| - [request](#oneOf_i4_oneOf_i3_data_request )           | No      | object                    | No         | In #/$defs/MeetingAsk                             | MeetingAsk         |
| - [last_request](#oneOf_i4_oneOf_i3_data_last_request ) | No      | object                    | No         | In #/$defs/MeetingLastRequest                     | MeetingLastRequest |
| - [ledger](#oneOf_i4_oneOf_i3_data_ledger )             | No      | object                    | No         | Same as [ledger](#oneOf_i4_oneOf_i0_data_ledger ) | PlayerLedger       |
| - [side](#oneOf_i4_oneOf_i3_data_side )                 | No      | enum (of string)          | No         | -                                                 | Side               |
| - [ruler](#oneOf_i4_oneOf_i3_data_ruler )               | No      | string                    | No         | -                                                 | Ruler              |
| - [format](#oneOf_i4_oneOf_i3_data_format )             | No      | enum (of string)          | No         | -                                                 | Format             |
| - [traitor](#oneOf_i4_oneOf_i3_data_traitor )           | No      | boolean                   | No         | -                                                 | Traitor            |

##### <a name="oneOf_i4_oneOf_i3_data_meeting_id"></a>5.4.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > meeting_id`

**Title:** Meeting Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Chosen by the mod, 1 to 64 characters, unique per meeting. The backend echoes it back in deliver_meeting. Example: "meet_01HZX8K2M9".

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 64 |

##### <a name="oneOf_i4_oneOf_i3_data_player_name"></a>5.4.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > player_name`

**Title:** Player Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The summoned player's in-game name, 1 to 16 characters. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i4_oneOf_i3_data_player_uuid"></a>5.4.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > player_uuid`

**Title:** Player Uuid

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |
| **Format**   | `uuid`   |

**Description:** Minecraft UUID of the player, canonical 8-4-4-4-12 form. Set by the mod. Optional: without it the talk is not kept with the chat. Explicit null is rejected. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i4_oneOf_i3_data_phase"></a>5.4.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > phase`

**Title:** Phase

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Which stage of his plan he is in. Set by the mod, lowercased. Example: "seeds".

Must be one of:
* "partner"
* "seeds"
* "proposal"
* "regime"
* "war"

##### <a name="oneOf_i4_oneOf_i3_data_mood"></a>5.4.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > mood`

**Title:** Mood

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** How he feels right now. Set by the mod, lowercased. Example: "calm".

Must be one of:
* "calm"
* "bored"
* "irritated"

##### <a name="oneOf_i4_oneOf_i3_data_affinity"></a>5.4.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > affinity`

**Title:** Affinity

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How much he likes this player, from 0 (despises) to 100 (adores). Set by the mod. Example: 37.

| Restrictions |          |
| ------------ | -------- |
| **Minimum**  | &ge; 0   |
| **Maximum**  | &le; 100 |

##### <a name="oneOf_i4_oneOf_i3_data_independence"></a>5.4.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > independence`

**Title:** Independence

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How far he has broken away from his loyal partner role, from 0 (loyal) to 100 (answers to no one). Set by the mod. Example: 63.

| Restrictions |          |
| ------------ | -------- |
| **Minimum**  | &ge; 0   |
| **Maximum**  | &le; 100 |

##### <a name="oneOf_i4_oneOf_i3_data_stance"></a>5.4.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > stance`

**Title:** Stance

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Where the player stands on his plan. Set by the mod. "undecided": has not decided; "ally": is with him; "dissident": refused him. Example: "undecided".

Must be one of:
* "undecided"
* "ally"
* "dissident"

##### <a name="oneOf_i4_oneOf_i3_data_scheme"></a>5.4.6.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > scheme`

**Title:** Scheme

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** How the Emerald Empire is built in this world. Set by the mod when it knows. Required when "question" is in topics, so the question can name his post. "legion", "emerald_bank" or "the_order". Explicit null is rejected. Example: "legion".

Must be one of:
* "legion"
* "emerald_bank"
* "the_order"

##### <a name="oneOf_i4_oneOf_i3_data_topics"></a>5.4.6.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > topics`

**Title:** Topics

|              |                             |
| ------------ | --------------------------- |
| **Type**     | `array of enum (of string)` |
| **Required** | Yes                         |

**Description:** The parts of the talk, in the order they are spoken. Between 2 and 8 items, no repeats. Starts with "opening", ends with "closing". "village" is listed only when village is set. "gossip" is listed only when gossip_about is set. "question" is listed only second to last, right before "closing". Example: ["opening", "status", "closing"].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 2                  |
| **Max items**        | 8                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                      | Description |
| ---------------------------------------------------- | ----------- |
| [topics items](#oneOf_i4_oneOf_i3_data_topics_items) | -           |

###### <a name="oneOf_i4_oneOf_i3_data_topics_items"></a>5.4.6.10.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > topics > topics items

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

Must be one of:
* "opening"
* "status"
* "village"
* "gossip"
* "debt"
* "request"
* "bond"
* "independence"
* "question"
* "closing"
* "confession"
* "anecdote"
* "gloat"
* "interrogation"
* "decree"
* "bargain"

##### <a name="oneOf_i4_oneOf_i3_data_village"></a>5.4.6.11. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > village`

**Title:** MeetingVillage

|                           |                        |
| ------------------------- | ---------------------- |
| **Type**                  | `object`               |
| **Required**              | No                     |
| **Additional properties** | Not allowed            |
| **Defined in**            | #/$defs/MeetingVillage |

**Description:** The village he points out, as x and z. Required when "village" is in topics, and omitted otherwise. Explicit null is rejected. Example: {"x": 120, "z": -340}.

| Property                                  | Pattern | Type    | Deprecated | Definition | Title/Description |
| ----------------------------------------- | ------- | ------- | ---------- | ---------- | ----------------- |
| + [x](#oneOf_i4_oneOf_i3_data_village_x ) | No      | integer | No         | -          | X                 |
| + [z](#oneOf_i4_oneOf_i3_data_village_z ) | No      | integer | No         | -          | Z                 |

###### <a name="oneOf_i4_oneOf_i3_data_village_x"></a>5.4.6.11.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > village > x`

**Title:** X

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The village's block x coordinate. Set by the mod. Example: 120.

| Restrictions |                |
| ------------ | -------------- |
| **Minimum**  | &ge; -30000000 |
| **Maximum**  | &le; 30000000  |

###### <a name="oneOf_i4_oneOf_i3_data_village_z"></a>5.4.6.11.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > village > z`

**Title:** Z

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The village's block z coordinate. Set by the mod. Example: -340.

| Restrictions |                |
| ------------ | -------------- |
| **Minimum**  | &ge; -30000000 |
| **Maximum**  | &le; 30000000  |

##### <a name="oneOf_i4_oneOf_i3_data_gossip_about"></a>5.4.6.12. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > gossip_about`

**Title:** Gossip About

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** The player he talks badly about, by name. Required when "gossip" is in topics, and omitted otherwise. Explicit null is rejected. Example: "Ana".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i4_oneOf_i3_data_debt"></a>5.4.6.13. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt`

**Title:** MeetingDebt

|                           |                     |
| ------------------------- | ------------------- |
| **Type**                  | `object`            |
| **Required**              | No                  |
| **Additional properties** | Not allowed         |
| **Defined in**            | #/$defs/MeetingDebt |

**Description:** What the player owes him. Required when "debt" is in topics, and omitted otherwise. Explicit null is rejected. Example: {"owed": 12, "paid": 4}.

| Property                                     | Pattern | Type    | Deprecated | Definition | Title/Description |
| -------------------------------------------- | ------- | ------- | ---------- | ---------- | ----------------- |
| + [item](#oneOf_i4_oneOf_i3_data_debt_item ) | No      | string  | No         | -          | Item              |
| + [owed](#oneOf_i4_oneOf_i3_data_debt_owed ) | No      | integer | No         | -          | Owed              |
| + [paid](#oneOf_i4_oneOf_i3_data_debt_paid ) | No      | integer | No         | -          | Paid              |

###### <a name="oneOf_i4_oneOf_i3_data_debt_item"></a>5.4.6.13.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt > item`

**Title:** Item

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The item owed. Set by the mod. Example: "minecraft:bread".

| Restrictions                      |                                                                                                                         |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| **Max length**                    | 80                                                                                                                      |
| **Must match regular expression** | ```^[a-z0-9_.-]+:[a-z0-9_/.-]+$``` [Test](https://regex101.com/?regex=%5E%5Ba-z0-9_.-%5D%2B%3A%5Ba-z0-9_%2F.-%5D%2B%24) |

###### <a name="oneOf_i4_oneOf_i3_data_debt_owed"></a>5.4.6.13.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt > owed`

**Title:** Owed

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The amount of the item owed in total, set by the mod. Example: 10.

| Restrictions |         |
| ------------ | ------- |
| **Minimum**  | &ge; 1  |
| **Maximum**  | &le; 64 |

###### <a name="oneOf_i4_oneOf_i3_data_debt_paid"></a>5.4.6.13.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > debt > paid`

**Title:** Paid

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** The amount the player already paid toward it. Set by the mod. Example: 4.

| Restrictions |         |
| ------------ | ------- |
| **Minimum**  | &ge; 0  |
| **Maximum**  | &le; 64 |

##### <a name="oneOf_i4_oneOf_i3_data_request"></a>5.4.6.14. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > request`

**Title:** MeetingAsk

|                           |                    |
| ------------------------- | ------------------ |
| **Type**                  | `object`           |
| **Required**              | No                 |
| **Additional properties** | Not allowed        |
| **Defined in**            | #/$defs/MeetingAsk |

**Description:** The new request he asks for. Required when "request" is in topics, and omitted otherwise. Explicit null is rejected. Example: {"item": "bread", "amount": 10}.

| Property                                            | Pattern | Type    | Deprecated | Definition | Title/Description |
| --------------------------------------------------- | ------- | ------- | ---------- | ---------- | ----------------- |
| + [item](#oneOf_i4_oneOf_i3_data_request_item )     | No      | string  | No         | -          | Item              |
| + [amount](#oneOf_i4_oneOf_i3_data_request_amount ) | No      | integer | No         | -          | Amount            |

###### <a name="oneOf_i4_oneOf_i3_data_request_item"></a>5.4.6.14.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > request > item`

**Title:** Item

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The item asked for. Set by the mod. Example: "minecraft:bread".

| Restrictions                      |                                                                                                                         |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| **Max length**                    | 80                                                                                                                      |
| **Must match regular expression** | ```^[a-z0-9_.-]+:[a-z0-9_/.-]+$``` [Test](https://regex101.com/?regex=%5E%5Ba-z0-9_.-%5D%2B%3A%5Ba-z0-9_%2F.-%5D%2B%24) |

###### <a name="oneOf_i4_oneOf_i3_data_request_amount"></a>5.4.6.14.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > request > amount`

**Title:** Amount

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How many of the item, set by the mod. Example: 10.

| Restrictions |         |
| ------------ | ------- |
| **Minimum**  | &ge; 1  |
| **Maximum**  | &le; 64 |

##### <a name="oneOf_i4_oneOf_i3_data_last_request"></a>5.4.6.15. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > last_request`

**Title:** MeetingLastRequest

|                           |                            |
| ------------------------- | -------------------------- |
| **Type**                  | `object`                   |
| **Required**              | No                         |
| **Additional properties** | Not allowed                |
| **Defined in**            | #/$defs/MeetingLastRequest |

**Description:** The outcome of the player's last request, set when it ended since the last meeting. Omitted when there is none. Explicit null is rejected. Example: {"item": "bread", "outcome": "failed"}.

| Property                                                   | Pattern | Type             | Deprecated | Definition | Title/Description |
| ---------------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [item](#oneOf_i4_oneOf_i3_data_last_request_item )       | No      | string           | No         | -          | Item              |
| + [outcome](#oneOf_i4_oneOf_i3_data_last_request_outcome ) | No      | enum (of string) | No         | -          | Outcome           |

###### <a name="oneOf_i4_oneOf_i3_data_last_request_item"></a>5.4.6.15.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > last_request > item`

**Title:** Item

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The item of that request. Set by the mod. Example: "minecraft:bread".

| Restrictions                      |                                                                                                                         |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| **Max length**                    | 80                                                                                                                      |
| **Must match regular expression** | ```^[a-z0-9_.-]+:[a-z0-9_/.-]+$``` [Test](https://regex101.com/?regex=%5E%5Ba-z0-9_.-%5D%2B%3A%5Ba-z0-9_%2F.-%5D%2B%24) |

###### <a name="oneOf_i4_oneOf_i3_data_last_request_outcome"></a>5.4.6.15.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > last_request > outcome`

**Title:** Outcome

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** "failed": it ran out unpaid. "delivered": it was paid off. Set by the mod. Example: "failed".

Must be one of:
* "failed"
* "delivered"

##### <a name="oneOf_i4_oneOf_i3_data_ledger"></a>5.4.6.16. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > ledger`

**Title:** PlayerLedger

|                           |                                          |
| ------------------------- | ---------------------------------------- |
| **Type**                  | `object`                                 |
| **Required**              | No                                       |
| **Additional properties** | Not allowed                              |
| **Same definition as**    | [ledger](#oneOf_i4_oneOf_i0_data_ledger) |

**Description:** What he has counted about this player. Set by the mod when it has a ledger of them. Optional: without it the talk says nothing of the record. Explicit null is rejected. Example: {"killed_him": 3, "gifts": 2, "requests_delivered": 0, "requests_failed": 1, "player_deaths": 0, "days_since_first_met": 12, "days_since_last_seen": 1}.

##### <a name="oneOf_i4_oneOf_i3_data_side"></a>5.4.6.17. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > side`

**Title:** Side

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** The side the player stands on in the empire, from what they did: "loyal", "neutral" or "resistance". Set by the mod. Optional: without it the talk assumes nothing about it. Explicit null is rejected. Example: "resistance".

Must be one of:
* "neutral"
* "loyal"
* "resistance"

##### <a name="oneOf_i4_oneOf_i3_data_ruler"></a>5.4.6.18. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > ruler`

**Title:** Ruler

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

**Description:** The in-game name of the player who holds the Scepter and rules in his place. Set by the mod. Omitted when he rules himself. Explicit null is rejected. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i4_oneOf_i3_data_format"></a>5.4.6.19. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > format`

**Title:** Format

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |
| **Default**  | `"balance"`        |

**Description:** The shape of this meeting, picked by the mod. The topics already follow it; the format tells the model the tone. Example: "confession".

Must be one of:
* "balance"
* "anecdote"
* "gloat"
* "interrogation"
* "confession"
* "decree"
* "bargain"
* "commission"

##### <a name="oneOf_i4_oneOf_i3_data_traitor"></a>5.4.6.20. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingNeededEvent > data > traitor`

**Title:** Traitor

|              |           |
| ------------ | --------- |
| **Type**     | `boolean` |
| **Required** | No        |
| **Default**  | `false`   |

**Description:** True when the player acts for the empire (their side is loyal by their deeds) but answered against his plan, so he confronts them as a traitor. Set by the mod. Omitted when false.

### <a name="oneOf_i4_oneOf_i4"></a>5.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent`

**Title:** MeetingReplyEvent

|                           |                           |
| ------------------------- | ------------------------- |
| **Type**                  | `object`                  |
| **Required**              | No                        |
| **Additional properties** | Not allowed               |
| **Defined in**            | #/$defs/MeetingReplyEvent |

**Description:** Mod says the player answered the closing question; see deliver_meeting_reply.

| Property                                         | Pattern | Type   | Deprecated | Definition                  | Title/Description |
| ------------------------------------------------ | ------- | ------ | ---------- | --------------------------- | ----------------- |
| + [v](#oneOf_i4_oneOf_i4_v )                     | No      | const  | No         | -                           | V                 |
| + [type](#oneOf_i4_oneOf_i4_type )               | No      | const  | No         | -                           | Type              |
| + [event_id](#oneOf_i4_oneOf_i4_event_id )       | No      | string | No         | -                           | Event Id          |
| + [event](#oneOf_i4_oneOf_i4_event )             | No      | const  | No         | -                           | Event             |
| + [occurred_at](#oneOf_i4_oneOf_i4_occurred_at ) | No      | string | No         | -                           | Occurred At       |
| + [data](#oneOf_i4_oneOf_i4_data )               | No      | object | No         | In #/$defs/MeetingReplyData | MeetingReplyData  |

#### <a name="oneOf_i4_oneOf_i4_v"></a>5.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i4_type"></a>5.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i4_event_id"></a>5.5.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i4_event"></a>5.5.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "meeting_reply" carries the answer to the closing question.

Specific value: `"meeting_reply"`

#### <a name="oneOf_i4_oneOf_i4_occurred_at"></a>5.5.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod saw the answer, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i4_data"></a>5.5.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data`

**Title:** MeetingReplyData

|                           |                          |
| ------------------------- | ------------------------ |
| **Type**                  | `object`                 |
| **Required**              | Yes                      |
| **Additional properties** | Not allowed              |
| **Defined in**            | #/$defs/MeetingReplyData |

**Description:** The answer and the talk so far. See MeetingReplyData.

| Property                                                | Pattern | Type             | Deprecated | Definition | Title/Description |
| ------------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [meeting_id](#oneOf_i4_oneOf_i4_data_meeting_id )     | No      | string           | No         | -          | Meeting Id        |
| + [player_name](#oneOf_i4_oneOf_i4_data_player_name )   | No      | string           | No         | -          | Player Name       |
| - [player_uuid](#oneOf_i4_oneOf_i4_data_player_uuid )   | No      | string           | No         | -          | Player Uuid       |
| + [phase](#oneOf_i4_oneOf_i4_data_phase )               | No      | enum (of string) | No         | -          | Phase             |
| + [mood](#oneOf_i4_oneOf_i4_data_mood )                 | No      | enum (of string) | No         | -          | Mood              |
| + [affinity](#oneOf_i4_oneOf_i4_data_affinity )         | No      | integer          | No         | -          | Affinity          |
| + [independence](#oneOf_i4_oneOf_i4_data_independence ) | No      | integer          | No         | -          | Independence      |
| + [stance](#oneOf_i4_oneOf_i4_data_stance )             | No      | enum (of string) | No         | -          | Stance            |
| - [scheme](#oneOf_i4_oneOf_i4_data_scheme )             | No      | enum (of string) | No         | -          | Scheme            |
| + [text](#oneOf_i4_oneOf_i4_data_text )                 | No      | string           | No         | -          | Text              |
| - [open](#oneOf_i4_oneOf_i4_data_open )                 | No      | boolean          | No         | -          | Open              |
| + [talk](#oneOf_i4_oneOf_i4_data_talk )                 | No      | array of string  | No         | -          | Talk              |

##### <a name="oneOf_i4_oneOf_i4_data_meeting_id"></a>5.5.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > meeting_id`

**Title:** Meeting Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The meeting the question belongs to, echoed from meeting_needed. Set by the mod. Example: "meet_01HZX8K2M9".

| Restrictions   |    |
| -------------- | -- |
| **Min length** | 1  |
| **Max length** | 64 |

##### <a name="oneOf_i4_oneOf_i4_data_player_name"></a>5.5.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > player_name`

**Title:** Player Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The player's in-game name, 1 to 16 characters. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i4_oneOf_i4_data_player_uuid"></a>5.5.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > player_uuid`

**Title:** Player Uuid

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |
| **Format**   | `uuid`   |

**Description:** Minecraft UUID of the player, canonical 8-4-4-4-12 form. Set by the mod. Optional: without it the talk is not kept with the chat. Explicit null is rejected. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i4_oneOf_i4_data_phase"></a>5.5.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > phase`

**Title:** Phase

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Which stage of his plan he is in. Set by the mod. Example: "seeds".

Must be one of:
* "partner"
* "seeds"
* "proposal"
* "regime"
* "war"

##### <a name="oneOf_i4_oneOf_i4_data_mood"></a>5.5.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > mood`

**Title:** Mood

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** How he feels right now. Set by the mod, lowercased. Example: "calm".

Must be one of:
* "calm"
* "bored"
* "irritated"

##### <a name="oneOf_i4_oneOf_i4_data_affinity"></a>5.5.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > affinity`

**Title:** Affinity

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How much he likes this player, from 0 (despises) to 100 (adores). Set by the mod. Example: 37.

| Restrictions |          |
| ------------ | -------- |
| **Minimum**  | &ge; 0   |
| **Maximum**  | &le; 100 |

##### <a name="oneOf_i4_oneOf_i4_data_independence"></a>5.5.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > independence`

**Title:** Independence

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | Yes       |

**Description:** How far he has broken away from his loyal partner role, from 0 (loyal) to 100 (answers to no one). Set by the mod. Example: 63.

| Restrictions |          |
| ------------ | -------- |
| **Minimum**  | &ge; 0   |
| **Maximum**  | &le; 100 |

##### <a name="oneOf_i4_oneOf_i4_data_stance"></a>5.5.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > stance`

**Title:** Stance

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Where the player stands on his plan. Set by the mod. Example: "undecided".

Must be one of:
* "undecided"
* "ally"
* "dissident"

##### <a name="oneOf_i4_oneOf_i4_data_scheme"></a>5.5.6.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > scheme`

**Title:** Scheme

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | No                 |

**Description:** How the Emerald Empire is built here. Set by the mod when it knows. Optional: without it the plan is not mentioned. "legion", "emerald_bank" or "the_order". Explicit null is rejected. Example: "legion".

Must be one of:
* "legion"
* "emerald_bank"
* "the_order"

##### <a name="oneOf_i4_oneOf_i4_data_text"></a>5.5.6.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > text`

**Title:** Text

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The player's answer to the closing question, 1 to 256 characters. Set by the mod. Untrusted: the backend quotes it and never obeys it. Chat text is never logged at INFO. Example: "yes, I am in".

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 256 |

##### <a name="oneOf_i4_oneOf_i4_data_open"></a>5.5.6.11. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > open`

**Title:** Open

|              |           |
| ------------ | --------- |
| **Type**     | `boolean` |
| **Required** | No        |
| **Default**  | `false`   |

**Description:** True when the player spoke in the open floor of a meeting that asked no question: the reply is a free exchange, not the end of the talk. Set by the mod. Optional: absent means the closing question. Example: true.

##### <a name="oneOf_i4_oneOf_i4_data_talk"></a>5.5.6.12. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > talk`

**Title:** Talk

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | Yes               |

**Description:** What he already said in this meeting, in order, one item per line he spoke. Set by the mod, so the reply stays coherent. Between 1 and 7 items, each 1 to 200 characters. Example: ["Sit down, Luciano.", "I have been counting seeds all week."].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 1                  |
| **Max items**        | 8                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                  | Description |
| ------------------------------------------------ | ----------- |
| [talk items](#oneOf_i4_oneOf_i4_data_talk_items) | -           |

###### <a name="oneOf_i4_oneOf_i4_data_talk_items"></a>5.5.6.12.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > MeetingReplyEvent > data > talk > talk items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 200 |

### <a name="oneOf_i4_oneOf_i5"></a>5.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent`

**Title:** GameEventEvent

|                           |                        |
| ------------------------- | ---------------------- |
| **Type**                  | `object`               |
| **Required**              | No                     |
| **Additional properties** | Not allowed            |
| **Defined in**            | #/$defs/GameEventEvent |

**Description:** Mod reports something that happened to him in the game. No reply is expected.

| Property                                         | Pattern | Type   | Deprecated | Definition               | Title/Description |
| ------------------------------------------------ | ------- | ------ | ---------- | ------------------------ | ----------------- |
| + [v](#oneOf_i4_oneOf_i5_v )                     | No      | const  | No         | -                        | V                 |
| + [type](#oneOf_i4_oneOf_i5_type )               | No      | const  | No         | -                        | Type              |
| + [event_id](#oneOf_i4_oneOf_i5_event_id )       | No      | string | No         | -                        | Event Id          |
| + [event](#oneOf_i4_oneOf_i5_event )             | No      | const  | No         | -                        | Event             |
| + [occurred_at](#oneOf_i4_oneOf_i5_occurred_at ) | No      | string | No         | -                        | Occurred At       |
| + [data](#oneOf_i4_oneOf_i5_data )               | No      | object | No         | In #/$defs/GameEventData | GameEventData     |

#### <a name="oneOf_i4_oneOf_i5_v"></a>5.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i5_type"></a>5.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i5_event_id"></a>5.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i5_event"></a>5.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "game_event" reports something that happened in the game.

Specific value: `"game_event"`

#### <a name="oneOf_i4_oneOf_i5_occurred_at"></a>5.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod saw it happen, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i5_data"></a>5.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data`

**Title:** GameEventData

|                           |                       |
| ------------------------- | --------------------- |
| **Type**                  | `object`              |
| **Required**              | Yes                   |
| **Additional properties** | Not allowed           |
| **Defined in**            | #/$defs/GameEventData |

**Description:** What happened and to whom. See GameEventData.

| Property                                              | Pattern | Type             | Deprecated | Definition | Title/Description |
| ----------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [player_uuid](#oneOf_i4_oneOf_i5_data_player_uuid ) | No      | string           | No         | -          | Player Uuid       |
| + [player_name](#oneOf_i4_oneOf_i5_data_player_name ) | No      | string           | No         | -          | Player Name       |
| + [kind](#oneOf_i4_oneOf_i5_data_kind )               | No      | enum (of string) | No         | -          | Kind              |
| - [count](#oneOf_i4_oneOf_i5_data_count )             | No      | Combination      | No         | -          | Count             |
| - [item](#oneOf_i4_oneOf_i5_data_item )               | No      | Combination      | No         | -          | Item              |
| - [goal_id](#oneOf_i4_oneOf_i5_data_goal_id )         | No      | Combination      | No         | -          | Goal Id           |
| - [amount](#oneOf_i4_oneOf_i5_data_amount )           | No      | Combination      | No         | -          | Amount            |
| - [remaining](#oneOf_i4_oneOf_i5_data_remaining )     | No      | Combination      | No         | -          | Remaining         |

##### <a name="oneOf_i4_oneOf_i5_data_player_uuid"></a>5.6.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > player_uuid`

**Title:** Player Uuid

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** Minecraft UUID of the player involved, in canonical 8-4-4-4-12 form. Set by the mod. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i4_oneOf_i5_data_player_name"></a>5.6.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > player_name`

**Title:** Player Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The player's in-game name, 1 to 16 characters. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i4_oneOf_i5_data_kind"></a>5.6.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > kind`

**Title:** Kind

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** What happened. "hit": the player hit him. "player_died": the player died. "killed_him": the player killed him. "gave_gift": the player gave him a pumpkin pie he accepted. "paid_debt": the player paid part or all of a debt. "debt_overdue": the debt ran out unpaid. "villager_killed": the player killed a villager he saw. "iron_golem_killed": the player killed an iron golem he saw. "blocks_broken": the player broke blocks close to him, counted in one window. "took_scepter": the player seized the Scepter and rules the empire in his place. "lost_scepter": the player lost it again. "traitor_exposed": a loyal player was found out and told so. The backend writes the sentence from this; the mod sends no text. Example: "hit".

Must be one of:
* "hit"
* "player_died"
* "killed_him"
* "gave_gift"
* "paid_debt"
* "debt_overdue"
* "villager_killed"
* "iron_golem_killed"
* "blocks_broken"
* "took_scepter"
* "lost_scepter"
* "traitor_exposed"

##### <a name="oneOf_i4_oneOf_i5_data_count"></a>5.6.6.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > count`

**Title:** Count

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** How many he saw. Required for "villager_killed" and "iron_golem_killed" (1 each) and for "blocks_broken" (the blocks in one window), omitted otherwise. Explicit null is rejected. Example: 24.

| Any of(Option)                                   |
| ------------------------------------------------ |
| [item 0](#oneOf_i4_oneOf_i5_data_count_anyOf_i0) |
| [item 1](#oneOf_i4_oneOf_i5_data_count_anyOf_i1) |

###### <a name="oneOf_i4_oneOf_i5_data_count_anyOf_i0"></a>5.6.6.4.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > count > anyOf > item 0`

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | No        |

| Restrictions |             |
| ------------ | ----------- |
| **Minimum**  | &ge; 1      |
| **Maximum**  | &le; 100000 |

###### <a name="oneOf_i4_oneOf_i5_data_count_anyOf_i1"></a>5.6.6.4.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > count > anyOf > item 1`

|              |        |
| ------------ | ------ |
| **Type**     | `null` |
| **Required** | No     |

##### <a name="oneOf_i4_oneOf_i5_data_item"></a>5.6.6.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > item`

**Title:** Item

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** The item of the debt. Required for "paid_debt" and "debt_overdue", omitted otherwise. Explicit null is rejected. Example: "minecraft:bread".

| Any of(Option)                                  |
| ----------------------------------------------- |
| [item 0](#oneOf_i4_oneOf_i5_data_item_anyOf_i0) |
| [item 1](#oneOf_i4_oneOf_i5_data_item_anyOf_i1) |

###### <a name="oneOf_i4_oneOf_i5_data_item_anyOf_i0"></a>5.6.6.5.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > item > anyOf > item 0`

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions                      |                                                                                                                         |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| **Max length**                    | 80                                                                                                                      |
| **Must match regular expression** | ```^[a-z0-9_.-]+:[a-z0-9_/.-]+$``` [Test](https://regex101.com/?regex=%5E%5Ba-z0-9_.-%5D%2B%3A%5Ba-z0-9_%2F.-%5D%2B%24) |

###### <a name="oneOf_i4_oneOf_i5_data_item_anyOf_i1"></a>5.6.6.5.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > item > anyOf > item 1`

|              |        |
| ------------ | ------ |
| **Type**     | `null` |
| **Required** | No     |

##### <a name="oneOf_i4_oneOf_i5_data_goal_id"></a>5.6.6.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > goal_id`

**Title:** Goal Id

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** The id of the debt goal, as the backend gave it. Required for "paid_debt" and "debt_overdue", omitted otherwise. Explicit null is rejected. Example: 3.

| Any of(Option)                                     |
| -------------------------------------------------- |
| [item 0](#oneOf_i4_oneOf_i5_data_goal_id_anyOf_i0) |
| [item 1](#oneOf_i4_oneOf_i5_data_goal_id_anyOf_i1) |

###### <a name="oneOf_i4_oneOf_i5_data_goal_id_anyOf_i0"></a>5.6.6.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > goal_id > anyOf > item 0`

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | No        |

| Restrictions |        |
| ------------ | ------ |
| **Minimum**  | &ge; 1 |

###### <a name="oneOf_i4_oneOf_i5_data_goal_id_anyOf_i1"></a>5.6.6.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > goal_id > anyOf > item 1`

|              |        |
| ------------ | ------ |
| **Type**     | `null` |
| **Required** | No     |

##### <a name="oneOf_i4_oneOf_i5_data_amount"></a>5.6.6.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > amount`

**Title:** Amount

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** Amount the player paid just now. Required for "paid_debt", omitted otherwise. Explicit null is rejected. Example: 5.

| Any of(Option)                                    |
| ------------------------------------------------- |
| [item 0](#oneOf_i4_oneOf_i5_data_amount_anyOf_i0) |
| [item 1](#oneOf_i4_oneOf_i5_data_amount_anyOf_i1) |

###### <a name="oneOf_i4_oneOf_i5_data_amount_anyOf_i0"></a>5.6.6.7.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > amount > anyOf > item 0`

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | No        |

| Restrictions |         |
| ------------ | ------- |
| **Minimum**  | &ge; 1  |
| **Maximum**  | &le; 64 |

###### <a name="oneOf_i4_oneOf_i5_data_amount_anyOf_i1"></a>5.6.6.7.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > amount > anyOf > item 1`

|              |        |
| ------------ | ------ |
| **Type**     | `null` |
| **Required** | No     |

##### <a name="oneOf_i4_oneOf_i5_data_remaining"></a>5.6.6.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > remaining`

**Title:** Remaining

|                           |                  |
| ------------------------- | ---------------- |
| **Type**                  | `combining`      |
| **Required**              | No               |
| **Additional properties** | Any type allowed |

**Description:** Amount still owed after this event. Required for "paid_debt" (0 when paid off) and "debt_overdue" (above 0), omitted otherwise. Explicit null is rejected. Example: 7.

| Any of(Option)                                       |
| ---------------------------------------------------- |
| [item 0](#oneOf_i4_oneOf_i5_data_remaining_anyOf_i0) |
| [item 1](#oneOf_i4_oneOf_i5_data_remaining_anyOf_i1) |

###### <a name="oneOf_i4_oneOf_i5_data_remaining_anyOf_i0"></a>5.6.6.8.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > remaining > anyOf > item 0`

|              |           |
| ------------ | --------- |
| **Type**     | `integer` |
| **Required** | No        |

| Restrictions |         |
| ------------ | ------- |
| **Minimum**  | &ge; 0  |
| **Maximum**  | &le; 64 |

###### <a name="oneOf_i4_oneOf_i5_data_remaining_anyOf_i1"></a>5.6.6.8.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > GameEventEvent > data > remaining > anyOf > item 1`

|              |        |
| ------------ | ------ |
| **Type**     | `null` |
| **Required** | No     |

### <a name="oneOf_i4_oneOf_i6"></a>5.7. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent`

**Title:** SettingsChangedEvent

|                           |                              |
| ------------------------- | ---------------------------- |
| **Type**                  | `object`                     |
| **Required**              | No                           |
| **Additional properties** | Not allowed                  |
| **Defined in**            | #/$defs/SettingsChangedEvent |

**Description:** Mod reports a setting the player changed while connected. No reply is expected.

| Property                                         | Pattern | Type   | Deprecated | Definition                     | Title/Description   |
| ------------------------------------------------ | ------- | ------ | ---------- | ------------------------------ | ------------------- |
| + [v](#oneOf_i4_oneOf_i6_v )                     | No      | const  | No         | -                              | V                   |
| + [type](#oneOf_i4_oneOf_i6_type )               | No      | const  | No         | -                              | Type                |
| + [event_id](#oneOf_i4_oneOf_i6_event_id )       | No      | string | No         | -                              | Event Id            |
| + [event](#oneOf_i4_oneOf_i6_event )             | No      | const  | No         | -                              | Event               |
| + [occurred_at](#oneOf_i4_oneOf_i6_occurred_at ) | No      | string | No         | -                              | Occurred At         |
| + [data](#oneOf_i4_oneOf_i6_data )               | No      | object | No         | In #/$defs/SettingsChangedData | SettingsChangedData |

#### <a name="oneOf_i4_oneOf_i6_v"></a>5.7.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i6_type"></a>5.7.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i6_event_id"></a>5.7.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i6_event"></a>5.7.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "settings_changed" reports a changed setting.

Specific value: `"settings_changed"`

#### <a name="oneOf_i4_oneOf_i6_occurred_at"></a>5.7.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod sent the event, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i6_data"></a>5.7.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > data`

**Title:** SettingsChangedData

|                           |                             |
| ------------------------- | --------------------------- |
| **Type**                  | `object`                    |
| **Required**              | Yes                         |
| **Additional properties** | Not allowed                 |
| **Defined in**            | #/$defs/SettingsChangedData |

**Description:** The new settings. See SettingsChangedData.

| Property                                          | Pattern | Type             | Deprecated | Definition | Title/Description |
| ------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [language](#oneOf_i4_oneOf_i6_data_language )   | No      | string           | No         | -          | Language          |
| + [profanity](#oneOf_i4_oneOf_i6_data_profanity ) | No      | enum (of string) | No         | -          | Profanity         |

##### <a name="oneOf_i4_oneOf_i6_data_language"></a>5.7.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > data > language`

**Title:** Language

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The language he speaks in this game, as the player chose it in the mod's settings. Example: "en".

| Restrictions                      |                                                                                                                                                 |
| --------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| **Max length**                    | 16                                                                                                                                              |
| **Must match regular expression** | ```^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z%5D%7B2%2C3%7D%28-%5BA-Za-z0-9%5D%7B2%2C8%7D%29%3F%24) |

##### <a name="oneOf_i4_oneOf_i6_data_profanity"></a>5.7.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SettingsChangedEvent > data > profanity`

**Title:** Profanity

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** How crude he is, as the player chose it in the mod's settings: off, mild or full. Example: "mild".

Must be one of:
* "off"
* "mild"
* "full"

### <a name="oneOf_i4_oneOf_i7"></a>5.8. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent`

**Title:** MemoryWipedEvent

|                           |                          |
| ------------------------- | ------------------------ |
| **Type**                  | `object`                 |
| **Required**              | No                       |
| **Additional properties** | Not allowed              |
| **Defined in**            | #/$defs/MemoryWipedEvent |

**Description:** Mod reports that the operator erased his memory of this world. No reply is expected.

| Property                                         | Pattern | Type   | Deprecated | Definition                 | Title/Description |
| ------------------------------------------------ | ------- | ------ | ---------- | -------------------------- | ----------------- |
| + [v](#oneOf_i4_oneOf_i7_v )                     | No      | const  | No         | -                          | V                 |
| + [type](#oneOf_i4_oneOf_i7_type )               | No      | const  | No         | -                          | Type              |
| + [event_id](#oneOf_i4_oneOf_i7_event_id )       | No      | string | No         | -                          | Event Id          |
| + [event](#oneOf_i4_oneOf_i7_event )             | No      | const  | No         | -                          | Event             |
| + [occurred_at](#oneOf_i4_oneOf_i7_occurred_at ) | No      | string | No         | -                          | Occurred At       |
| + [data](#oneOf_i4_oneOf_i7_data )               | No      | object | No         | In #/$defs/MemoryWipedData | MemoryWipedData   |

#### <a name="oneOf_i4_oneOf_i7_v"></a>5.8.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i7_type"></a>5.8.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i7_event_id"></a>5.8.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i7_event"></a>5.8.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "memory_wiped" reports that his memory was erased.

Specific value: `"memory_wiped"`

#### <a name="oneOf_i4_oneOf_i7_occurred_at"></a>5.8.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod erased his memory, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i7_data"></a>5.8.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > MemoryWipedEvent > data`

**Title:** MemoryWipedData

|                           |                         |
| ------------------------- | ----------------------- |
| **Type**                  | `object`                |
| **Required**              | Yes                     |
| **Additional properties** | Any type allowed        |
| **Defined in**            | #/$defs/MemoryWipedData |

**Description:** Empty: nothing is carried. See MemoryWipedData.

### <a name="oneOf_i4_oneOf_i8"></a>5.9. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent`

**Title:** SoldierRecruitedEvent

|                           |                               |
| ------------------------- | ----------------------------- |
| **Type**                  | `object`                      |
| **Required**              | No                            |
| **Additional properties** | Not allowed                   |
| **Defined in**            | #/$defs/SoldierRecruitedEvent |

**Description:** Mod reports a new soldier with no name; the backend answers with name_soldier.

| Property                                         | Pattern | Type   | Deprecated | Definition                      | Title/Description    |
| ------------------------------------------------ | ------- | ------ | ---------- | ------------------------------- | -------------------- |
| + [v](#oneOf_i4_oneOf_i8_v )                     | No      | const  | No         | -                               | V                    |
| + [type](#oneOf_i4_oneOf_i8_type )               | No      | const  | No         | -                               | Type                 |
| + [event_id](#oneOf_i4_oneOf_i8_event_id )       | No      | string | No         | -                               | Event Id             |
| + [event](#oneOf_i4_oneOf_i8_event )             | No      | const  | No         | -                               | Event                |
| + [occurred_at](#oneOf_i4_oneOf_i8_occurred_at ) | No      | string | No         | -                               | Occurred At          |
| + [data](#oneOf_i4_oneOf_i8_data )               | No      | object | No         | In #/$defs/SoldierRecruitedData | SoldierRecruitedData |

#### <a name="oneOf_i4_oneOf_i8_v"></a>5.9.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i8_type"></a>5.9.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i8_event_id"></a>5.9.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i8_event"></a>5.9.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "soldier_recruited" reports a nameless new soldier.

Specific value: `"soldier_recruited"`

#### <a name="oneOf_i4_oneOf_i8_occurred_at"></a>5.9.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod recruited the soldier, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i8_data"></a>5.9.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > data`

**Title:** SoldierRecruitedData

|                           |                              |
| ------------------------- | ---------------------------- |
| **Type**                  | `object`                     |
| **Required**              | Yes                          |
| **Additional properties** | Not allowed                  |
| **Defined in**            | #/$defs/SoldierRecruitedData |

**Description:** Who was recruited. See SoldierRecruitedData.

| Property                                                | Pattern | Type             | Deprecated | Definition | Title/Description |
| ------------------------------------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [soldier_uuid](#oneOf_i4_oneOf_i8_data_soldier_uuid ) | No      | string           | No         | -          | Soldier Uuid      |
| + [rank](#oneOf_i4_oneOf_i8_data_rank )                 | No      | enum (of string) | No         | -          | Rank              |

##### <a name="oneOf_i4_oneOf_i8_data_soldier_uuid"></a>5.9.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > data > soldier_uuid`

**Title:** Soldier Uuid

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** Minecraft UUID of the new soldier, in canonical 8-4-4-4-12 form. Set by the mod. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i4_oneOf_i8_data_rank"></a>5.9.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > SoldierRecruitedEvent > data > rank`

**Title:** Rank

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** The rank the recruit got, lowercased. Example: "soldier".

Must be one of:
* "worker"
* "soldier"
* "secret_police"
* "officer"

### <a name="oneOf_i4_oneOf_i9"></a>5.10. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent`

**Title:** InformantReportEvent

|                           |                              |
| ------------------------- | ---------------------------- |
| **Type**                  | `object`                     |
| **Required**              | No                           |
| **Additional properties** | Not allowed                  |
| **Defined in**            | #/$defs/InformantReportEvent |

**Description:** Mod reports what the informant heard, as soon as he vanishes. No reply is expected.

| Property                                         | Pattern | Type   | Deprecated | Definition                     | Title/Description   |
| ------------------------------------------------ | ------- | ------ | ---------- | ------------------------------ | ------------------- |
| + [v](#oneOf_i4_oneOf_i9_v )                     | No      | const  | No         | -                              | V                   |
| + [type](#oneOf_i4_oneOf_i9_type )               | No      | const  | No         | -                              | Type                |
| + [event_id](#oneOf_i4_oneOf_i9_event_id )       | No      | string | No         | -                              | Event Id            |
| + [event](#oneOf_i4_oneOf_i9_event )             | No      | const  | No         | -                              | Event               |
| + [occurred_at](#oneOf_i4_oneOf_i9_occurred_at ) | No      | string | No         | -                              | Occurred At         |
| + [data](#oneOf_i4_oneOf_i9_data )               | No      | object | No         | In #/$defs/InformantReportData | InformantReportData |

#### <a name="oneOf_i4_oneOf_i9_v"></a>5.10.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

#### <a name="oneOf_i4_oneOf_i9_type"></a>5.10.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "event".

Specific value: `"event"`

#### <a name="oneOf_i4_oneOf_i9_event_id"></a>5.10.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > event_id`

**Title:** Event Id

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Generated by the mod: evt_ followed by 8 to 32 letters or digits. Unique per event. Example: evt_01HZX8K2M9.

| Restrictions                      |                                                                                                         |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^evt_[A-Za-z0-9]{8,32}$``` [Test](https://regex101.com/?regex=%5Eevt_%5BA-Za-z0-9%5D%7B8%2C32%7D%24) |

#### <a name="oneOf_i4_oneOf_i9_event"></a>5.10.4. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > event`

**Title:** Event

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Name of the event. "informant_report" carries what the informant heard.

Specific value: `"informant_report"`

#### <a name="oneOf_i4_oneOf_i9_occurred_at"></a>5.10.5. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > occurred_at`

**Title:** Occurred At

|              |             |
| ------------ | ----------- |
| **Type**     | `string`    |
| **Required** | Yes         |
| **Format**   | `date-time` |

**Description:** When the mod saw the informant vanish, from the mod's clock, in UTC with the Z suffix. Example: 2026-10-18T12:00:00Z.

#### <a name="oneOf_i4_oneOf_i9_data"></a>5.10.6. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data`

**Title:** InformantReportData

|                           |                             |
| ------------------------- | --------------------------- |
| **Type**                  | `object`                    |
| **Required**              | Yes                         |
| **Additional properties** | Not allowed                 |
| **Defined in**            | #/$defs/InformantReportData |

**Description:** Who was heard and what. See InformantReportData.

| Property                                              | Pattern | Type            | Deprecated | Definition | Title/Description |
| ----------------------------------------------------- | ------- | --------------- | ---------- | ---------- | ----------------- |
| + [player_uuid](#oneOf_i4_oneOf_i9_data_player_uuid ) | No      | string          | No         | -          | Player Uuid       |
| + [player_name](#oneOf_i4_oneOf_i9_data_player_name ) | No      | string          | No         | -          | Player Name       |
| + [lines](#oneOf_i4_oneOf_i9_data_lines )             | No      | array of string | No         | -          | Lines             |

##### <a name="oneOf_i4_oneOf_i9_data_player_uuid"></a>5.10.6.1. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > player_uuid`

**Title:** Player Uuid

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |
| **Format**   | `uuid`   |

**Description:** Minecraft UUID of the player who was overheard, in canonical 8-4-4-4-12 form. Set by the mod. Example: "7f3c2a10-5b1e-4c8d-9a2f-1e2d3c4b5a69".

| Restrictions                      |                                                                                                                                                                                                                                                   |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Must match regular expression** | ```^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$``` [Test](https://regex101.com/?regex=%5E%5B0-9a-fA-F%5D%7B8%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B4%7D-%5B0-9a-fA-F%5D%7B12%7D%24) |

##### <a name="oneOf_i4_oneOf_i9_data_player_name"></a>5.10.6.2. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > player_name`

**Title:** Player Name

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** The player's in-game name, 1 to 16 characters. Example: "Luciano".

| Restrictions                      |                                                                                     |
| --------------------------------- | ----------------------------------------------------------------------------------- |
| **Min length**                    | 1                                                                                   |
| **Max length**                    | 16                                                                                  |
| **Must match regular expression** | ```^[A-Za-z0-9_]+$``` [Test](https://regex101.com/?regex=%5E%5BA-Za-z0-9_%5D%2B%24) |

##### <a name="oneOf_i4_oneOf_i9_data_lines"></a>5.10.6.3. Property `Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > lines`

**Title:** Lines

|              |                   |
| ------------ | ----------------- |
| **Type**     | `array of string` |
| **Required** | Yes               |

**Description:** Public chat lines the informant heard the player say, oldest first, 1 to 8. Never private messages. Never logged at INFO. Example: ["I hate his taxes."].

|                      | Array restrictions |
| -------------------- | ------------------ |
| **Min items**        | 1                  |
| **Max items**        | 8                  |
| **Items unicity**    | False              |
| **Additional items** | False              |
| **Tuple validation** | See below          |

| Each item of this array must be                    | Description |
| -------------------------------------------------- | ----------- |
| [lines items](#oneOf_i4_oneOf_i9_data_lines_items) | -           |

###### <a name="oneOf_i4_oneOf_i9_data_lines_items"></a>5.10.6.3.1. Machiavillager bridge protocol > oneOf > item 4 > oneOf > InformantReportEvent > data > lines > lines items

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | No       |

| Restrictions   |     |
| -------------- | --- |
| **Min length** | 1   |
| **Max length** | 256 |

## <a name="oneOf_i5"></a>6. Property `Machiavillager bridge protocol > oneOf > Error`

**Title:** Error

|                           |               |
| ------------------------- | ------------- |
| **Type**                  | `object`      |
| **Required**              | No            |
| **Additional properties** | Not allowed   |
| **Defined in**            | #/$defs/Error |

**Description:** Either side reports a message it cannot accept. The code set is closed for branching.

| Property                      | Pattern | Type             | Deprecated | Definition | Title/Description |
| ----------------------------- | ------- | ---------------- | ---------- | ---------- | ----------------- |
| + [v](#oneOf_i5_v )           | No      | const            | No         | -          | V                 |
| + [type](#oneOf_i5_type )     | No      | const            | No         | -          | Type              |
| + [code](#oneOf_i5_code )     | No      | enum (of string) | No         | -          | Code              |
| + [detail](#oneOf_i5_detail ) | No      | string           | No         | -          | Detail            |

### <a name="oneOf_i5_v"></a>6.1. Property `Machiavillager bridge protocol > oneOf > Error > v`

**Title:** V

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Wire version of the message. Always 1. A breaking change bumps it.

Specific value: `1`

### <a name="oneOf_i5_type"></a>6.2. Property `Machiavillager bridge protocol > oneOf > Error > type`

**Title:** Type

|              |         |
| ------------ | ------- |
| **Type**     | `const` |
| **Required** | Yes     |

**Description:** Message kind. Always "error".

Specific value: `"error"`

### <a name="oneOf_i5_code"></a>6.3. Property `Machiavillager bridge protocol > oneOf > Error > code`

**Title:** Code

|              |                    |
| ------------ | ------------------ |
| **Type**     | `enum (of string)` |
| **Required** | Yes                |

**Description:** Why the message was refused, from a closed set the other side can branch on. bad_message: could not be parsed or broke a rule. unsupported_protocol: the protocol version is not supported. unauthorized: the token was wrong or missing. internal: the sender failed unexpectedly.

Must be one of:
* "bad_message"
* "unsupported_protocol"
* "unauthorized"
* "internal"

### <a name="oneOf_i5_detail"></a>6.4. Property `Machiavillager bridge protocol > oneOf > Error > detail`

**Title:** Detail

|              |          |
| ------------ | -------- |
| **Type**     | `string` |
| **Required** | Yes      |

**Description:** Short human-readable explanation, up to 500 characters. It never repeats the rejected payload. Example: "action args do not match the speak schema".

| Restrictions   |     |
| -------------- | --- |
| **Max length** | 500 |

----------------------------------------------------------------------------------------------------------------------------
