package mod.wurmunlimited.npcs.db;

import com.wurmonline.server.Constants;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

public abstract class Database {
    private static final Logger logger = Logger.getLogger(FaceSetterDatabase.class.getName());
    private final String dbName;
    private String dbString = "";
    private boolean created = false;

    protected interface Execute {
        void run(Connection db) throws SQLException;
    }

    protected Database(String dbName) {
        this.dbName = dbName;
    }

    protected void execute(Execute execute) throws SQLException {
        Connection db = null;
        try {
            if (dbString.isEmpty())
                dbString = "jdbc:sqlite:" + Constants.dbHost + "/sqlite/" + dbName;
            db = DriverManager.getConnection(dbString);
            if (!created) {
                doInit(db);
            }
            execute.run(db);
        } finally {
            try {
                if (db != null)
                    db.close();
            } catch (SQLException e1) {
                logger.warning("Could not close connection to database.");
                e1.printStackTrace();
            }
        }
    }

    protected abstract void doInit(Connection db) throws SQLException;

    public void init(Connection db) throws SQLException {
        doInit(db);
        created = true;
    }
}
