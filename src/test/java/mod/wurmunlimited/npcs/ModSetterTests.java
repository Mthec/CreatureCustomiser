package mod.wurmunlimited.npcs;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
