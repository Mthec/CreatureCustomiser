package mod.wurmunlimited.npcs;


import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import org.jetbrains.annotations.NotNull;

public interface CanGive {
    default boolean isWearable(Item item) {
        return item.isArmour() || item.isWeapon() || item.isShield();
    }

    boolean canGive(@NotNull Creature performer, @NotNull Item source, @NotNull Creature target);
}
