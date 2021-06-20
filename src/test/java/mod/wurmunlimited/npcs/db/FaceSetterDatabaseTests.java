package mod.wurmunlimited.npcs.db;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import mod.wurmunlimited.npcs.FaceSetterTest;
import org.junit.jupiter.api.Test;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class FaceSetterDatabaseTests extends FaceSetterTest {
    @Test
    public void testIsDifferentFace() throws SQLException {
        long face = 12345;
        database.setFaceFor(creature, face);

        assertFalse(database.isDifferentFace(face, creature));
        assertTrue(database.isDifferentFace(face + 1, creature));

        database.deleteFaceFor(creature);
        assert database.getFaceFor(creature) == null;
        assertDoesNotThrow(() -> assertTrue(database.isDifferentFace(face, creature)));
    }

    @Test
    public void testLoadFaces() throws SQLException {
        Map<Creature, Long> faces = new HashMap<>();

        execute(db -> {
            for (long i = 0; i < 5; i++) {
                Creature creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
                faces.put(creature, i);
                PreparedStatement ps = db.prepareStatement("INSERT INTO faces (id, face) VALUES (?, ?);");
                ps.setLong(1, creature.getWurmId());
                ps.setLong(2, i);
                ps.execute();
            }
        });

        database.loadFaces();

        faces.forEach((k, v) -> assertEquals(v, database.getFaceFor(k)));
    }

    @Test
    public void testGetFaceForNotCreature() {
        assertNull(database.getFaceFor(factory.createNewCreature()));
    }

    @Test
    public void testSetTempFace() {
        long face = 12345;
        database.setTempFace(face);

        for (int i = 0; i < 10; i++) {
            assertEquals(face, database.getFaceFor(createNewHuman()));
        }

        database.removeTempFace(face);
        assertEquals(defaultFace, database.getFaceFor(createNewHuman()));
    }

    @Test
    public void testSetFaceFor() throws SQLException {
        long face = 123456;

        database.setFaceFor(creature, face);

        assertEquals(face, database.getFaceFor(creature));

        execute(db -> {
            ResultSet rs = db.prepareStatement("SELECT * FROM faces;").executeQuery();
            assertTrue(rs.next());
            assertEquals(creature.getWurmId(), rs.getLong(1));
            assertEquals(face, rs.getLong(2));
            assertFalse(rs.next());
        });
    }

    @Test
    public void testSetFaceForChangeFace() throws SQLException {
        long face = 123456;

        database.setFaceFor(creature, face - 1);
        Long current = database.getFaceFor(creature);
        assert current != null && current == face - 1;
        database.setFaceFor(creature, face);

        assertEquals(face, database.getFaceFor(creature));

        execute(db -> {
            ResultSet rs = db.prepareStatement("SELECT * FROM faces;").executeQuery();
            assertTrue(rs.next());
            assertEquals(creature.getWurmId(), rs.getLong(1));
            assertEquals(face, rs.getLong(2));
            assertFalse(rs.next());
        });
    }

    @Test
    public void testDeleteFaceFor() throws SQLException {
        Long face = database.getFaceFor(creature);
        assert face != null;
        execute(db -> {
            ResultSet rs = db.prepareStatement("SELECT * FROM faces;").executeQuery();
            assertTrue(rs.next());
        });

        database.deleteFaceFor(creature);

        assertNull(database.getFaceFor(creature));

        execute(db -> {
            ResultSet rs = db.prepareStatement("SELECT * FROM faces;").executeQuery();
            assertFalse(rs.next());
        });
    }
}
