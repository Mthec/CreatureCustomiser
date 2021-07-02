package mod.wurmunlimited.npcs;

import com.wurmonline.server.creatures.Creature;

public interface WearItems extends IsApplicableCreature {
    void beforeWearing(Creature creature);

    void afterWearing(Creature creature);
}
