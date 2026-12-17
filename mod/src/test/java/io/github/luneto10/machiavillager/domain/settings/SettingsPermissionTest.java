package io.github.luneto10.machiavillager.domain.settings;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SettingsPermissionTest {

    @Test
    void operatorMayEdit() {
        assertTrue(SettingsPermission.canEdit(true, false));
    }

    @Test
    void singleplayerOwnerMayEdit() {
        assertTrue(SettingsPermission.canEdit(false, true));
    }

    @Test
    void playerWithoutOperatorOrOwnershipMayNotEdit() {
        assertFalse(SettingsPermission.canEdit(false, false));
    }
}
