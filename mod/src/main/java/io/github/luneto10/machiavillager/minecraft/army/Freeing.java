package io.github.luneto10.machiavillager.minecraft.army;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;

/** The counter-play to conscription: a golden apple turns a soldier back into a villager. Server thread only. */
public final class Freeing {
    private static final Phrase FREED =
            new Phrase("[Resistance] %s freed %s from the army.", "[Resistência] %s libertou %s do exército.");
    private static final Phrase YOUR_SIDE = new Phrase(
            "[Empire] You are in the Resistance now: soldiers will warn you off, and in war chase you.",
            "[Império] Agora você é da resistência: os soldados vão mandar você se afastar e, na guerra, perseguir.");
    private static final Phrase OWN_ARMY = new Phrase(
            "[Empire] This is your own army while you hold the Scepter.",
            "[Império] Este é o seu próprio exército enquanto você segura o Cetro.");
    private static final Phrase A_SOLDIER = new Phrase("a soldier", "um soldado");

    private Freeing() {}

    /** Frees the soldier with the apple in the player's hand, unless the player is the ruler. */
    static void free(ServerLevel level, ServerPlayer player, SoldierEntity soldier, ItemStack apple) {
        MinecraftServer server = level.getServer();
        StoryData data = StoryData.get(server);
        if (data.throne().heldByPlayer() && data.throne().holder().equals(player.getUUID())) {
            tell(server, player, OWN_ARMY, ChatFormatting.YELLOW);
            return;
        }
        apple.consume(1, player);

        String name = soldier.getCustomName() != null
                ? soldier.getCustomName().getString()
                : A_SOLDIER.in(language(server));
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.CONVERSION);
        villager.snapTo(soldier.getX(), soldier.getY(), soldier.getZ(), soldier.getYRot(), soldier.getXRot());
        villager.setCustomName(soldier.getCustomName());
        villager.setCustomNameVisible(soldier.getCustomName() != null);
        soldier.discard();
        level.addFreshEntity(villager);
        level.sendParticles(
                ParticleTypes.HEART, villager.getX(), villager.getY() + 2, villager.getZ(), 8, 0.4, 0.3, 0.4, 0);

        for (ServerPlayer each : server.getPlayerList().getPlayers()) {
            tell(server, each, new Phrase(
                    FREED.english().formatted(player.getPlainTextName(), name),
                    FREED.portuguese().formatted(player.getPlainTextName(), name)), ChatFormatting.GREEN);
        }
        if (data.standingOf(player.getUUID()) != Faction.RESISTANCE) {
            data.setFaction(player.getUUID(), Faction.RESISTANCE);
            tell(server, player, YOUR_SIDE, ChatFormatting.GOLD);
        }
    }

    private static NpcLanguage language(MinecraftServer server) {
        return StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
    }

    private static void tell(MinecraftServer server, ServerPlayer player, Phrase text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(text.in(language(server))).withStyle(color));
    }
}
