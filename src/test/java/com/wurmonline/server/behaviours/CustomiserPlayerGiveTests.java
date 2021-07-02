package com.wurmonline.server.behaviours;

import com.wurmonline.server.Constants;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import com.wurmonline.server.items.Item;
import com.wurmonline.server.items.ItemList;
import com.wurmonline.server.players.Player;
import mod.wurmunlimited.WurmObjectsFactory;
import mod.wurmunlimited.npcs.CanGive;
import mod.wurmunlimited.npcs.FaceSetter;
import mod.wurmunlimited.npcs.IsApplicableCreature;
import mod.wurmunlimited.npcs.ModelSetter;
import org.gotti.wurmunlimited.modloader.ReflectionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static mod.wurmunlimited.Assert.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

public class CustomiserPlayerGiveTests {
    private static final int actionTime = 30;
    private static final String dbName = "db.db";
    private WurmObjectsFactory factory;
    private static CustomiserPlayerGiveAction give = null;
    private Player player;
    private Creature creature;
    private Item item;

    @BeforeEach
    void setUp() throws Exception {
        Constants.dbHost = ".";
        File file = new File("./sqlite/" + dbName);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }

        ReflectionUtil.<List<FaceSetter>>getPrivateField(null, FaceSetter.class.getDeclaredField("faceSetters")).clear();
        ReflectionUtil.<List<ModelSetter>>getPrivateField(null, ModelSetter.class.getDeclaredField("modelSetters")).clear();

        factory = new WurmObjectsFactory();

        ReflectionUtil.<Map<IsApplicableCreature, CanGive>>getPrivateField(null, CustomiserPlayerGiveAction.class.getDeclaredField("listeners")).clear();
        CustomiserPlayerGiveAction.register(Creature::isHuman, new CanGive() {
            @Override
            public boolean canGive(Creature performer, Item source, Creature target) {
                return performer.getPower() < 2 && isWearable(source);
            }
        });
        if (give == null) {
            give = ReflectionUtil.getPrivateField(null, CustomiserPlayerGiveAction.class.getDeclaredField("instance"));
        }

        new FaceSetter(Creature::isHuman, dbName);
        new ModelSetter(Creature::isHuman, dbName);

        player = factory.createNewPlayer();
        creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
        item = factory.createNewItem(ItemList.plateJacket);
        player.getInventory().insertItem(item);
    }

    // getBehavioursFor

    private boolean isBehaviour(List<ActionEntry> entries) {
        return !entries.isEmpty() && entries.get(0).getActionString().equals("Give");
    }

    private boolean isEmpty(List<ActionEntry> entries) {
        return entries.isEmpty();
    }

    @Test
    public void testGetBehavioursForArmour() {
        Item item = factory.createNewItem(ItemList.plateJacket);
        player.getInventory().insertItem(item);
        assertTrue(isBehaviour(give.getBehavioursFor(player, item, creature)));
    }

    @Test
    public void testGetBehavioursForWeapon() {
        Item item = factory.createNewItem(ItemList.swordLong);
        player.getInventory().insertItem(item);
        assertTrue(isBehaviour(give.getBehavioursFor(player, item, creature)));
    }

    @Test
    public void testGetBehavioursForShield() {
        Item item = factory.createNewItem(ItemList.shieldLargeMetal);
        player.getInventory().insertItem(item);
        assertTrue(isBehaviour(give.getBehavioursFor(player, item, creature)));
    }

    @Test
    public void testGetBehavioursForNotGM() throws IOException {
        Player gm = factory.createNewPlayer();
        gm.getInventory().insertItem(item);
        gm.setPower((byte)1);
        assertTrue(isBehaviour(give.getBehavioursFor(gm, item, creature)));
        gm.setPower((byte)2);
        assertTrue(isEmpty(give.getBehavioursFor(gm, item, creature)));
    }

    @Test
    public void testGetBehavioursForNotBanker() {
        assertTrue(isEmpty(give.getBehavioursFor(player, item, factory.createNewCreature())));
    }

    @Test
    public void testGetBehavioursForNotWearable() {
        Item item = factory.createNewItem(ItemList.carrot);
        assertTrue(isEmpty(give.getBehavioursFor(player, item, creature)));
    }

    @Test
    public void testGetBehavioursForNotOwned() {
        player.dropItem(item);
        assertTrue(isEmpty(give.getBehavioursFor(player, item, creature)));
    }

    @Test
    public void testGetBehavioursForIsNotApplicable() {
        assertTrue(isEmpty(give.getBehavioursFor(player, item, factory.createNewCreature())));
    }

    // action

    @Test
    public void testAction() {
        Action action = mock(Action.class);
        assertFalse(give.action(action, player, item, creature, give.getActionId(), 1));
        verify(action, times(1)).setTimeLeft(actionTime);
        assertThat(player, receivedMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), times(1)).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);
    }

    @Test
    public void testActionTimePasses() {
        Action action = mock(Action.class);
        assertFalse(give.action(action, player, item, creature, give.getActionId(), 2));
        verify(action, never()).setTimeLeft(actionTime);
        assertThat(player, didNotReceiveMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), never()).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);
    }

    @Test
    public void testActionTimeElapsed() {
        Action action = mock(Action.class);
        assertTrue(give.action(action, player, item, creature, give.getActionId(), (actionTime +  1) / 10f));
        verify(action, never()).setTimeLeft(actionTime);
        assertThat(player, didNotReceiveMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), never()).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);

        assertFalse(player.getInventory().getItems().contains(item));
        assertFalse(creature.getInventory().getItems().contains(item));
        assertThat(creature, isWearing(item));
    }

    @Test
    public void testActionItemWasDeleted() {
        Action action = mock(Action.class);
        item.deleted = true;
        assertTrue(give.action(action, player, item, creature, give.getActionId(), (actionTime + 1) / 10f));
        verify(action, never()).setTimeLeft(actionTime);
        assertThat(player, didNotReceiveMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), never()).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);

        assertFalse(creature.getInventory().getItems().contains(item));
        assertThat(creature, isNotWearing(item));
    }

    @Test
    public void testActionItemIsNoDrop() {
        Action action = mock(Action.class);
        item.setIsNoDrop(true);
        assertTrue(give.action(action, player, item, creature, give.getActionId(), (actionTime + 1) / 10f));
        verify(action, never()).setTimeLeft(actionTime);
        assertThat(player, didNotReceiveMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), never()).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);

        assertTrue(player.getInventory().getItems().contains(item));
        assertFalse(creature.getInventory().getItems().contains(item));
        assertThat(creature, isNotWearing(item));
    }

    @Test
    public void testActionItemNotOwned() {
        Action action = mock(Action.class);
        player.dropItem(item);
        assertTrue(give.action(action, player, item, creature, give.getActionId(), (actionTime + 1) / 10f));
        verify(action, never()).setTimeLeft(actionTime);
        assertThat(player, didNotReceiveMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), never()).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);

        assertFalse(player.getInventory().getItems().contains(item));
        assertFalse(creature.getInventory().getItems().contains(item));
        assertThat(creature, isNotWearing(item));
    }

    @Test
    public void testActionWrongActionId() {
        Action action = mock(Action.class);
        assertTrue(give.action(action, player, item, creature, (short)(give.getActionId() + 1), (actionTime + 1) / 10f));
        verify(action, never()).setTimeLeft(actionTime);
        assertThat(player, didNotReceiveMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), never()).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);

        assertTrue(player.getInventory().getItems().contains(item));
        assertFalse(creature.getInventory().getItems().contains(item));
        assertThat(creature, isNotWearing(item));
    }

    @Test
    public void testCustomCanGive() throws NoSuchFieldException, IllegalAccessException {
        ReflectionUtil.<Map<IsApplicableCreature, CanGive>>getPrivateField(null, CustomiserPlayerGiveAction.class.getDeclaredField("listeners")).clear();
        assert item.isArmour();
        CustomiserPlayerGiveAction.register(Creature::isHuman, (performer, source, target) -> false);
        Action action = mock(Action.class);
        assertTrue(give.action(action, player, item, creature, give.getActionId(), (actionTime + 1) / 10f));
        verify(action, never()).setTimeLeft(actionTime);
        assertThat(player, didNotReceiveMessageContaining("start to give " + item.getNameWithGenus()));
        verify(player.getCurrentTile(), never()).sendActionControl(player, "Giving to " + creature.getName(), true, actionTime);

        assertTrue(player.getInventory().getItems().contains(item));
        assertFalse(creature.getInventory().getItems().contains(item));
        assertThat(creature, isNotWearing(item));
    }

    @Test
    public void testCustomCanGiveNotWearable() throws NoSuchFieldException, IllegalAccessException {
        ReflectionUtil.<Map<IsApplicableCreature, CanGive>>getPrivateField(null, CustomiserPlayerGiveAction.class.getDeclaredField("listeners")).clear();
        item = factory.createNewItem(ItemList.mead);
        player.getInventory().insertItem(item);
        assert !item.isArmour();
        CustomiserPlayerGiveAction.register(Creature::isHuman, (performer, source, target) -> true);
        Action action = mock(Action.class);
        assertTrue(give.action(action, player, item, creature, give.getActionId(), (actionTime + 1) / 10f));

        assertFalse(player.getInventory().getItems().contains(item));
        assertTrue(creature.getInventory().getItems().contains(item));
        assertThat(creature, isNotWearing(item));
    }
}
