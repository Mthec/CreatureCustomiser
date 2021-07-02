package mod.wurmunlimited.npcs;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import org.jetbrains.annotations.NotNull;

public interface CanRemove extends CanGiveRemove {
    boolean canRemoveFrom(@NotNull Creature performer, @NotNull Creature target);

    boolean canRemove(@NotNull Creature performer, @NotNull Item item, @NotNull Creature target);
}
