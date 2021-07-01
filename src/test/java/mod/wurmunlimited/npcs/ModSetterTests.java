package mod.wurmunlimited.npcs;

import com.wurmonline.server.Items;
import com.wurmonline.server.NoSuchItemException;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import com.wurmonline.server.items.Item;
import com.wurmonline.server.items.ItemsPackageFactory;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ModSetterTests extends ModSetterTest {
    @Test
    void testGetModelNameMale() throws InvocationTargetException, IllegalAccessException {
        Method method = mock(Method.class);
        assertEquals(customModelMale, ModelSetter.getModelName(creature, method, new Object[0]));
        verify(method, never()).invoke(any(), any());
    }

    @Test
    void testGetModelNameFemale() throws InvocationTargetException, IllegalAccessException {
        creature.setSex((byte)1, false);
        Method method = mock(Method.class);
        assertEquals(customModelFemale, ModelSetter.getModelName(creature, method, new Object[0]));
        verify(method, never()).invoke(any(), any());
    }

    @Test
    void testGetModelNameTemplateFallback() throws InvocationTargetException, IllegalAccessException {
        Method method = mock(Method.class);
        Creature creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
        String templateModel = creature.getTemplate().getModelName();
        assert !templateModel.equals(customModelMale);
        assertEquals(templateModel + ".male", ModelSetter.getModelName(creature, method, new Object[0]));
        verify(method, never()).invoke(any(), any());
    }

    @Test
    void testGetModelNameChanged() throws InvocationTargetException, IllegalAccessException, SQLException {
        String anotherModel = "another.model";
        Method method = mock(Method.class);
        assertEquals(customModelMale, ModelSetter.getModelName(creature, method, new Object[0]));

        database.setModelFor(creature, anotherModel);
        assertEquals(anotherModel + ".male", ModelSetter.getModelName(creature, method, new Object[0]));
        verify(method, never()).invoke(any(), any());
    }

    @Test
    void testGetModelNameNotApplicable() throws InvocationTargetException, IllegalAccessException {
        Creature creature = factory.createNewCreature();
        assert !creature.isHuman();
        Method method = mock(Method.class);
        Object[] args = new Object[0];
        when(method.invoke(creature, args)).thenReturn(creature.getTemplate().getModelName() + ".male");
        assertEquals(creature.getTemplate().getModelName() + ".male", ModelSetter.getModelName(creature, method, args));
        verify(method, times(1)).invoke(creature, args);
    }

    @Test
    void testDestroy() throws InvocationTargetException, IllegalAccessException {
        Method method = mock(Method.class);
        Object[] args = new Object[0];
        assertEquals(customModelMale, ModelSetter.getModelName(creature, method, args));
        verify(method, never()).invoke(any(), any());

        DestroyHandler.destroy(creature, method, args);
        verify(method, times(1)).invoke(creature, args);
        assertEquals(creature.getTemplate().getModelName() + ".male", ModelSetter.getModelName(creature, method, args));
    }

    @Test
    void testWearItems() throws InvocationTargetException, IllegalAccessException, NoSuchItemException {
        Creature creature = factory.createNewCreature();
        Item save = factory.createNewItem();
        Item destroy = factory.createNewItem();
        creature.getInventory().insertItem(save);
        creature.getInventory().insertItem(destroy);
        new ModelSetter(it -> it == creature, new WearItems() {
            Item item;

            @Override
            public void beforeWearing(Creature creature) {
                for (Item i : creature.getInventory().getItemsAsArray()) {
                    if (i == save) {
                        item = i;
                        ItemsPackageFactory.removeItem(creature, i);
                    }
                }

                assert item != null;
            }

            @Override
            public void afterWearing(Creature creature) {
                creature.getInventory().insertItem(item);
            }
        }, modelSetterDbName);
        assert !creature.isHuman();
        Method method = mock(Method.class);
        Object[] args = new Object[0];
        doAnswer((Answer<Void>)invocation -> {
            Creature creature1 = invocation.getArgument(0);
            creature1.getInventory().getItems().forEach(it -> Items.destroyItem(it.getWurmId()));
            return null;
        }).when(method).invoke(creature, args);
        assertNull(ModelSetter.wearItems(creature, method, args));
        verify(method, times(1)).invoke(creature, args);
        assertThrows(NoSuchItemException.class, () -> Items.getItem(destroy.getWurmId()));
        assertTrue(creature.getInventory().getItems().contains(save));
        assertEquals(save, Items.getItem(save.getWurmId()));
        assertFalse(creature.getInventory().getItems().contains(destroy));
    }
}
