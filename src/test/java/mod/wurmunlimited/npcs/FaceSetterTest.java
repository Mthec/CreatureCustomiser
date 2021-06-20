package mod.wurmunlimited.npcs;

import com.wurmonline.server.Constants;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import com.wurmonline.server.players.Player;
import mod.wurmunlimited.WurmObjectsFactory;
import mod.wurmunlimited.npcs.db.FaceSetterDatabase;
import org.gotti.wurmunlimited.modloader.ReflectionUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

public abstract class FaceSetterTest {
    protected static final String faceSetterDbName = "face-setter.db";
    protected static final long defaultFace = 246810;
    protected WurmObjectsFactory factory;
    protected FaceSetter mod;
    protected FaceSetterDatabase database;
    protected Player player;
    protected Creature creature;

    protected interface Execute {
        void run(Connection db) throws SQLException;
    }

    protected void execute(Execute execute) throws SQLException {
        try (Connection db = DriverManager.getConnection("jdbc:sqlite:" + Constants.dbHost + "/sqlite/" + faceSetterDbName)) {
            db.prepareStatement("CREATE TABLE IF NOT EXISTS faces (" +
                                        "id INTEGER NOT NULL UNIQUE," +
                                        "face INTEGER NOT NULL" +
                                        ");").execute();
            execute.run(db);
        }
    }

    @BeforeEach
    protected void setUp() throws Exception {
        File file = new File("./sqlite/" + faceSetterDbName);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }

        ReflectionUtil.<List<FaceSetter>>getPrivateField(null, FaceSetter.class.getDeclaredField("faceSetters")).clear();

        factory = new WurmObjectsFactory();
        mod = new FaceSetter(Creature::isHuman, faceSetterDbName);
        database = ReflectionUtil.getPrivateField(mod, FaceSetter.class.getDeclaredField("database"));
        player = factory.createNewPlayer();
        creature = createNewHuman();
    }

    @BeforeAll
    static void reset() {
        Constants.dbHost = ".";
        DestroyHandler.addListener(FaceSetter::onDestroy);
    }

    protected Creature createNewHuman() {
        Creature human = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
        try {
            mod.setFaceFor(human, defaultFace);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return human;
    }
}
