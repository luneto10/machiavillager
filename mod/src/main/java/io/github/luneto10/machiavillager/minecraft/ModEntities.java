package io.github.luneto10.machiavillager.minecraft;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.minecraft.army.SoldierEntity;
import io.github.luneto10.machiavillager.minecraft.informant.InformantEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
    private static final ResourceKey<EntityType<?>> MACHIAVILLAGER_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "machiavillager"));

    public static final EntityType<MachiavillagerEntity> MACHIAVILLAGER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            MACHIAVILLAGER_KEY,
            EntityType.Builder.of(MachiavillagerEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f)
                    .build(MACHIAVILLAGER_KEY));

    private static final ResourceKey<EntityType<?>> SOLDIER_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "soldier"));

    public static final EntityType<SoldierEntity> SOLDIER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            SOLDIER_KEY,
            EntityType.Builder.of(SoldierEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .build(SOLDIER_KEY));

    private static final ResourceKey<EntityType<?>> INFORMANT_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "informant"));

    // Never saved: a visit ends with the server.
    public static final EntityType<InformantEntity> INFORMANT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            INFORMANT_KEY,
            EntityType.Builder.of(InformantEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f)
                    .noSave()
                    .build(INFORMANT_KEY));

    private ModEntities() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(MACHIAVILLAGER, MachiavillagerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SOLDIER, SoldierEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(INFORMANT, InformantEntity.createAttributes());
    }
}
