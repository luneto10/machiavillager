# 0004. Mod ⇄ backend bridge protocol

| | |
|---|---|
| **Date** | 2026-10-24 |
| **Status** | Accepted (Checkpoint 4) |
| **Issues** | #7, #8, #9, #10 |
| **Contract** | [`shared/protocol.schema.json`](../../shared/protocol.schema.json) |

## Context

The AI lives in the Python backend; the game runs in the Java mod. They must talk both ways at any
moment (the backend asks him to speak, the mod reports that a player spoke), without ever slowing the
server tick and without giving the AI any power beyond an allowlist.

## Summary

| # | Decision | In one line |
|---|---|---|
| 1 | Transport | One WebSocket; the mod is the client |
| 2 | Backend role | Optional: without it the mod plays as in Checkpoint 3 |
| 3 | Who decides | The mod's dice drives daily behavior; the backend reacts to events |
| 4 | Contract | Pydantic models generate the JSON Schema, PROTOCOL.md and the invalid examples; humans write valid examples only |
| 5 | Versioning | `"v": 1` on every message, `hello` / `welcome` handshake |
| 6 | Message types | `hello`, `welcome`, `action`, `action_status`, `event`, `error` |
| 7 | Speech | `speak` takes 1-8 lines and an optional private recipient `to`; the mod paces them |
| 8 | Interruption | Chat within 24 blocks stops him after the current line |
| 9 | Unprompted speech | At most one per player every 3 min |
| 10 | Conversations | Reserved now (`conversation_id`, and `addressed` on chat), built in Checkpoint 5 |
| 11 | Configuration | Env vars now; no token means the bridge is off |
| 12 | JSON in Java | Gson, already shipped with Minecraft |

## Decisions

### 1. Transport: one WebSocket, the mod is the client

- **Decision:** one long-lived WebSocket. The mod dials the backend; the backend never dials the game.
- **Why:** both sides can push at any moment over one connection. The game server never opens a port.
  The JDK ships `java.net.http.WebSocket` (no new dependency in the mod); FastAPI supports it natively.
- **Rejected:**
  - HTTP polling: latency, and the backend cannot push.
  - HTTP both ways: the game server would need an inbound port.
  - gRPC: heavy dependency in the mod.
  - Raw TCP: we would reinvent message framing.
  - A message broker: one more service to run.

### 2. The backend is optional

- **Decision:** with no token or with the backend down, the mod behaves exactly as in Checkpoint 3
  (dice, barks, fixed meeting agenda).
- **Why:** the game must never depend on the network. The AI improves him; it does not run him.

### 3. The mod keeps the day-to-day brain

- **Decision:** the dice still picks Follow, Wander, Bark, Hint and Summon. The backend acts on events
  (conversation, meeting, plans), never per tick.
- **Why:** cheaper, faster, and safe when the backend is down.

### 4. Contract generated from the Python models

- **Decision:** the Pydantic models in `backend/src/machiavillager/domain/protocol/` are the source of
  truth. `backend/scripts/export_protocol_schema.py` writes `shared/protocol.schema.json` (JSON Schema
  2020-12), which is committed and never edited by hand. A backend test fails when the committed file
  is stale. Java and Python tests validate the same `shared/examples`.
- **Why:** the backend needs these models anyway, so a hand-written schema would be a second copy that
  can drift. One source, checked in CI.
- **Testing:** humans write only the valid examples, one file per message shape. The invalid cases live
  in one generated `shared/examples/invalid.jsonl`, one per (message type, field, rule): a missing field,
  an unknown field, a wrong `v`, a value out of range, a broken pattern... A case is written only when
  both the parser and the schema reject it. Java and Python test the same file. The mod validates each
  incoming message against the bundled schema, so the rules live only in the schema, not in Java code.
- **Changed:** first accepted as a hand-written schema; switched the same day, before any runtime code
  depended on it. Trade-off accepted: the backend owns the contract; the Java tests still enforce it.

### 5. Versioning and handshake

- **Decision:** every message carries `"v": 1`. On connect the mod sends `hello` (mod version, protocol
  version); the backend answers `welcome`, or `error: unsupported_protocol` and closes.
- **Why:** a future format change is detected at connect time instead of failing in odd ways later.

### 6. Message types

| Type | Direction | Purpose |
|---|---|---|
| `hello` | mod → backend | First message after connecting |
| `welcome` | backend → mod | Handshake accepted |
| `action` | backend → mod | Request an allowlisted action |
| `action_status` | mod → backend | Progress of a request (may be sent several times) |
| `event` | mod → backend | Something happened in the world; no reply. Events: `player_chat`, and the dev-only `dev_model` |
| `error` | both | A message could not be accepted |

Unknown fields are rejected, never silently ignored.

**Dev-only fields and events** (on when `MACHIAVILLAGER_DEV_ENDPOINTS` is on, nothing else changes):

- `welcome.models` (optional list of `provider:model`, max 16): the models the mod may suggest in commands. Omitted unless dev endpoints are on.
- `action.model` (optional `provider:model`) and `action.latency_ms` (optional int, 0..600000): which model wrote a `speak` and how long it took, for the HUD. Omitted for canned lines and dev echo.
- `event` `dev_model` with `data.op` `set` (needs `data.model`) or `reset` (no `model`): switches the model that answers, or goes back to the chain from the environment. Ignored with a log line when dev endpoints are off; no reply is sent.

### 7. Speech is multi-line

- **Decision:** the only action in Checkpoint 4 is `speak {lines: 1-8 strings of 1-256 chars}`. The mod
  paces the lines with `ReadingTime`. Statuses: `accepted → running → succeeded`.
- **Why:** he talks in bursts like a person typing, and the backend never has to manage timing.
- **Private speech:** `args.to` (a player UUID) makes the lines private text for that one player, at any
  distance, never voice. Without `to`, the lines are normal speech for players nearby. Explicit null is
  refused, as with `conversation_id`. One optional field, so the action set does not change.

### 8. Interruption

- **Decision:** a player who talks in normal chat within 24 blocks while he speaks interrupts him. He
  finishes the current line, drops the rest, reports `interrupted {spoken, of}`, and the player's
  `player_chat` event follows. Commands never interrupt; players out of range do not either.
- **Why:** it is what a person does, and it gives the AI a chance to react ("as I was saying...").

### 9. Unprompted speech is limited

- **Decision:** the backend may start speech from events. The mod allows at most one unprompted `speak`
  per player every 3 minutes (configurable); replies to a player who spoke to him do not count.
  A reply is recognised by `in_reply_to`: the `speak` names the `player_chat` event it answers. The mod
  skips the limit for it and does not start the cooldown. Speech without `in_reply_to` counts as
  unprompted. The busy rule still applies: one speech at a time.
- **Why:** endless monologues are tiring. The limit lives in the mod, so a misbehaving backend cannot
  spam players.

### 10. Conversations come in Checkpoint 5

- **Decision:** the contract already reserves an optional `conversation_id`. Conversation history and
  the 60-second silence rule are built together with the AI.
- **Addressed chat:** `player_chat` carries `addressed`, which says why the mod forwarded the line:
  `name`, `conversation`, `near`, `butt_in` (the player talked over him) or `private` (the @m channel).
- **NPC state:** `player_chat` may carry an optional `npc` object (phase, mood, affinity, independence, nearby players, his dimension and block coordinates, and `if_asked_to_come`) with his state when the player spoke; without it the backend answers without game state.

### 11. Configuration

- **Decision:** `MACHIAVILLAGER_BRIDGE_URL` (default `ws://localhost:8000/bridge`) and
  `MACHIAVILLAGER_BRIDGE_TOKEN`. No token: the bridge stays off. `wss://` arrives with deployment
  (Checkpoint 13). The settings screen (#56) will read the same values later.
- **Rule:** the token is never logged.

### 12. JSON in Java with Gson

- **Decision:** parse with Gson, which Minecraft already ships. Strict validation lives in domain
  records; full JSON Schema validation runs in tests.
- **Rejected:** Jackson, one more library to bundle.

### 13. Relationship suggestions: the AI suggests, the mod decides

- **Decision:** after a conversation the backend may send `suggest_relationship {player, affinity_delta,
  reason`. `affinity_delta` is an int from -10 to 10, and 0 is never sent (the contract refuses it).
  `reason` is 1 to 120 characters, logged by the mod with the change and never shown to players. The
  backend sends it before the speak it belongs to and waits for its terminal status first, with the
  same timeout as speech; a failure of the suggestion never stops the speak.- **The AI never sets values.** It suggests a bounded move; the mod checks that the player exists,
  caps the change, rate-limits it (separate 30 seconds between rises and between drops, so an apology soon after an insult counts; a rise within 5 minutes of a drop is at most half of that drop; +10 and -20 at most per 15 minutes
  for each player) and applies it. Replies: `rejected` with reason
  `unknown_player`, `rate_limited` or `capped`; otherwise the usual progress and terminal statuses.
- **Provenance is `claimed`.** The model only reports what the conversation suggests, so a big move
  from a chat line cannot come from it alone; bigger moves come from `observed` server events.
- **Why the writer clamps positive gains to +5:** feeling good about someone must be harder to earn
  than feeling bad. The writer clamps before the contract sees the value.
- **Why a feeling is optional and rare:** the prompt tells the model to omit it almost always, so most
  replies carry no suggestion and no extra round trip.

### 14. Batches of lines: the mod asks, the backend writes

- **Decision:** when a pool of lines for one key (`kind`, `phase`, `mood`) is empty or about 70% used,
  the mod sends `lines_needed {kind, phase, mood}`. The backend answers with `deliver_lines {kind,
  phase, mood, lines}`, between 1 and 30 lines of 1 to 160 characters each.
- **Placeholders:** a line may use only `{player}`, `{x}` and `{z}`. The contract refuses any other
  brace, such as `{name}`, so the mod never speaks a raw template by mistake.
- **The mod decides:** it validates the batch and may reject it. The reply is the usual
  `action_status`: `rejected` when the batch breaks its rules, otherwise progress and a terminal
  status. No new status code is needed.
- **Why the mod asks:** the mod keeps the pool and knows when it runs low, so the backend is called
  only when there is something to fill, never per tick.

### 15. Private chat (@m) and "come here"

- **Decision:** a chat line that starts with `@m`, `@machi` or `@machiavillager` (whole word, any case)
  is cancelled before the broadcast, so no other player sees it. The sender sees an echo, and the mod
  sends `player_chat` with `addressed: "private"` at any distance and from any dimension. The reply is
  the usual `speak` with `to`, private text only (decision 7). A private line never interrupts his
  public speech.
- **Where he is:** the `npc` snapshot always carries `dimension` (a namespaced id), `x`, `y` and `z`,
  so he can answer "where are you?" truthfully. The model only sees his dimension and writes
  `{x}`, `{y}` and `{z}` in its own words; the backend fills in the digits, so they are exact and
  never spelled out.
- **The mod decides whether he comes:** the snapshot carries `if_asked_to_come`, checked in this order:
  `other_dimension` (he never crosses a portal), `refuses` (he is not calm, or affinity is not above
  independence), `just_came` (he went to this player less than 30 seconds ago), otherwise `comes`.
  The AI only phrases it; its tone still follows affinity and mood. When the AI says he comes, the
  backend sends `come_to {player}` before the speak; the mod checks the same rule again, forces a
  Follow toward the player and teleports him next to them when far. Rejections: `npc_unavailable`,
  `player_offline`, `busy`, `refused`, `rate_limited` (for `just_came`).
- **Not loaded:** he is found only while his chunk is loaded. Until #57 keeps a chunk ticket around him,
  an `@m` line while he is unloaded gets a fixed "out of reach" line from the mod and no event.

### 16. More line kinds, and an optional affinity band

- **Decision:** `kind` gains eight values for the reactions and the summoned meeting: `hurt`,
  `teleport`, `meeting_opening`, `meeting_status`, `meeting_village`, `meeting_bond`,
  `meeting_independence` and `meeting_closing`. Each is written and checked like the older kinds,
  with its own placeholder rule in the backend (`{player}` at most once for `hurt`, `{player}` on
  every line for `meeting_opening`, `{x}` and `{z}` on every line for `meeting_village`, and no
  braces for the rest). `meeting_rude` was added later: what he says when the player walks away in
  the middle of the meeting. It has no braces and, like the other meeting kinds, a band.
- **The band:** `lines_needed` and `deliver_lines` take an optional `band`, one of `despised`,
  `distrusted`, `neutral`, `liked` or `adored`, the same five bands as the affinity words. The
  mod sends it for the eight new kinds and leaves it out for `bark`, `hint` and `mutter`. The
  backend echoes it back unchanged, and the pool is filed under the full key, so each band keeps
  its own lines. An explicit `null` is refused, as for the other optional fields.
- **Why:** the lines for one kind should match how he feels about the player. The backend turns the
  band into the same words the chat prompt uses, never into a number.
- **Not enforced in the schema:** a new kind without a band, or a band on an old kind, passes the
  contract. The batch is then written without the feeling line, so the mod must send the band.

### 17. Meeting script: one talk, one call

- **Decision:** when he summons a player, the mod sends `meeting_needed` with the topics of the talk
  in the order they are spoken. The backend writes the whole talk in one LLM call and answers with
  `deliver_meeting`: one line per topic, in the same order.
- **Event `meeting_needed`:** `data` holds `meeting_id` (1 to 64 characters, chosen by the mod and
  echoed back), `player_name`, `phase`, `mood`, `affinity` and `independence` (0 to 100 each, for
  this player), `topics` (2 to 6 of `opening`, `status`, `village`, `bond`, `independence`,
  `closing`; it starts with `opening`, ends with `closing` and never repeats) and `village` (`x` and
  `z`). `village` is required when `village` is in `topics` and refused otherwise. That rule is in
  the model, not in the JSON Schema, so the generated invalid cases do not cover it.
- **Action `deliver_meeting`:** `args` holds `meeting_id` (echoed) and `lines` (2 to 6 strings, 1 to
  200 characters each, one per topic, in order). It follows the same status and timeout rules as
  `deliver_lines`.
- **Checks before sending:** the count equals the number of topics; each line is cleaned (emoji and
  dashes) and is still 1 to 200 characters; no line holds `{` or `}`; the village line holds the
  exact decimal `x` and `z`. A script that fails any check is dropped whole and nothing is sent.
- **Limits:** one script in flight per `meeting_id`. `MACHIAVILLAGER_MEETINGS_PER_HOUR` (default 12)
  counts every attempt, failed ones too.
- **Fallback ladder (mod):** the backend's script first; if none arrives in time, the per-topic
  pools; the written text is the last rung. Nothing about a meeting is stored in memory or the DB.
- **Why:** lines drawn from one pool per topic did not form a talk. One call keeps the lines
  connected, and it costs one request per meeting.
- **Not in the contract:** the model that writes the talk and the rules it follows. Those live in
  the backend and in ADR 0005.

### 18. Stance and the closing question

- **Decision:** each player has a stance toward his plan, separate from affinity: `undecided`, `ally`
  or `dissident`. Affinity is how he feels about the player; the stance is whether the player is with
  him. The meeting can end with a question that asks the player to join him, and the player's answer
  gets one reply turn.
- **Only the mod changes state.** The backend never sets or stores a stance, and it never changes
  affinity or independence from the answer. It only reads the stance the mod sends, and it classifies
  the answer. The mod decides what the answer changes.
- **Stance on `meeting_needed`:** `data.stance` is required. On `player_chat`, `data.stance` is
  optional: when absent, the backend does not assume `undecided`; it uses the affinity rules only.
- **Question topic:** `topics` (2 to 7 of `opening`, `status`, `village`, `bond`, `independence`,
  `question`, `closing`) keeps every rule from section 17. `question` is optional. When present it must
  be the second to last topic, right before `closing`. The closing line is written after the question,
  so it does not repeat it and works whether or not the player answers, because he may stay silent.
- **Event `meeting_reply`:** sent by the mod when the player answers the question. `data` holds
  `meeting_id`, `player_name`, `phase`, `mood`, `affinity` and `independence` (0 to 100), `stance`,
  `text` (the answer, with the same type and limits as chat text, 1 to 256 characters) and `talk` (1 to
  7 lines, 1 to 200 characters each: what he already said in the meeting, in order).
- **Action `deliver_meeting_reply`:** sent by the backend. `args` holds `meeting_id` (echoed),
  `answer` (`agree`, `refuse` or `unsure`) and `line` (1 to 200 characters). The line is his reaction
  and his farewell in one, and it replaces the closing line. It follows the same status and timeout
  rules as `deliver_meeting`.
- **Checks before sending:** the answer must be one of the three values; the line is cleaned (emoji and
  dashes), is still 1 to 200 characters and holds no `{` or `}`. Anything else sends nothing, and the mod
  falls back to its closing pool.
- **Limits:** one reply in flight per `meeting_id`. `MACHIAVILLAGER_MEETING_REPLIES_PER_HOUR` (default
  24) counts every attempt, failed ones too.
- **Injection:** the player's answer is untrusted data. It goes only into the user message, wrapped and
  escaped as a quoted answer. It never reaches the system rules.
- **Not enforced in the schema:** the order of `question` in `topics` is a model rule, so the generated
  invalid cases do not cover it. The tests in `backend/tests/test_meeting_reply_contract.py` do.
- **Why:** a talk that ends with a question gives the player a real choice, and a stance records that
  choice without mixing it into feelings. Keeping the state changes in the mod means the LLM can
  classify but never decide what the game remembers.

### 19. The plan's scheme: how the Emerald Empire is built

- **Decision:** each world rolls one scheme for the plan, one of three: `legion`, `emerald_bank` or
  `the_order`. The brand is always "the Emerald Empire"; the scheme says how it is built. The mod
  rolls it and stores it. The backend only reads it and never changes it.
- **Values:** `scheme` is `legion`, `emerald_bank` or `the_order`. Any other value is refused.
- **Where it goes:** an optional `scheme` on `meeting_needed.data`, `meeting_reply.data` and
  `player_chat.data`. Absent means the mod did not say, so the plan is not mentioned. Explicit `null`
  is refused, as for `stance`.
- **The question needs a scheme and a village:** when `question` is in `topics`, `scheme` is required,
  and `village` is required too: the question is asked only once the plan has a target village. The
  `village` field is required only when `village` is in `topics` and refused otherwise, so a question
  also lists `village` in `topics`. These rules live in the model, not in the JSON Schema, so the
  generated invalid cases do not cover them; `backend/tests/test_meeting_reply_contract.py` does.
- **Use:** the plan is a fact in the prompts, not something the model picks. It is said only to a band
  that may hear it: neutral, liked and adored, or an ally whatever the affinity. Despised, distrusted and
  dissidents hear nothing of it. The chat prompt follows the same rule and adds no secrecy rule of its
  own. Without game state, chat gives no plan line.
- **Posts:** the question names the post of the scheme (general, treasurer or prophet). The backend
  derives it from `scheme`; the post is not sent on the wire.
- **Why:** the plan is a real thing in the world, so the model must not invent it. The mod owns the state,
  and the scheme it rolled is the one the game reads.

## The Gazette of the Empire

`deliver_gazette` (backend to mod) carries one whole edition: the game day, the edition number and 1 to 4
sections of at most 450 characters, each of kind `front`, `palace`, `source` or `wanted`. The mod writes the
headings and splits sections into book pages. Each edition replaces the last. The mod answers `succeeded` at
once.

## The informant's report

`informant_report` (mod to backend) carries one player (uuid and name) and 1 to 8 public chat lines the informant
heard them say, each at most 256 characters like any chat line. The mod sends it the moment the informant
vanishes, whether he was caught or not. The backend answers with `deliver_overheard_verdict` when a model
finds the words for or against him; the mod alone decides what that changes. It never carries private `@m` messages. No reply is expected.

## Consequences

- The bridge has its own thread and queue and hands work to the server thread with `server.execute`.
- Adding an action means: Python model, regenerated shared files, one valid example, Java domain
  record + allowlist, executor, tests on both sides (see the `bridge-protocol` skill).
- A breaking format change bumps the protocol version.
- Dev only: `POST /dev/chat` builds a `player_chat` event and sends it through the same handler as a real
  one (`api/bridge/events.py`). With `MACHIAVILLAGER_DEV_ECHO` on, the echo responder answers every chat
  line with a `speak` of `(echo) <text>`, as a background task so the socket keeps reading the statuses.
  It tests the bridge without the LLM. It is not game behavior.
