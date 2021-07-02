package mod.wurmunlimited.npcs.db;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import mod.wurmunlimited.npcs.ModelSetterTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ModelSetterDatabaseTests extends ModelSetterTest {
    @BeforeEach
    @Override
    protected void setUp() throws Exception {
        super.setUp();
        database.setModelFor(creature, customModel);
    }

    @Test
    void testLoadModels() throws SQLException {
        Map<Creature, String> models = new HashMap<>();

        execute(db -> {
            for (long i = 0; i < 5; i++) {
                Creature creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
                models.put(creature, String.valueOf(i));
                PreparedStatement ps = db.prepareStatement("INSERT INTO models (id, model) VALUES (?, ?);");
                ps.setLong(1, creature.getWurmId());
                ps.setString(2, String.valueOf(i));
                ps.execute();
            }
        });

        database.loadModels();

        models.forEach((k, v) -> assertEquals(v, database.getModelFor(k)));
    }

    @Test
    void testGetModelNameMale() {
        assertEquals(customModel, database.getModelFor(creature));
    }

    @Test
    void testGetModelNameFemale() {
        creature.setSex((byte)1, false);
        assertEquals(customModel, database.getModelFor(creature));
    }

    @Test
    void testGetModelNameTemplateFallback() {
        Creature creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
        String templateModel = creature.getTemplate().getModelName();
        assert !templateModel.equals(customModel);
        assertEquals(templateModel, database.getModelFor(creature));
    }

    @Test
    void testSetModelName() throws SQLException {
        String anotherModel = "another.model";
        assertEquals(customModel, database.getModelFor(creature));

        database.setModelFor(creature, anotherModel);
        assertEquals(anotherModel, database.getModelFor(creature));
    }

    @Test
    void testSetModelNameTemplateFallbackToSavedModel() throws SQLException {
        String anotherModel = "another.model";
        Creature creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
        String templateModel = creature.getTemplate().getModelName();
        assert !templateModel.equals(customModel);
        assertEquals(templateModel, database.getModelFor(creature));

        database.setModelFor(creature, anotherModel);
        assertEquals(anotherModel, database.getModelFor(creature));
    }

    @Test
    void testDeleteModelNameBackToTemplateFallback() {
        assertEquals(customModel, database.getModelFor(creature));

        database.deleteModelFor(creature);
        assertEquals(creature.getTemplate().getModelName(), database.getModelFor(creature));
    }


}
