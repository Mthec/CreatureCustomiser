package mod.wurmunlimited.npcs;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import org.jetbrains.annotations.NotNull;

public interface CanGive extends CanGiveRemove {
    boolean canGive(@NotNull Creature performer, @NotNull Item item, @NotNull Creature target);
}
