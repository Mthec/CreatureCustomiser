package com.wurmonline.server.behaviours;

import com.wurmonline.server.Server;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import com.wurmonline.server.tutorial.MissionTriggers;
import mod.wurmunlimited.npcs.CanGive;
import mod.wurmunlimited.npcs.IsApplicableCreature;
import org.gotti.wurmunlimited.modsupport.actions.*;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CustomiserPlayerGiveAction implements ModAction, ActionPerformer, BehaviourProvider {
    private static final int actionTime = 30;
    private static final Map<IsApplicableCreature, CanGive> listeners = new HashMap<>();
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

    public static void register(IsApplicableCreature isApplicable, CanGive canGive) {
        listeners.put(isApplicable, canGive);
        if (instance == null) {
            instance = new CustomiserPlayerGiveAction();
            ModActions.registerAction(instance);
        }
    }

    public static Object alterBehavioursFor(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        Item item = (Item)args[1];
        Creature target = (Creature)args[2];
        //noinspection unchecked
        List<ActionEntry> entries = (List<ActionEntry>)method.invoke(o, args);

        if (listeners.keySet().stream().anyMatch(it -> it.isApplicableCreature(target))) {
            entries.removeIf(it -> it.getNumber() == Actions.GIVE && MissionTriggers.getMissionTriggersWith(item.getTemplateId(), Actions.GIVE, target.getWurmId()).length == 0);
        }

        return entries;
    }

    private boolean shouldGive(Creature performer, Item source, Creature target) {
        for (Map.Entry<IsApplicableCreature, CanGive> entry : listeners.entrySet()) {
            if (entry.getKey().isApplicableCreature(target) && entry.getValue().canGive(performer, source, target)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public List<ActionEntry> getBehavioursFor(Creature performer, Item subject, Creature target) {
        if (shouldGive(performer, subject, target) && subject.getOwnerId() == performer.getWurmId()) {
            return giveEntry;
        }

        return empty;
    }

    @Override
    public boolean action(Action action, Creature performer, Item source, Creature target, short num, float counter) {
        if (num == actionId && shouldGive(performer, source, target) && !source.deleted && !source.isNoDrop() && source.getOwnerId() == performer.getWurmId()) {
            if (counter == 1) {
                action.setTimeLeft(actionTime);
                performer.getCommunicator().sendNormalServerMessage("You start to give " + source.getNameWithGenus() + " to " + target.getName() + ".");
                Server.getInstance().broadCastAction(performer.getNameWithGenus() + " starts to give " + source.getNameWithGenus() + " to " + target.getName() + ".", performer, 5);
                performer.sendActionControl("Giving to " + target.getName(), true, actionTime);
            } else if (counter * 10 > actionTime) {
                MissionTriggers.activateTriggers(performer, source, num, target.getWurmId(), action.currentSecond());
                source.putInVoid();
                target.getInventory().insertItem(source, true);
                source.setLastOwnerId(target.getWurmId());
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
