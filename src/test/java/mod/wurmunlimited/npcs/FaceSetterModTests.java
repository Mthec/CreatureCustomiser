package mod.wurmunlimited.npcs;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.items.ItemList;
import com.wurmonline.server.kingdom.Kingdom;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;

import static mod.wurmunlimited.Assert.didNotReceiveMessageContaining;
import static mod.wurmunlimited.Assert.receivedMessageContaining;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class FaceSetterModTests extends FaceSetterTest {
    @Test
    public void testGetFace() throws Throwable {
        long face = 123456;
        database.setFaceFor(creature, face);
        InvocationHandler handler = FaceSetter::getFace;
        Method method = mock(Method.class);
        when(method.invoke(any(), any())).thenReturn(-10L);
        Object[] args = new Object[0];

        assertEquals(face, handler.invoke(creature, method, args));
    }

    @Test
    public void testGetFaceNotBanker() throws Throwable {
        InvocationHandler handler = FaceSetter::getFace;
        Method method = mock(Method.class);
        when(method.invoke(any(), any())).thenReturn(-10L);
        Object[] args = new Object[0];

        assertEquals(-10L, handler.invoke(factory.createNewCreature(), method, args));
    }

    @Test
    void testGetBloodReturnsMinus1ForBanker() throws Throwable {
        InvocationHandler handler = FaceSetter::getBlood;
        Method method = mock(Method.class);
        Object[] args = new Object[0];

        Byte blood = (Byte)handler.invoke(creature, method, args);
        assertNotNull(blood);
        assertEquals((byte)-1, (byte)blood);
        verify(method, never()).invoke(creature, args);
    }

    @Test
    void testGetBloodReturnsNormalForNonBanker() throws Throwable {
        Creature creature = factory.createNewCreature();
        InvocationHandler handler = FaceSetter::getBlood;
        Method method = mock(Method.class);
        Object[] args = new Object[0];

        assertNull(handler.invoke(creature, method, args));
        verify(method, times(1)).invoke(creature, args);
    }

    @Test
    void testSendNewCreatureModifiesReturnForMinus1Blood() throws Throwable {
        InvocationHandler handler = FaceSetter::sendNewCreature;
        Method method = mock(Method.class);
        Object[] args = new Object[] { creature.getWurmId(), creature.getName(), "", "model.whatsit", 1, 1, 1, 1, 1, (byte)1, true, false, true, Kingdom.KINGDOM_MOLREHAN, 0, (byte)-1, false, false, (byte)0 };

        assertNull(handler.invoke(creature, method, args));
        assertEquals((byte)0, (byte)args[15]);
        assertTrue((boolean)args[17]);
        verify(method, times(1)).invoke(creature, args);
    }

    @Test
    void testSendNewCreatureReturnsNormalForNoneCrafter() throws Throwable {
        Creature creature = factory.createNewCreature();
        InvocationHandler handler = FaceSetter::sendNewCreature;
        Method method = mock(Method.class);
        Object[] args = new Object[] { creature.getWurmId(), creature.getName(), "", "model.whatsit", 1, 1, 1, 1, 1, (byte)1, true, false, true, Kingdom.KINGDOM_MOLREHAN, 0, (byte)0, false, false, (byte)0 };
        assert !(boolean)args[17];

        assertNull(handler.invoke(creature, method, args));
        assertFalse((boolean)args[17]);
        verify(method, times(1)).invoke(creature, args);
    }

    @Test
    void testSendNewCreatureReturnsNormalForPlayerEvenIfBloodWasMinus1() throws Throwable {
        InvocationHandler handler = FaceSetter::sendNewCreature;
        Method method = mock(Method.class);
        Object[] args = new Object[] { player.getWurmId(), player.getName(), "", "model.whatsit", 1, 1, 1, 1, 1, (byte)1, true, false, true, Kingdom.KINGDOM_MOLREHAN, 0, (byte)-1, false, false, (byte)0 };
        assert !(boolean)args[17];

        assertNull(handler.invoke(player, method, args));
        assertFalse((boolean)args[17]);
        verify(method, times(1)).invoke(player, args);
    }

    @Test
    public void testDeleteFaceOnDestroy() throws Throwable {
        assert !creature.isDead();
        Long face = database.getFaceFor(creature);
        assert face != null;
        InvocationHandler handler = DestroyHandler::destroy;
        Method method = mock(Method.class);
        Object[] args = new Object[0];

        assertNull(handler.invoke(creature, method, args));
        assertNull(database.getFaceFor(creature));
        verify(method, times(1)).invoke(creature, args);
    }


    @Test
    public void testSetFace() throws Throwable {
        long face = 123456;
        Long current = database.getFaceFor(creature);
        assert current != null && current != face;
        InvocationHandler handler = FaceSetter::setFace;
        Method method = mock(Method.class);
        ByteBuffer buffer = mock(ByteBuffer.class);
        long id = mod.createIdFor(creature, player);
        when(buffer.getLong()).thenReturn(face, id);
        Object[] args = new Object[] { buffer };

        assertNull(handler.invoke(player.getCommunicator(), method, args));
        assertEquals(face, database.getFaceFor(creature));
        verify(buffer, never()).reset();
        assertThat(player, receivedMessageContaining("takes a new form"));
    }

    @Test
    public void testSetFaceNotBanker() throws Throwable {
        long face = 123456;
        InvocationHandler handler = FaceSetter::setFace;
        Method method = mock(Method.class);
        ByteBuffer buffer = mock(ByteBuffer.class);
        when(buffer.getLong()).thenReturn(face, factory.createNewItem(ItemList.handMirror).getWurmId());
        Object[] args = new Object[] { buffer };

        assertNull(handler.invoke(player.getCommunicator(), method, args));
        verify(buffer, times(1)).reset();
        verify(method, times(1)).invoke(player.getCommunicator(), args);
        assertThat(player, didNotReceiveMessageContaining("creature's face"));
    }

    @Test
    public void testSetFaceBankerChangingStatusLost() throws Throwable {
        long face = 123456;
        Long current = database.getFaceFor(creature);
        assert current != null && current != face;
        InvocationHandler handler = FaceSetter::setFace;
        Method method = mock(Method.class);
        ByteBuffer buffer = mock(ByteBuffer.class);
        when(buffer.getLong()).thenReturn(face, -10L);
        Object[] args = new Object[] { buffer };

        assertNull(handler.invoke(player.getCommunicator(), method, args));
        assertNotEquals(face, database.getFaceFor(creature));
        verify(buffer, times(1)).reset();
        assertThat(player, didNotReceiveMessageContaining("a new form"));
    }
}
