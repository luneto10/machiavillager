package io.github.luneto10.machiavillager.domain.perception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class PerceptionKindsTest {

    @Test
    void oreParse_readsTheLowercaseName() {
        assertEquals(Optional.of(OreKind.DIAMOND), OreKind.parse("diamond"));
    }

    @Test
    void oreParse_refusesUnknownAndCapitalisedNames() {
        assertEquals(Optional.empty(), OreKind.parse("netherite"));
        assertEquals(Optional.empty(), OreKind.parse("Diamond"));
    }

    @Test
    void oreParse_refusesAMissingName() {
        assertEquals(Optional.empty(), OreKind.parse(null));
    }

    @Test
    void structureParse_readsTheAllowedNames() {
        assertEquals(Optional.empty(), StructureKind.parse("stronghold"));
        assertEquals(Optional.of(StructureKind.MONUMENT), StructureKind.parse("monument"));
        assertEquals(Optional.of(StructureKind.MANSION), StructureKind.parse("mansion"));
    }

    @Test
    void structureParse_readsTheNetherFortressAndBastion() {
        assertEquals(Optional.of(StructureKind.FORTRESS), StructureKind.parse("fortress"));
        assertEquals(Optional.of(StructureKind.BASTION), StructureKind.parse("bastion"));
    }

    @Test
    void queryKind_needsANameOnlyForStructureOreAndRecipe() {
        assertTrue(QueryKind.STRUCTURE.needsArg());
        assertTrue(QueryKind.ORE.needsArg());
        assertTrue(QueryKind.RECIPE.needsArg());
        assertFalse(QueryKind.VILLAGE.needsArg());
        assertFalse(QueryKind.NEARBY.needsArg());
    }

    @Test
    void queryKind_playerNeedsAUuidAndWorldNeedsNone() {
        assertTrue(QueryKind.PLAYER.needsArg());
        assertFalse(QueryKind.WORLD.needsArg());
    }
}
