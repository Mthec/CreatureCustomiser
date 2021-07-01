package mod.wurmunlimited.npcs;

import com.wurmonline.server.WurmId;
import com.wurmonline.server.creatures.Communicator;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.players.Player;
import mod.wurmunlimited.npcs.db.FaceSetterDatabase;
import org.gotti.wurmunlimited.modloader.classhooks.HookManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

import static mod.wurmunlimited.npcs.DestroyHandler.destroyHandlerInit;
import static mod.wurmunlimited.npcs.ModelSetter.HUMAN_MODEL_NAME;

public class FaceSetter {
    private static final Logger logger = Logger.getLogger(FaceSetter.class.getName());
    public static final String FACE_CHANGE_SUCCESS = "'s face seems to shift about and takes a new form.";
    public static final String FACE_CHANGE_FAILURE = "'s face seems to shift about, but then returns as it was.";
    private static final List<FaceSetter> faceSetters = new ArrayList<>();
    private static boolean didInit = false;
    private final FaceSetters settingFaces = new FaceSetters();
    private final FaceSetterDatabase database;
    private final IsApplicableCreature isApplicable;
    
    public FaceSetter(IsApplicableCreature isApplicable, String dbName) {
        database = new FaceSetterDatabase(dbName);
        this.isApplicable = isApplicable;
        faceSetters.add(this);
    }

    public long createIdFor(Creature creature, Player player) throws FaceSetters.TooManyTransactionsException {
        return settingFaces.createIdFor(creature, player);
    }
    
    public Creature withTempFace(FaceSetterDatabase.WithTempFace function, long tempFace) throws Exception {
        database.setTempFace(tempFace);
        Creature creature = function.get();
        database.removeTempFace(tempFace);
        return creature;
    }

    public Long getFaceFor(Creature creature) {
        return database.getFaceFor(creature);
    }

    public boolean setFaceFor(Creature creature, long face) throws SQLException {
        return database.setFaceFor(creature, face);
    }

    public void deleteFaceFor(Creature creature) {
        database.deleteFaceFor(creature);
    }

    public static void init(HookManager manager) {
        if (!didInit) {
            manager.registerHook("com.wurmonline.server.creatures.Creature",
                    "getFace",
                    "()J",
                    () -> FaceSetter::getFace);

            manager.registerHook("com.wurmonline.server.creatures.Creature",
                    "getBlood",
                    "()B",
                    () -> FaceSetter::getBlood);

            manager.registerHook("com.wurmonline.server.creatures.Communicator",
                    "sendNewCreature",
                    "(JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;FFFJFBZZZBJBZZB)V",
                    () -> FaceSetter::sendNewCreature);

            manager.registerHook("com.wurmonline.server.creatures.Communicator",
                    "reallyHandle_CMD_NEW_FACE",
                    "(Ljava/nio/ByteBuffer;)V",
                    () -> FaceSetter::setFace);

            destroyHandlerInit(manager);
            DestroyHandler.addListener(FaceSetter::onDestroy);

            didInit = true;
        }
    }

    public static void onDestroy(Object creature) {
        for (FaceSetter faceSetter : faceSetters) {
            faceSetter.actualOnDestroy(creature);
        }
    }

    void actualOnDestroy(Object o) {
        Creature creature = (Creature)o;
        if (isApplicable.isApplicableCreature(creature)) {
            database.deleteFaceFor(creature);
        }
    }

    static Object getFace(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        for (FaceSetter faceSetter : faceSetters) {
            Object toReturn = faceSetter.getFace(o);
            if (toReturn != null) {
                return toReturn;
            }
        }

        return method.invoke(o, args);
    }

    Object getFace(Object o) {
        Creature creature = (Creature)o;
        if (isApplicable.isApplicableCreature(creature)) {
            Long newFace = database.getFaceFor(creature);
            if (newFace == null) {
                newFace = new Random(creature.getWurmId()).nextLong();
                if (creature.getModelName().equals(HUMAN_MODEL_NAME)) {
                    logger.warning("getFaceFor returned null for human.");
                }
            }

            return newFace;
        }

        return null;
    }

    static Object setFace(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        ByteBuffer buf = (ByteBuffer)args[0];
        buf.mark();
        long face = buf.getLong();
        long itemId = buf.getLong();

        if (itemId < 0) {
            for (FaceSetter faceSetter : faceSetters) {
                if (faceSetter.setFace(o, face, itemId)) {
                    return null;
                }
            }
        }

        buf.reset();
        return method.invoke(o, args);
    }

    boolean setFace(Object o, long face, long itemId) {
        Player player = ((Communicator)o).player;

        if (player == null) {
            logger.warning("Why is player null?  This should never happen.");
            return false;
        }

        Creature creature = settingFaces.retrieveCreatureOrNull(player, itemId);

        if (creature != null) {
            if (isApplicable.isApplicableCreature(creature)) {
                if (database.isDifferentFace(face, creature)) {
                    try {
                        database.setFaceFor(creature, face);
                        database.resetPlayerFace(player);
                        player.getCommunicator().sendNormalServerMessage(creature.getName() + FACE_CHANGE_SUCCESS);
                    } catch (SQLException e) {
                        logger.warning("Failed to set " + creature.getName() + "'s face.");
                        e.printStackTrace();
                        player.getCommunicator().sendNormalServerMessage(creature.getName() + FACE_CHANGE_FAILURE);
                    }
                } else {
                    player.getCommunicator().sendNormalServerMessage(creature.getName() + FACE_CHANGE_FAILURE);
                }
                return true;
            }
        }

        return false;
    }

    static Object getBlood(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        for (FaceSetter faceSetter : faceSetters) {
            Object toReturn = faceSetter.getBlood(o);
            if (toReturn != null) {
                return toReturn;
            }
        }

        return method.invoke(o, args);
    }

    // Required for not having weird character model.
    Object getBlood(Object o) {
        Creature creature = (Creature)o;
        for (FaceSetter faceSetter : faceSetters) {
            if (faceSetter.isApplicable.isApplicableCreature(creature)) {
                return (byte)-1;
            }
        }

        return null;
    }

    static Object sendNewCreature(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        for (FaceSetter faceSetter : faceSetters) {
            if (faceSetter.isCreatureId((Long)args[0])) {
                if ((Byte)args[15] == (byte)-1) {
                    // Blood - Should only apply to players, so re-purposing it for this should be okay.
                    args[15] = (byte)0;
                    // isCopy
                    args[17] = true;
                }
            }

            break;
        }

        return method.invoke(o, args);
    }

    boolean isCreatureId(Long id) {
        return WurmId.getType(id) == 1;
    }
}
