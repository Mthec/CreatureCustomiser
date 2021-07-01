package mod.wurmunlimited.npcs;

import com.wurmonline.server.behaviours.CustomiserPlayerGiveAction;
import com.wurmonline.server.creatures.Creature;
import mod.wurmunlimited.npcs.db.ModelSetterDatabase;
import org.gotti.wurmunlimited.modloader.classhooks.HookManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static mod.wurmunlimited.npcs.DestroyHandler.destroyHandlerInit;

public class ModelSetter {
    public static final String TRADER_MODEL_NAME = "model.creature.humanoid.human.salesman";
    public static final String HUMAN_MODEL_NAME = "model.creature.humanoid.human.player";
    public static final String MODEL_CHANGE_SUCCESS = "'s body seems to shift about and takes a new form.";
    public static final String MODEL_CHANGE_FAILURE = "'s body seems to shift about, but then returns as it was.";
    private static final List<ModelSetter> modelSetters = new ArrayList<>();
    private static final Map<IsApplicableCreature, WearItems> wearItems = new HashMap<>();
    private static boolean didInit = false;
    private final ModelSetterDatabase database;
    private final IsApplicableCreature isApplicable;

    public ModelSetter(IsApplicableCreature isApplicable, WearItems wearItemsOverride, String dbName) {
        this(isApplicable, dbName);
        wearItems.put(isApplicable, wearItemsOverride);
    }

    public ModelSetter(IsApplicableCreature isApplicable, String dbName) {
        database = new ModelSetterDatabase(dbName);
        this.isApplicable = isApplicable;
        modelSetters.add(this);
    }

    public String getModelFor(Creature creature) {
        return database.getModelFor(creature);
    }

    public void setModelFor(Creature creature, String modelName) throws SQLException {
        database.setModelFor(creature, modelName);
    }

    public static void init(HookManager manager) {
        if (!didInit) {
            manager.registerHook("com.wurmonline.server.creatures.Creature",
                    "getModelName",
                    "()Ljava/lang/String;",
                    () -> ModelSetter::getModelName);

            manager.registerHook("com.wurmonline.server.behaviours.CreatureBehaviour",
                    "getBehavioursFor",
                    " (Lcom/wurmonline/server/creatures/Creature;Lcom/wurmonline/server/items/Item;Lcom/wurmonline/server/creatures/Creature;)Ljava/util/List<Lcom/wurmonline/server/behaviours/ActionEntry;>;",
                    () -> CustomiserPlayerGiveAction::alterBehavioursFor);

            manager.registerHook("com.wurmonline.server.creatures.Creature",
                    "wearItems",
                    "()V",
                    () -> ModelSetter::wearItems);

            destroyHandlerInit(manager);
            DestroyHandler.addListener(ModelSetter::onDestroy);

            didInit = true;
        }
    }

    public static void onDestroy(Object creature) {
        for (ModelSetter modelSetter : modelSetters) {
            modelSetter.actualOnDestroy(creature);
        }
    }

    void actualOnDestroy(Object o) {
        Creature creature = (Creature)o;
        if (isApplicable.isApplicableCreature(creature)) {
            database.deleteModelFor(creature);
        }
    }

    static Object getModelName(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        for (ModelSetter modelSetter : modelSetters) {
            Object toReturn = modelSetter.getModelName(o);
            if (toReturn != null) {
                return toReturn;
            }
        }

        return method.invoke(o, args);
    }

    Object getModelName(Object o) {
        Creature creature = (Creature)o;

        if (isApplicable.isApplicableCreature(creature)) {
            String model = database.getModelFor(creature);
            if (model.startsWith("model.creature.humanoid.human")) {
                if (creature.getSex() == 0) {
                    return model + ".male";
                }
                if (creature.getSex() == 1) {
                    return model + ".female";
                }
            }

            return model;
        }

        return null;
    }

    static Object wearItems(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        Creature creature = (Creature)o;
        List<WearItems> waiters = new ArrayList<>();
        for (Map.Entry<IsApplicableCreature, WearItems> entry : wearItems.entrySet()) {
            if (entry.getKey().isApplicableCreature(creature)) {
                WearItems wear = entry.getValue();
                wear.beforeWearing(creature);
                waiters.add(wear);
            }
        }

        Object toReturn;

        try {
            toReturn = method.invoke(o, args);
        } finally {
            for (WearItems wear : waiters) {
                wear.afterWearing(creature);
            }
        }

        return toReturn;
    }
}
