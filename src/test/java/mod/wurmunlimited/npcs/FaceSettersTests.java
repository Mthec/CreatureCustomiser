package mod.wurmunlimited.npcs;

import com.wurmonline.server.TimeConstants;
import com.wurmonline.server.creatures.Creature;
import mod.wurmunlimited.WurmObjectsFactory;
import org.gotti.wurmunlimited.modloader.ReflectionUtil;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class FaceSettersTests extends FaceSetterTest {
    @Test
    public void testRetrieveCreature() throws FaceSetters.TooManyTransactionsException {
        FaceSetters faceSetters = new FaceSetters();
        long id = faceSetters.createIdFor(creature, player);
        assertEquals(creature, faceSetters.retrieveCreatureOrNull(player, id));
    }

    @Test
    public void testRetrieveCreatureNull() {
        FaceSetters faceSetters = new FaceSetters();
        assertNull(faceSetters.retrieveCreatureOrNull(player, 1));
    }

    @Test
    public void testRetrieveCreatureWrongPlayer() throws FaceSetters.TooManyTransactionsException {
        FaceSetters faceSetters = new FaceSetters();
        long id = faceSetters.createIdFor(creature, player);
        assertNull(faceSetters.retrieveCreatureOrNull(factory.createNewPlayer(), id));
        assertNotNull(faceSetters.retrieveCreatureOrNull(player, id));
    }

    @Test
    public void testRetrieveCreatureOnlyWorksOnce() throws FaceSetters.TooManyTransactionsException {
        FaceSetters faceSetters = new FaceSetters();
        long id = faceSetters.createIdFor(creature, player);
        assertEquals(creature, faceSetters.retrieveCreatureOrNull(player, id));
        assertNull(faceSetters.retrieveCreatureOrNull(player, id));
    }

    @Test
    public void testTooManyTransactions() throws FaceSetters.TooManyTransactionsException {
        FaceSetters faceSetters = new FaceSetters();

        for (int i = -1024; i < -10; i++) {
            faceSetters.createIdFor(createNewHuman(), player);
        }

        assertThrows(FaceSetters.TooManyTransactionsException.class, () -> faceSetters.createIdFor(creature, player));
    }

    @Test
    public void testOldTransactionsCleared() throws FaceSetters.TooManyTransactionsException, NoSuchFieldException, IllegalAccessException {
        FaceSetters faceSetters = new FaceSetters();

        Creature creature1 = createNewHuman();
        long id1 = faceSetters.createIdFor(creature1, player);
        long newTime = System.currentTimeMillis() - TimeConstants.HOUR_MILLIS - 1;
        Map<Long, Object> startTimes = ReflectionUtil.getPrivateField(faceSetters, FaceSetters.class.getDeclaredField("transactionStartTimes"));
        Object timePlayer = startTimes.get(id1);
        WurmObjectsFactory.setFinalField(timePlayer, timePlayer.getClass().getDeclaredField("time"), newTime);

        Creature creature2 = createNewHuman();
        long id2 = faceSetters.createIdFor(creature2, player);

        assertEquals(id1, id2);
        assertNotNull(faceSetters.retrieveCreatureOrNull(player, id2));
    }
}
