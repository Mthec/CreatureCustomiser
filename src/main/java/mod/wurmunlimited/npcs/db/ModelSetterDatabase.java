package mod.wurmunlimited.npcs.db;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.Creatures;
import com.wurmonline.server.creatures.NoSuchCreatureException;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public class ModelSetterDatabase extends Database {
    private static final Logger logger = Logger.getLogger(ModelSetterDatabase.class.getName());
    private final Map<Creature, String> models = new HashMap<>();

    public ModelSetterDatabase(String dbName) {
        super(dbName);
        loadModels();
    }

    protected void doInit(Connection db) throws SQLException {
        db.prepareStatement("CREATE TABLE IF NOT EXISTS models (" +
                                    "id INTEGER NOT NULL UNIQUE," +
                                    "model TEXT NOT NULL" +
                                    ");").execute();
    }

    void loadModels() {
        models.clear();

        try {
            execute(db -> {
                ResultSet rs = db.prepareStatement("SELECT * FROM models;").executeQuery();

                while (rs.next()) {
                    try {
                        models.put(Creatures.getInstance().getCreature(rs.getLong(1)),
                                rs.getString(2));
                    } catch (NoSuchCreatureException e) {
                        logger.warning("Could not find creature with id (" + rs.getLong(1) + "), ignoring.");
                        e.printStackTrace();
                    }
                }
            });
        } catch (SQLException e) {
            logger.warning("Could not load models from database.");
            e.printStackTrace();
        }
    }

    public String getModelFor(Creature creature) {
        String modelName = models.get(creature);
        if (modelName == null) {
            modelName = creature.getTemplate().getModelName();
        }

        return modelName;
    }

    public void setModelFor(@NotNull Creature creature, @NotNull String modelName) throws SQLException {
        String currentModel = models.get(creature);
        if (currentModel == null || !currentModel.equals(modelName)) {
            execute(db -> {
                PreparedStatement ps = db.prepareStatement("INSERT OR REPLACE INTO models (id, model) VALUES (?, ?);");
                ps.setLong(1, creature.getWurmId());
                ps.setString(2, modelName);
                ps.execute();
            });

            models.put(creature, modelName);

            creature.refreshVisible();
        }
    }

    public void deleteModelFor(Creature creature) {
        String face = models.remove(creature);

        try {
            if (face != null) {
                execute(db -> {
                    PreparedStatement ps = db.prepareStatement("DELETE FROM models WHERE id=?;");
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
