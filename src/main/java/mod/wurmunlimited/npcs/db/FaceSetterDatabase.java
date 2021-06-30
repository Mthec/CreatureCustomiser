package mod.wurmunlimited.npcs.db;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.Creatures;
import com.wurmonline.server.creatures.NoSuchCreatureException;
import com.wurmonline.server.players.Player;
import com.wurmonline.server.zones.VolaTile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public class FaceSetterDatabase extends Database {
    private static final Logger logger = Logger.getLogger(FaceSetterDatabase.class.getName());
    private final Map<Creature, Long> faces = new HashMap<>();
    private Long tempFace = null;

    public interface WithTempFace {
        Creature get() throws Exception;
    }

    public FaceSetterDatabase(String dbName) {
        super(dbName);
        loadFaces();
    }

    public void resetPlayerFace(Player player) {
        player.getCurrentTile().setNewFace(player);
    }

    public boolean isDifferentFace(long face, Creature creature) {
        Long currentFace = faces.get(creature);
        return currentFace == null || currentFace != face;
    }

    @Override
    protected void doInit(Connection db) throws SQLException {
        db.prepareStatement("CREATE TABLE IF NOT EXISTS faces (" +
                                    "id INTEGER NOT NULL UNIQUE," +
                                    "face INTEGER NOT NULL" +
                                    ");").execute();
    }

    void loadFaces() {
        faces.clear();

        try {
            execute(db -> {
                ResultSet rs = db.prepareStatement("SELECT * FROM faces;").executeQuery();

                while (rs.next()) {
                    try {
                        faces.put(Creatures.getInstance().getCreature(rs.getLong(1)),
                                rs.getLong(2));
                    } catch (NoSuchCreatureException e) {
                        logger.warning("Could not find creature with id (" + rs.getLong(1) + "), ignoring.");
                        e.printStackTrace();
                    }
                }
            });
        } catch (SQLException e) {
            logger.warning("Could not load faces from database.");
            e.printStackTrace();
        }
    }

    public Long getFaceFor(Creature creature) {
        if (tempFace != null) {
            return tempFace;
        }

        return faces.get(creature);
    }

    public void setTempFace(long face) {
        tempFace = face;
    }

    public void removeTempFace(long face) {
        if (tempFace == face) {
            tempFace = null;
        } else {
            logger.warning("Temp face was different.");
        }
    }

    public boolean setFaceFor(Creature creature, long face) throws SQLException {
        Long maybeFace = faces.get(creature);
        if (maybeFace == null || face != maybeFace) {
            execute(db -> {
                PreparedStatement ps = db.prepareStatement("INSERT OR REPLACE INTO faces (id, face) VALUES (?, ?);");
                ps.setLong(1, creature.getWurmId());
                ps.setLong(2, face);
                ps.execute();
            });

            faces.put(creature, face);

            VolaTile currentTile = creature.getCurrentTile();
            if (currentTile != null) {
                currentTile.setNewFace(creature);
            }

            return true;
        }

        return false;
    }

    public void deleteFaceFor(Creature creature) {
        Long face = faces.remove(creature);

        try {
            if (face != null) {
                execute(db -> {
                    PreparedStatement ps = db.prepareStatement("DELETE FROM faces WHERE id=?;");
                    ps.setLong(1, creature.getWurmId());
                    ps.execute();
                });
            }
        } catch (SQLException e) {
            logger.warning("Failed to delete creature from database.");
            e.printStackTrace();
        }
    }
}
