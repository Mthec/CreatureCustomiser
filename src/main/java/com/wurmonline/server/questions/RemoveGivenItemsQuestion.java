package com.wurmonline.server.questions;

import com.wurmonline.server.Server;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.Item;
import mod.wurmunlimited.bml.BMLBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

public class RemoveGivenItemsQuestion extends Question {
    private final Creature creature;
    private final List<Item> removableItems;

    public RemoveGivenItemsQuestion(Creature responder, Creature target, List<Item> removableItems) {
        super(responder, "Remove Given Items", "", MANAGETRADER, target.getWurmId());
        this.creature = target;
        this.removableItems = removableItems;
    }

    protected boolean wasConfirmed() {
        String val = getAnswer().getProperty("confirm");
        return val != null && val.equals("true");
    }

    @Override
    public void answer(Properties answers) {
        setAnswer(answers);
        Creature responder = getResponder();

        if (wasConfirmed()) {
            List<Item> toRemove = new ArrayList<>();
            for (Map.Entry<Object, Object> option : answers.entrySet()) {
                String key = (String)option.getKey();
                if (key.startsWith("i") && !key.equals("id") && option.getValue().equals("true")) {
                    try {
                        int index = Integer.parseInt(key.substring(1));

                        if (index >= 0 && index < removableItems.size()) {
                            toRemove.add(removableItems.get(index));
                        }
                    } catch (NumberFormatException e) {
                        logger.warning("Invalid answer found - " + key + ", ignoring.");
                    }
                }
            }

            if (!toRemove.isEmpty()) {
                Item inventory = responder.getInventory();
                if (responder.getPower() <= 0 && toRemove.size() + inventory.getNumItemsNotCoins() > 99) {
                    responder.getCommunicator().sendNormalServerMessage("You would not be able to carry all of those items.");
                    return;
                }

                for (Item item : toRemove) {
                    if (!responder.getInventory().testInsertItem(item)) {
                        responder.getCommunicator().sendNormalServerMessage("You cannot take the " + item.getName() + ".");
                        continue;
                    }

                    item.putInVoid();
                    responder.getInventory().insertItem(item);
                }

                if (creature.isHuman() || creature.getModelName().contains("humanoid")) {
                    creature.wearItems();
                }

                responder.getCommunicator().sendNormalServerMessage("You remove some items from " + creature.getName() + ".");
                Server.getInstance().broadCastAction(responder.getNameWithGenus() + " removes some items from " + creature.getName() + ".", responder, 5);
            }
        }
    }

    @Override
    public void sendQuestion() {
        AtomicInteger idx = new AtomicInteger(0);
        String bml = new BMLBuilder(id)
                             .text("Select the items you would like to remove:")
                             .forEach(removableItems, (item, b) -> b.checkbox("i" + idx.getAndIncrement(), item.getName(), true))
                             .newLine()
                             .harray(b -> b.button("confirm", "Confirm").spacer().button("cancel", "Cancel"))
                             .newLine()
                             .build();

        getResponder().getCommunicator().sendBml(250, 300, true, true, bml, 200, 200, 200, title);
    }
}
