package mod.wurmunlimited.npcs;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import org.jetbrains.annotations.NotNull;

public class CanGiveRemoveGMAndWearable implements CanGive, CanRemove {
    private boolean isGM(Creature performer) {
        return performer.getPower() >= 2;
    }

    @Override
    public boolean canGive(@NotNull Creature performer, @NotNull Item item, @NotNull Creature target) {
        return isGM(performer) && isWearable(item);
    }

    @Override
    public boolean canRemoveFrom(@NotNull Creature performer, @NotNull Creature target) {
        return isGM(performer) && isWearingItems(target);
    }

    @Override
    public boolean canRemove(@NotNull Creature performer, @NotNull Item item, @NotNull Creature target) {
        return canGive(performer, item, target);
    }
}
