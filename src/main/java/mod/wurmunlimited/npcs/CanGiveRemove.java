package mod.wurmunlimited.npcs;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;

import java.util.Arrays;

public interface CanGiveRemove {
    default boolean isWearable(Item item) {
        return item.isArmour() || item.isWeapon() || item.isShield();
    }

    default boolean isWearingItems(Creature target) {
        return Arrays.stream(target.getBody().getSpaces()).anyMatch(it -> it != null && it.getItems().stream().anyMatch(this::isWearable));
    }
}
