package io.github.luneto10.machiavillager.minecraft.debt;

import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import java.util.Optional;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The vanilla item each debt item stands for. Server side only. */
public final class DebtItems {
    private DebtItems() {}

    /** The vanilla item a request for this debt item is paid in. */
    public static Item vanillaOf(DebtItem item) {
        return switch (item) {
            case EMERALD -> Items.EMERALD;
            case BREAD -> Items.BREAD;
            case WHEAT -> Items.WHEAT;
            case IRON_INGOT -> Items.IRON_INGOT;
            case GOLD_INGOT -> Items.GOLD_INGOT;
            case COAL -> Items.COAL;
            case DIAMOND -> Items.DIAMOND;
            case COOKED_BEEF -> Items.COOKED_BEEF;
        };
    }

    /** The debt item a vanilla item pays for; empty for any item he does not ask for. */
    public static Optional<DebtItem> of(Item item) {
        for (DebtItem debtItem : DebtItem.values()) {
            if (vanillaOf(debtItem) == item) {
                return Optional.of(debtItem);
            }
        }
        return Optional.empty();
    }
}
