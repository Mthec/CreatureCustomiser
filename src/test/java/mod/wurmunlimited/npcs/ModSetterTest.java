package mod.wurmunlimited.npcs;

import com.wurmonline.server.Constants;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import mod.wurmunlimited.WurmObjectsFactory;
import mod.wurmunlimited.npcs.db.ModelSetterDatabase;
import org.gotti.wurmunlimited.modloader.ReflectionUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

public abstract class ModSetterTest {
    protected static final String modelSetterDbName = "models.db";
    protected static final String customModel = "some.model";
    protected static final String customModelMale = customModel + ".male";
    protected static final String customModelFemale = customModel + ".female";
    protected WurmObjectsFactory factory;
    protected Creature creature;
    protected ModelSetter mod;
    protected ModelSetterDatabase database;

    protected interface Execute {
        void run(Connection db) throws SQLException;
    }

    protected void execute(Execute execute) throws SQLException {
        try (Connection db = DriverManager.getConnection("jdbc:sqlite:" + Constants.dbHost + "/sqlite/" + modelSetterDbName)) {
            db.prepareStatement("CREATE TABLE IF NOT EXISTS faces (" +
                                        "id INTEGER NOT NULL UNIQUE," +
                                        "face INTEGER NOT NULL" +
                                        ");").execute();
            execute.run(db);
        }
    }

    @BeforeEach
    protected void setUp() throws Exception {
        File file = new File("./sqlite/" + modelSetterDbName);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }

        ReflectionUtil.<List<ModelSetter>>getPrivateField(null, ModelSetter.class.getDeclaredField("modelSetters")).clear();

        factory = new WurmObjectsFactory();
        creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
        mod = new ModelSetter(Creature::isHuman, modelSetterDbName);
        database = ReflectionUtil.getPrivateField(mod, ModelSetter.class.getDeclaredField("database"));
        database.setModelFor(creature, customModel);
    }

    @BeforeAll
    static void reset() {
        Constants.dbHost = ".";
        DestroyHandler.addListener(ModelSetter::onDestroy);
    }
}
