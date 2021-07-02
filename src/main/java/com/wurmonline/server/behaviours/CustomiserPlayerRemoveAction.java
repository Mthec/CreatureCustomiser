package com.wurmonline.server.behaviours;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import com.wurmonline.server.questions.RemoveGivenItemsQuestion;
import com.wurmonline.server.tutorial.MissionTriggers;
import mod.wurmunlimited.npcs.CanRemove;
import mod.wurmunlimited.npcs.IsApplicableCreature;
import org.gotti.wurmunlimited.modsupport.actions.*;

import java.util.*;

public class CustomiserPlayerRemoveAction implements ModAction, ActionPerformer, BehaviourProvider {
    private static final Map<IsApplicableCreature, CanRemove> listeners = new HashMap<>();
    private static CustomiserPlayerRemoveAction instance = null;
    private final short actionId;
    private final List<ActionEntry> giveEntry;
    private final List<ActionEntry> empty = Collections.emptyList();

    private CustomiserPlayerRemoveAction() {
        actionId = (short)ModActions.getNextActionId();
        ActionEntry actionEntry = new ActionEntryBuilder(actionId, "Remove item", "removing").build();
        ModActions.registerAction(actionEntry);
        giveEntry = Collections.singletonList(actionEntry);
    }

    public static void register(IsApplicableCreature isApplicable, CanRemove canRemove) {
        listeners.put(isApplicable, canRemove);
        if (instance == null) {
            instance = new CustomiserPlayerRemoveAction();
            ModActions.registerAction(instance);
        }
    }

    private boolean canRemove(Creature performer, Creature target) {
        for (Map.Entry<IsApplicableCreature, CanRemove> entry : listeners.entrySet()) {
            if (entry.getKey().isApplicableCreature(target) && entry.getValue().canRemoveFrom(performer, target)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public List<ActionEntry> getBehavioursFor(Creature performer, Creature target) {
        if (canRemove(performer, target)) {
            return giveEntry;
        }

        return empty;
    }

    @Override
    public List<ActionEntry> getBehavioursFor(Creature performer, Item subject, Creature target) {
        return getBehavioursFor(performer, target);
    }

    @Override
    public boolean action(Action action, Creature performer, Creature target, short num, float counter) {
        if (num == actionId) {
            List<Item> removable = new ArrayList<>();
            for (Item item : target.getBody().getAllItems()) {
                for (Map.Entry<IsApplicableCreature, CanRemove> entry : listeners.entrySet()) {
                    if (entry.getKey().isApplicableCreature(target) && entry.getValue().canRemove(performer, item, target)) {
                        if (MissionTriggers.getMissionTriggersWith(item.getTemplateId(), Actions.GIVE, target.getWurmId()).length > 0) {
                            performer.getCommunicator().sendNormalServerMessage("You cannot remove the " + item.getName() + " as it would affect a mission.");
                        } else {
                            removable.add(item);
                        }
                    }
                }
            }

            if (removable.isEmpty()) {
                performer.getCommunicator().sendNormalServerMessage(target.getName() + " does not have any items you can remove.");
            } else {
                new RemoveGivenItemsQuestion(performer, target, removable).sendQuestion();
            }
        }

        return true;
    }

    @Override
    public boolean action(Action action, Creature performer, Item source, Creature target, short num, float counter) {
        return action(action, performer, target, num, counter);
    }

    @Override
    public short getActionId() {
        return actionId;
    }
}
