package com.wurmonline.server.behaviours;

import com.wurmonline.server.Server;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import com.wurmonline.server.tutorial.MissionTriggers;
import mod.wurmunlimited.npcs.ModelSetter;
import org.gotti.wurmunlimited.modsupport.actions.*;

import java.util.Collections;
import java.util.List;

public class CustomiserPlayerGiveAction implements ModAction, ActionPerformer, BehaviourProvider {
    private static final int actionTime = 70;
    private static CustomiserPlayerGiveAction instance = null;
    private final short actionId;
    private final List<ActionEntry> giveEntry;
    private final List<ActionEntry> empty = Collections.emptyList();

    private CustomiserPlayerGiveAction() {
        actionId = (short)ModActions.getNextActionId();
        ActionEntry actionEntry = new ActionEntryBuilder(actionId, "Give", "giving").build();
        ModActions.registerAction(actionEntry);
        giveEntry = Collections.singletonList(actionEntry);
    }

    public static void register() {
        if (instance == null) {
            instance = new CustomiserPlayerGiveAction();
            ModActions.registerAction(instance);
        }
    }

    private boolean wearable(Item item) {
        return item.isArmour() || item.isWeapon() || item.isShield();
    }

    @Override
    public List<ActionEntry> getBehavioursFor(Creature performer, Item subject, Creature target) {
        if (performer.getPower() < 2 && ModelSetter.isApplicable(target) && wearable(subject) && subject.getOwnerId() == performer.getWurmId()) {
            return giveEntry;
        }

        return empty;
    }

    @Override
    public boolean action(Action action, Creature performer, Item source, Creature target, short num, float counter) {
        if (num == actionId && performer.getPower() < 2 && ModelSetter.isApplicable(target) && !source.deleted && !source.isNoDrop() && wearable(source) && source.getOwnerId() == performer.getWurmId()) {
            if (counter == 1) {
                action.setTimeLeft(actionTime);
                performer.getCommunicator().sendNormalServerMessage("You start to give " + source.getNameWithGenus() + " to " + target.getName() + ".  You cannot get it back!");
                Server.getInstance().broadCastAction(performer.getNameWithGenus() + " starts to give " + source.getNameWithGenus() + " to " + target.getName() + ".", performer, 5);
                performer.sendActionControl("Giving to " + target.getName(), true, actionTime);
            } else if (counter * 10 > actionTime) {
                MissionTriggers.activateTriggers(performer, source, num, target.getWurmId(), action.currentSecond());
                source.putInVoid();
                target.getInventory().insertItem(source, true);
                if (target.isHuman() || target.getModelName().contains("humanoid")) {
                    target.wearItems();
                }

                return true;
            }

            return false;
        }

        return true;
    }

    @Override
    public short getActionId() {
        return actionId;
    }
}
