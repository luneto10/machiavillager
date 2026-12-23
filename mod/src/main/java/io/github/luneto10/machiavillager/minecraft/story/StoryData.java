package io.github.luneto10.machiavillager.minecraft.story;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormats;
import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.domain.debt.ItemRules;
import io.github.luneto10.machiavillager.domain.debt.LastRequest;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.faction.FactionRules;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import io.github.luneto10.machiavillager.domain.scepter.Throne;
import io.github.luneto10.machiavillager.domain.debt.RequestOutcome;
import io.github.luneto10.machiavillager.domain.debt.DebtReceipt;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.domain.lines.LineKey;
import io.github.luneto10.machiavillager.domain.lines.SavedLinePools;
import io.github.luneto10.machiavillager.domain.story.Personality;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.PlanRules;
import io.github.luneto10.machiavillager.domain.story.RespawnPlan;
import io.github.luneto10.machiavillager.domain.story.StoryProgress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The story state saved with the world. One per server: there is only one Machiavillager.
 * Holds immutable progress, relationships and the summons opt-outs. A change replaces the whole value and marks
 * the data dirty.
 */
public final class StoryData extends SavedData {
    // Declared before CODEC, which uses it: static fields initialize top to bottom.
    private static final Codec<RespawnPlan> RESPAWN_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.LONG.fieldOf("due_tick").forGetter(RespawnPlan::dueTick),
                    Codec.STRING.fieldOf("dimension").forGetter(RespawnPlan::dimension),
                    Codec.DOUBLE.fieldOf("x").forGetter(RespawnPlan::x),
                    Codec.DOUBLE.fieldOf("y").forGetter(RespawnPlan::y),
                    Codec.DOUBLE.fieldOf("z").forGetter(RespawnPlan::z))
            .apply(instance, RespawnPlan::new));

    // The stance and its opposing streak; the stance is stored by its wire name.
    private static final Codec<Commitment> COMMITMENT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("stance").forGetter(commitment -> Wire.name(commitment.stance())),
                    Codec.INT.fieldOf("opposing").forGetter(Commitment::opposing),
                    // Optional, so saves from before the answer time still load: nobody has answered clearly yet.
                    Codec.LONG.optionalFieldOf("answered_tick", Commitment.NEVER)
                            .forGetter(Commitment::answeredTick))
            .apply(instance, (stance, opposing, answeredTick) ->
                    new Commitment(Wire.parse(Stance.class, stance).orElse(Stance.UNDECIDED), opposing, answeredTick)));

    // One black book note: the player's name and the text, stored under the same keys the wire uses.
    private static final Codec<BookEntry> BOOK_ENTRY_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("player_name").forGetter(BookEntry::playerName),
                    Codec.STRING.fieldOf("text").forGetter(BookEntry::text))
            .apply(instance, BookEntry::new));

    // One diary entry: the day it is about, and the text he wrote for it.
    private static final Codec<DiaryEntry> DIARY_ENTRY_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.INT.fieldOf("day").forGetter(DiaryEntry::day),
                    Codec.STRING.fieldOf("text").forGetter(DiaryEntry::text))
            .apply(instance, DiaryEntry::new));

    // One debt the player owes him. The debtor is stored by UUID, the name only for the events sent when it runs out.
    private static final Codec<Debt> DEBT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.INT.fieldOf("goal_id").forGetter(Debt::goalId),
                    UUIDUtil.STRING_CODEC.fieldOf("debtor").forGetter(Debt::debtor),
                    Codec.STRING.fieldOf("debtor_name").forGetter(Debt::debtorName),
                    Codec.STRING.xmap(ItemRules::fromSaved, id -> id)
                            .fieldOf("item")
                            .forGetter(Debt::item),
                    Codec.INT.fieldOf("owed").forGetter(Debt::owed),
                    Codec.INT.fieldOf("paid").forGetter(Debt::paid),
                    Codec.LONG.fieldOf("due_tick").forGetter(Debt::dueTick))
            .apply(instance, Debt::new));

    // The mark a request leaves on its player: the outcome, the item and the amount.
    private static final Codec<LastRequest> LAST_REQUEST_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.xmap(
                                    name -> Wire.parse(RequestOutcome.class, name).orElse(RequestOutcome.FAILED),
                                    Wire::name)
                            .fieldOf("outcome")
                            .forGetter(LastRequest::outcome),
                    Codec.STRING.xmap(ItemRules::fromSaved, id -> id)
                            .fieldOf("item")
                            .forGetter(LastRequest::item),
                    Codec.INT.fieldOf("amount").forGetter(LastRequest::amount))
            .apply(instance, LastRequest::new));

    // A faction is saved by its name; an unknown name from a newer save reads as an error, not as neutral.
    private static final Codec<Faction> FACTION_CODEC = Codec.STRING.comapFlatMap(
            id -> Faction.fromId(id).map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown faction: " + id)),
            Faction::id);

    // One player's counts and the world days they were first met and last seen, saved by the keys the backend reads.
    private static final Codec<PlayerLedger> LEDGER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.INT.fieldOf("killed_him").forGetter(PlayerLedger::killedHim),
                    Codec.INT.fieldOf("gifts").forGetter(PlayerLedger::giftsAccepted),
                    Codec.INT.fieldOf("requests_delivered").forGetter(PlayerLedger::requestsDelivered),
                    Codec.INT.fieldOf("requests_failed").forGetter(PlayerLedger::requestsFailed),
                    Codec.INT.fieldOf("player_deaths").forGetter(PlayerLedger::playerDeaths),
                    Codec.INT.fieldOf("first_met_day").forGetter(PlayerLedger::firstMetDay),
                    Codec.INT.fieldOf("last_seen_day").forGetter(PlayerLedger::lastSeenDay))
            .apply(instance, PlayerLedger::new));

    // Read with the wire names; a value nobody knows falls back instead of failing the whole save.
    private static final Codec<NpcLanguage> LANGUAGE_CODEC = Codec.STRING.xmap(NpcLanguage::fromTag, NpcLanguage::tag);
    private static final Codec<Profanity> PROFANITY_CODEC = Codec.STRING.xmap(Profanity::fromWire, Profanity::wire);

    // Package-private for the save tests; the game reads and writes it through SavedDataType.
    private static final MapCodec<StoryData> CORE_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.DOUBLE.fieldOf("ambition").forGetter(data -> data.progress.ambition()),
                    Codec.STRING.fieldOf("phase").forGetter(data -> data.progress.phase().name()),
                    Codec.STRING.fieldOf("highest_phase").forGetter(data -> data.progress.highestPhase().name()),
                    Codec.INT.fieldOf("independence").forGetter(data -> data.relationships.independence()),
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).fieldOf("affinities")
                            .forGetter(data -> data.relationships.affinities()),
                    // Optional, so saves from before the meeting stance still load: nobody has answered yet.
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, COMMITMENT_CODEC)
                            .optionalFieldOf("commitments", Map.of())
                            .forGetter(data -> data.relationships.commitments()),
                    // Optional, so saves from before summons still load: nobody has opted out yet.
                    Codec.list(UUIDUtil.STRING_CODEC).optionalFieldOf("summon_opt_out", List.of())
                            .forGetter(data -> List.copyOf(data.summonOptOut)),
                    // Optional, so saves from before the AI wrote lines still load: no pools yet.
                    Codec.unboundedMap(Codec.STRING, Codec.list(Codec.STRING)).optionalFieldOf("line_pools", Map.of())
                            .forGetter(data -> idKeyed(data.linePools)),
                    // Optional, so saves from before the death respawn still load: nothing is pending.
                    RESPAWN_CODEC.optionalFieldOf("respawn")
                            .forGetter(data -> Optional.ofNullable(data.respawn)),
                    // Optional, so saves from before the plan still load: no plan until a village is found.
                    PlanCodec.FIELD.forGetter(data -> Optional.ofNullable(data.plan)),
                    // Optional, so saves from before the pie gift still load: nobody has been given a pie yet.
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).optionalFieldOf("gift_ticks", Map.of())
                            .forGetter(data -> data.lastGiftTicks),
                    // Optional, so saves from before the black book still load: he has written no notes yet.
                    Codec.list(BOOK_ENTRY_CODEC).optionalFieldOf("black_book", List.of())
                            .forGetter(data -> data.blackBook),
                    // Optional, so saves from before per-world settings still load: the world takes the config default.
                    LANGUAGE_CODEC.optionalFieldOf("npc_language").forGetter(data -> data.npcLanguage),
                    PROFANITY_CODEC.optionalFieldOf("profanity").forGetter(data -> data.profanity),
                    // Optional, so saves from before the insults command still load: nobody has opted out yet.
                    Codec.list(UUIDUtil.STRING_CODEC).optionalFieldOf("insults_opt_out", List.of())
                            .forGetter(data -> List.copyOf(data.insultsOptOut)),
                    // Optional, so saves from before the debts still load: nobody owes him anything yet.
                    Codec.list(DEBT_CODEC).optionalFieldOf("debts", List.of()).forGetter(data -> data.debts))
            .apply(instance, StoryData::restore));

    // Kept apart from the group above: a record builder takes at most sixteen fields, and the story has more.
    private static final Codec<MeetingFormat> MEETING_FORMAT_CODEC = Codec.STRING.xmap(
            name -> Wire.parse(MeetingFormat.class, name).orElse(MeetingFormat.BALANCE), Wire::name);

    private static final MapCodec<Carried> CARRIED_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    // Optional, so saves from before the gossip odds still load: he has not been counting yet.
                    Codec.INT.optionalFieldOf("meetings_since_gossip", 0).forGetter(Carried::meetingsSinceGossip),
                    UUIDUtil.STRING_CODEC.optionalFieldOf("last_gossip_target")
                            .forGetter(carried -> Optional.ofNullable(carried.lastGossipTarget())),
                    // Optional, so saves from before the pending page still load: nothing is pending.
                    Codec.list(Codec.STRING).optionalFieldOf("pending", List.of()).forGetter(Carried::pending),
                    // Optional, so saves from before the requests still load: no meeting has counted toward one yet.
                    Codec.INT.optionalFieldOf("meetings_since_request", 0)
                            .forGetter(Carried::meetingsSinceRequest),
                    // Optional, so saves from before the request marks still load: no player has news yet.
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, LAST_REQUEST_CODEC)
                            .optionalFieldOf("last_requests", Map.of())
                            .forGetter(Carried::lastRequests),
                    // Optional, so saves from before the ledger still load: nobody has been counted yet.
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, LEDGER_CODEC)
                            .optionalFieldOf("ledgers", Map.of())
                            .forGetter(Carried::ledgers),
                    // Optional, so saves from before the absence mark still load: nobody has come back yet.
                    Codec.list(UUIDUtil.STRING_CODEC).optionalFieldOf("returned", List.of())
                            .forGetter(carried -> List.copyOf(carried.returned())),
                    // Optional, so saves from before the diary still load: he has written no entries yet.
                    Codec.list(DIARY_ENTRY_CODEC).optionalFieldOf("diary", List.of())
                            .forGetter(Carried::diary),
                    // Optional, so saves from before the factions still load: everybody is neutral.
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, FACTION_CODEC)
                            .optionalFieldOf("factions", Map.of())
                            .forGetter(Carried::factions),
                    // Optional, so saves from before the Scepter still load: he holds it, as at the start.
                    UUIDUtil.STRING_CODEC.optionalFieldOf("scepter_holder")
                            .forGetter(carried -> Optional.ofNullable(carried.throne().holder())),
                    Codec.LONG.optionalFieldOf("scepter_since", 0L).forGetter(carried -> carried.throne().sinceTick()),
                    // Optional, so saves from before the formats still load: no format has been used yet.
                    MEETING_FORMAT_CODEC.listOf().optionalFieldOf("recent_formats", List.of())
                            .forGetter(Carried::recentFormats))
            .apply(instance, (meetings, target, pending, sinceRequest, lastRequests, ledgers, returned, diary, factions,
                    holder, since, formats) -> new Carried(
                    meetings, target.orElse(null), pending, sinceRequest, lastRequests, ledgers, Set.copyOf(returned),
                    diary, factions, new Throne(holder.orElse(null), since), formats)));

    // One flat map: the main group and the carried fields are saved together.
    static final Codec<StoryData> CODEC = Codec.mapPair(CORE_CODEC, CARRIED_CODEC)
            .xmap(pair -> pair.getFirst().withCarried(pair.getSecond()), data -> Pair.of(data, data.carried()))
            .codec();

    private static final SavedDataType<StoryData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "story"), StoryData::new, CODEC, null);

    private StoryProgress progress;
    private Relationships relationships;
    private Set<UUID> summonOptOut;
    private Map<LineKey, List<String>> linePools;
    // Null while he is alive: a pending respawn exists only between his death and his return.
    private RespawnPlan respawn;
    // Null until the first village is found: the plan is rolled then, and only then does it exist.
    private Plan plan;
    // The game time of each player's last accepted pie. Empty until someone gives him one.
    private Map<UUID, Long> lastGiftTicks;
    // The notes of his black book, saved whole. Empty until someone is written about.
    private List<BookEntry> blackBook;
    // His Emperor's Diary, one entry per game day, saved whole. Empty until a day is written.
    private List<DiaryEntry> diary = List.of();
    // Empty until the world's settings are set; the first read then takes the config default and saves it here.
    private Optional<NpcLanguage> npcLanguage;
    private Optional<Profanity> profanity;
    // The players who asked not to be insulted. Empty until someone opts out.
    private Set<UUID> insultsOptOut;
    // The debts he is owed, one per goal. Empty until someone owes him.
    private List<Debt> debts;
    // How many summoned meetings passed since he last gossiped, and about whom. Zero and null before any gossip.
    private int meetingsSinceGossip;
    private UUID lastGossipTarget;
    // The unfinished goals he last wrote down. Empty until he has one.
    private List<String> pending = List.of();
    // How many summoned meetings passed since a request was asked, and the mark each player's request left.
    private int meetingsSinceRequest;
    private Map<UUID, LastRequest> lastRequests = Map.of();
    // Each player's ledger, empty until someone joins. The returned set holds players to remark on, until he says so.
    private Map<UUID, PlayerLedger> ledgers = Map.of();
    // The last meeting formats, newest last, so the next meeting does not repeat them. Empty before any meeting.
    private List<MeetingFormat> recentFormats = List.of();
    // The side each player took; a player who is not here is neutral.
    private Map<UUID, Faction> factions = Map.of();
    // Who holds the Scepter: a player, or null when the Machiavillager does.
    private Throne throne = Throne.machiavillager();
    private Set<UUID> returned = Set.of();

    public StoryData() {
        this(StoryProgress.initial(), Relationships.initial(), Set.of(), Map.of(), null, null, Map.of(), List.of(),
                Optional.empty(), Optional.empty(), Set.of(), List.of());
    }

    private StoryData(
            StoryProgress progress,
            Relationships relationships,
            Set<UUID> summonOptOut,
            Map<LineKey, List<String>> linePools,
            RespawnPlan respawn,
            Plan plan,
            Map<UUID, Long> lastGiftTicks,
            List<BookEntry> blackBook,
            Optional<NpcLanguage> npcLanguage,
            Optional<Profanity> profanity,
            Set<UUID> insultsOptOut,
            List<Debt> debts) {
        this.progress = progress;
        this.relationships = relationships;
        this.summonOptOut = summonOptOut;
        this.linePools = linePools;
        this.respawn = respawn;
        this.plan = plan;
        this.lastGiftTicks = lastGiftTicks;
        this.blackBook = blackBook;
        this.npcLanguage = npcLanguage;
        this.profanity = profanity;
        this.insultsOptOut = insultsOptOut;
        this.debts = debts;
    }

    /** Loads the story of this server, or creates a fresh one the first time. */
    public static StoryData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /**
     * The world's personality, derived from the world seed. It is never saved: the same seed always rolls the
     * same personality, so it is the same after every restart. Cheap enough to rebuild on demand.
     */
    public static Personality personality(MinecraftServer server) {
        return Personality.rolled(new Random(server.overworld().getSeed()));
    }

    // Mixed into the world seed, so the plan's roll is not the same draw as the personality's.
    private static final long PLAN_SEED_SALT = 0x9E3779B97F4A7C15L;

    /** The seed his plan rolls from: the world seed mixed with a constant. The same world always rolls the same scheme. */
    public static long planSeed(MinecraftServer server) {
        return server.overworld().getSeed() ^ PLAN_SEED_SALT;
    }

    public StoryProgress progress() {
        return progress;
    }

    public Relationships relationships() {
        return relationships;
    }

    public void setProgress(StoryProgress progress) {
        this.progress = progress;
        setDirty();
    }

    public void setRelationships(Relationships relationships) {
        this.relationships = relationships;
        setDirty();
    }

    /** The saved line pools, one per key. Read-only: change them with {@link #setLinePools}. */
    public Map<LineKey, List<String>> linePools() {
        return linePools;
    }

    /** Replaces every saved line pool with an immutable copy, so later changes to the caller's map do not reach it. */
    public void setLinePools(Map<LineKey, List<String>> pools) {
        linePools = Map.copyOf(pools);
        setDirty();
    }

    /** Whether this player has turned summons off. */
    public boolean isOptedOut(UUID player) {
        return summonOptOut.contains(player);
    }

    /** Turns this player's summons off or on. Replaces the set, so the saved value is never edited in place. */
    public void setOptedOut(UUID player, boolean optedOut) {
        // Copy, change the copy, then swap it in: the old set stays exactly as it was.
        Set<UUID> updated = new HashSet<>(summonOptOut);
        if (optedOut) {
            updated.add(player);
        } else {
            updated.remove(player);
        }
        summonOptOut = Set.copyOf(updated);
        setDirty();
    }

    /** Whether this player asked him not to insult them. */
    public boolean isInsultsOptedOut(UUID player) {
        return insultsOptOut.contains(player);
    }

    /** Turns this player's insults off or on. Replaces the set, so the saved value is never edited in place. */
    public void setInsultsOptedOut(UUID player, boolean optedOut) {
        Set<UUID> updated = new HashSet<>(insultsOptOut);
        if (optedOut) {
            updated.add(player);
        } else {
            updated.remove(player);
        }
        insultsOptOut = Set.copyOf(updated);
        setDirty();
    }

    /** Every debt he is owed, paid off or not. Read-only: change them with {@link #setDebts}. */
    public List<Debt> debts() {
        return debts;
    }

    /**
     * The requests really still open, one line each: the owed count is read from the debts themselves, so a paid or
     * failed request is never listed. The stored {@code pending} list is only what the backend last sent.
     */
    public List<String> openRequests(NpcLanguage language) {
        return debts.stream()
                .filter(debt -> debt.paid() < debt.owed())
                .map(debt -> "%s: %d/%d %s"
                        .formatted(debt.debtorName(), debt.paid(), debt.owed(), DebtReceipt.words(language, debt.item())))
                .toList();
    }

    /** Whether a debt of this player ran out in war and is still unpaid: the soldiers take them for an enemy. */
    public boolean isDefaulter(UUID player) {
        return debts.stream().anyMatch(debt -> debt.debtor().equals(player) && debt.defaulted());
    }

    /** The first debt this player still owes him, empty when they owe nothing. */
    public Optional<Debt> openDebtOf(UUID player) {
        return debts.stream().filter(debt -> debt.debtor().equals(player) && debt.open()).findFirst();
    }

    /** The oldest open request this player still owes him of this item, empty when they owe none of it. */
    public Optional<Debt> openDebtOf(UUID player, String item) {
        return debts.stream()
                .filter(debt -> debt.debtor().equals(player) && debt.item().equals(item) && debt.open())
                .findFirst();
    }

    /** Replaces every debt with this list, so the saved value is never edited in place. */
    public void setDebts(List<Debt> updated) {
        debts = List.copyOf(updated);
        setDirty();
    }

    /** The game time of this player's last accepted pie, empty when they never gave one. */
    public OptionalLong lastGiftTick(UUID player) {
        Long tick = lastGiftTicks.get(player);
        return tick == null ? OptionalLong.empty() : OptionalLong.of(tick);
    }

    /** Saves the game time of this player's accepted pie. Replaces the map, so the saved value is never edited in place. */
    public void recordGift(UUID player, long tick) {
        Map<UUID, Long> updated = new HashMap<>(lastGiftTicks);
        updated.put(player, tick);
        lastGiftTicks = Map.copyOf(updated);
        setDirty();
    }

    /** The notes of his black book, empty until someone is written about. */
    public List<BookEntry> blackBook() {
        return blackBook;
    }

    /** Replaces the whole black book. The backend sends every note each time, so the old ones are dropped. */
    public void setBlackBook(List<BookEntry> entries) {
        blackBook = List.copyOf(entries);
        setDirty();
    }

    /** The entries of his Emperor's Diary, empty until a day is written. */
    public List<DiaryEntry> diary() {
        return diary;
    }

    /** Replaces the whole diary. The backend sends every entry each time, so the old ones are dropped. */
    public void setDiary(List<DiaryEntry> entries) {
        diary = List.copyOf(entries);
        setDirty();
    }

    /** The language this world's NPC speaks, empty until the world has its settings. */
    public Optional<NpcLanguage> npcLanguage() {
        return npcLanguage;
    }

    /** The profanity level of this world, empty until the world has its settings. */
    public Optional<Profanity> profanity() {
        return profanity;
    }

    /** Saves both settings of this world. */
    public void setSettings(NpcLanguage language, Profanity level) {
        npcLanguage = Optional.of(language);
        profanity = Optional.of(level);
        setDirty();
    }

    /** Dev: sets ambition (the ratchet may keep it higher). */
    public void setAmbition(double value, Personality personality) {
        setProgress(progress.withAmbition(value, personality));
    }

    /** Dev: puts him straight in a phase, and resets the ratchet to it. */
    public void setPhase(Phase phase, Personality personality) {
        setProgress(StoryProgress.atPhase(phase, personality));
    }

    /** The player's stance on his plan. Undecided when they never answered. */
    public Stance stanceOf(UUID player) {
        return relationships.commitmentOf(player).stance();
    }

    /** Replaces the player's commitment and marks the data dirty. */
    public void setCommitment(UUID player, Commitment commitment) {
        setRelationships(relationships.withCommitment(player, commitment));
    }

    /** Dev: sets independence. */
    public void setIndependence(int value) {
        setRelationships(relationships.withIndependence(value));
    }

    /** His pending respawn, empty while he is alive. */
    public Optional<RespawnPlan> respawn() {
        return Optional.ofNullable(respawn);
    }

    /** Saves the respawn to wait for after his death. Replaces any earlier plan. */
    public void scheduleRespawn(RespawnPlan plan) {
        respawn = Objects.requireNonNull(plan, "plan");
        setDirty();
    }

    /** Forgets the pending respawn: he is back, or he already exists. */
    public void clearRespawn() {
        respawn = null;
        setDirty();
    }

    /** His plan, empty until the first village is found. */
    public Optional<Plan> plan() {
        return Optional.ofNullable(plan);
    }

    /** Saves this plan as it is given. Replaces any earlier plan. */
    public void setPlan(Plan value) {
        plan = Objects.requireNonNull(value, "plan");
        setDirty();
    }

    /** Returns the saved plan, rolling and saving it from this seed the first time only. */
    public Plan ensurePlan(long seed) {
        // Rolled once per world: after the first call the saved plan is kept, whatever the seed.
        if (plan == null) {
            setPlan(PlanRules.fresh(seed));
        }
        return plan;
    }

    /** Locks the scheme once the question was asked. A locked or missing plan is left alone, so it is saved once. */
    public void lockPlan() {
        if (plan != null && !plan.locked()) {
            setPlan(PlanRules.lock(plan));
        }
    }

    // The fields saved beside the main group, gathered for the codec.
    private record Carried(
            int meetingsSinceGossip,
            UUID lastGossipTarget,
            List<String> pending,
            int meetingsSinceRequest,
            Map<UUID, LastRequest> lastRequests,
            Map<UUID, PlayerLedger> ledgers,
            Set<UUID> returned,
            List<DiaryEntry> diary,
            Map<UUID, Faction> factions,
            Throne throne,
            List<MeetingFormat> recentFormats) {}

    private Carried carried() {
        return new Carried(
                meetingsSinceGossip, lastGossipTarget, pending, meetingsSinceRequest, lastRequests, ledgers, returned,
                diary, factions, throne, recentFormats);
    }

    private StoryData withCarried(Carried carried) {
        meetingsSinceGossip = carried.meetingsSinceGossip();
        lastGossipTarget = carried.lastGossipTarget();
        pending = List.copyOf(carried.pending());
        meetingsSinceRequest = carried.meetingsSinceRequest();
        lastRequests = Map.copyOf(carried.lastRequests());
        ledgers = Map.copyOf(carried.ledgers());
        returned = Set.copyOf(carried.returned());
        diary = List.copyOf(carried.diary());
        factions = Map.copyOf(carried.factions());
        throne = carried.throne();
        recentFormats = List.copyOf(carried.recentFormats());
        return this;
    }

    /** This player's ledger, empty until they have joined the world. */
    public Optional<PlayerLedger> ledgerOf(UUID player) {
        return Optional.ofNullable(ledgers.get(player));
    }

    /** Changes this player's ledger, starting one on the given day when they have none. Replaces the map. */
    public void updateLedger(UUID player, int today, UnaryOperator<PlayerLedger> change) {
        Map<UUID, PlayerLedger> updated = new HashMap<>(ledgers);
        updated.put(player, change.apply(updated.getOrDefault(player, PlayerLedger.firstMet(today))));
        ledgers = Map.copyOf(updated);
        setDirty();
    }

    /** Who holds the Scepter. */
    public Throne throne() {
        return throne;
    }

    /** Passes the Scepter on. */
    public void setThrone(Throne newThrone) {
        throne = newThrone;
        setDirty();
    }

    /** The side this player took; neutral until they take one. */
    public Faction factionOf(UUID player) {
        return factions.getOrDefault(player, Faction.NEUTRAL);
    }

    /**
     * The side this player is on for everyone who asks, the soldiers, his brain and the HUD alike: a side taken by an
     * act first, otherwise their stance on his plan.
     */
    public Faction standingOf(UUID player) {
        // The ruler is always Loyal: the soldiers follow him, so they must never warn or chase him.
        if (player.equals(throne.holder())) {
            return Faction.LOYAL;
        }
        return FactionRules.standing(factionOf(player), stanceOf(player));
    }

    /**
     * Puts this player on a side, and their stance follows it: a player cannot be Resistance and back his plan at
     * once. Replaces the map.
     */
    public void setFaction(UUID player, Faction faction) {
        Map<UUID, Faction> updated = new HashMap<>(factions);
        updated.put(player, faction);
        factions = Map.copyOf(updated);
        FactionRules.stanceFor(faction).ifPresent(stance -> {
            Commitment now = relationships.commitmentOf(player);
            setCommitment(player, new Commitment(stance, 0, now.answeredTick()));
        });
        setDirty();
    }

    /** Whether this player came back after a long absence and he has not yet said so. */
    public boolean isReturned(UUID player) {
        return returned.contains(player);
    }

    /** Marks this player as returned, so he remarks on it once when they are near. Replaces the set. */
    public void markReturned(UUID player) {
        Set<UUID> updated = new HashSet<>(returned);
        updated.add(player);
        returned = Set.copyOf(updated);
        setDirty();
    }

    /** Clears this player's returned mark, once he has spoken of it. */
    public void clearReturned(UUID player) {
        Set<UUID> updated = new HashSet<>(returned);
        updated.remove(player);
        returned = Set.copyOf(updated);
        setDirty();
    }

    /** Forgets every ledger, returned mark and faction: a wiped world starts with nobody counted and all neutral. */
    public void clearLedgers() {
        ledgers = Map.of();
        factions = Map.of();
        throne = Throne.machiavillager();
        returned = Set.of();
        setDirty();
    }

    /** How many summoned meetings passed since he last gossiped. */
    public int meetingsSinceGossip() {
        return meetingsSinceGossip;
    }

    /** The player he gossiped about last, empty before any gossip. */
    public Optional<UUID> lastGossipTarget() {
        return Optional.ofNullable(lastGossipTarget);
    }

    /** Counts one summoned meeting: a gossip about this player resets the count and is remembered, none adds to it. */
    public void recordMeeting(UUID gossipedAbout) {
        if (gossipedAbout == null) {
            meetingsSinceGossip++;
        } else {
            meetingsSinceGossip = 0;
            lastGossipTarget = gossipedAbout;
        }
        setDirty();
    }

    /** Forgets the gossip count and whom he gossiped about last. */
    public void clearGossip() {
        meetingsSinceGossip = 0;
        lastGossipTarget = null;
        setDirty();
    }

    /** The unfinished goals he last wrote down, one text each. Empty when he has none. */
    public List<String> pending() {
        return pending;
    }

    /** Replaces the pending goals. The backend sends the whole list each time. */
    public void setPending(List<String> texts) {
        pending = List.copyOf(texts);
        setDirty();
    }

    /** The formats of the last summoned meetings, newest last. */
    public List<MeetingFormat> recentFormats() {
        return recentFormats;
    }

    /** Remembers the format of this meeting; only the last few are kept. */
    public void recordFormat(MeetingFormat format) {
        List<MeetingFormat> next = new ArrayList<>(recentFormats);
        next.add(format);
        recentFormats = List.copyOf(next.subList(Math.max(0, next.size() - MeetingFormats.MEMORY), next.size()));
        setDirty();
    }

    /** How many summoned meetings passed since a request was asked. */
    public int meetingsSinceRequest() {
        return meetingsSinceRequest;
    }

    /** Counts one summoned meeting: one that asked a request resets the count, one that did not adds to it. */
    public void recordRequestMeeting(boolean asked) {
        meetingsSinceRequest = asked ? 0 : meetingsSinceRequest + 1;
        setDirty();
    }

    /** The mark this player's last request left, empty when he has no news to bring up. */
    public Optional<LastRequest> lastRequestOf(UUID player) {
        return Optional.ofNullable(lastRequests.get(player));
    }

    /** Marks this player's request as ended. Replaces the map, so the saved value is never edited in place. */
    public void recordLastRequest(UUID player, LastRequest last) {
        Map<UUID, LastRequest> updated = new HashMap<>(lastRequests);
        updated.put(player, last);
        lastRequests = Map.copyOf(updated);
        setDirty();
    }

    /** Clears this player's mark, once he has spoken of it. */
    public void clearLastRequest(UUID player) {
        Map<UUID, LastRequest> updated = new HashMap<>(lastRequests);
        updated.remove(player);
        lastRequests = Map.copyOf(updated);
        setDirty();
    }

    /** Forgets the request count and every request mark: a wiped world starts with no news. */
    public void clearRequestState() {
        meetingsSinceRequest = 0;
        recentFormats = List.of();
        lastRequests = Map.of();
        setDirty();
    }

    private static StoryData restore(
            double ambition,
            String phase,
            String highestPhase,
            int independence,
            Map<UUID, Integer> affinities,
            Map<UUID, Commitment> commitments,
            List<UUID> summonOptOut,
            Map<String, List<String>> linePools,
            Optional<RespawnPlan> respawn,
            Optional<Plan> plan,
            Map<UUID, Long> lastGiftTicks,
            List<BookEntry> blackBook,
            Optional<NpcLanguage> npcLanguage,
            Optional<Profanity> profanity,
            List<UUID> insultsOptOut,
            List<Debt> debts) {
        // A phase nobody knows (an edited or corrupt save) falls back instead of throwing, like the stance does.
        Phase restoredPhase = savedPhase(phase, Phase.PARTNER);
        // Say so once, so a reset save is never silent; the unknown text itself is not logged.
        if (!restoredPhase.name().equals(phase)) {
            Machiavillager.LOGGER.warn("Saved story phase is unknown, starting from {}", restoredPhase);
        }
        StoryProgress restoredProgress =
                StoryProgress.restored(ambition, restoredPhase, savedPhase(highestPhase, restoredPhase));
        return new StoryData(
                restoredProgress,
                Relationships.restored(affinities, commitments, independence),
                Set.copyOf(summonOptOut),
                parsePools(linePools),
                respawn.orElse(null),
                plan.orElse(null),
                Map.copyOf(lastGiftTicks),
                List.copyOf(blackBook),
                npcLanguage,
                profanity,
                Set.copyOf(insultsOptOut),
                List.copyOf(debts));
    }

    static Phase savedPhase(String saved, Phase fallback) {
        for (Phase phase : Phase.values()) {
            if (phase.name().equals(saved)) {
                return phase;
            }
        }
        return fallback;
    }

    // Validated by the domain: unknown ids and invalid lines are dropped, so an edited save cannot break the bank.
    private static Map<LineKey, List<String>> parsePools(Map<String, List<String>> saved) {
        return SavedLinePools.parse(saved);
    }

    // The codec stores the pools under their text ids, such as "hint:seeds:bored".
    private static Map<String, List<String>> idKeyed(Map<LineKey, List<String>> pools) {
        Map<String, List<String>> byId = new HashMap<>();
        pools.forEach((key, lines) -> byId.put(key.id(), lines));
        return byId;
    }
}
