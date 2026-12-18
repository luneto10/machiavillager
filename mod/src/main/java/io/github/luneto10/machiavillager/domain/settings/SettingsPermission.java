package io.github.luneto10.machiavillager.domain.settings;

/** Who may change the NPC settings: operators, and the owner of a singleplayer world. Pure, so the rule is tested alone. */
public final class SettingsPermission {

    private SettingsPermission() {}

    public static boolean canEdit(boolean isOperator, boolean isSingleplayerOwner) {
        return isOperator || isSingleplayerOwner;
    }
}
