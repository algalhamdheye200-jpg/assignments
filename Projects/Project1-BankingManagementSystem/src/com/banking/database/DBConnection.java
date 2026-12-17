package com.banking.database;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Creates MySQL connections using settings from db.properties.
 * A JVM system property with the same key (-Ddb.url=..., -Ddb.user=..., -Ddb.password=...)
 * overrides the file, which is how the test suite points at a separate test database.
 */
public final class DBConnection {

    private static final String CONFIG_FILE = "db.properties";
    private static Properties props;

    private DBConnection() {
    }

    /** Loads the configuration once. Reports a missing file as SQLException instead of crashing the JVM. */
    private static synchronized Properties config() throws SQLException {
        if (props != null) {
            return props;
        }
        Properties loaded = new Properties();
        boolean found = false;
        // 1) classpath (works with mvn exec:java), 2) resources/ folder, 3) current folder
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                loaded.load(in);
                found = true;
            }
        } catch (IOException ignored) {
            // fall through to file lookup
        }
        if (!found) {
            String[] candidates = {"resources" + File.separator + CONFIG_FILE, CONFIG_FILE};
            for (String path : candidates) {
                File f = new File(path);
                if (f.isFile()) {
                    try (InputStream in = new FileInputStream(f)) {
                        loaded.load(in);
                        found = true;
                        break;
                    } catch (IOException ignored) {
                        // try next
                    }
                }
            }
        }
        for (String key : new String[] {"db.url", "db.user", "db.password"}) {
            String override = System.getProperty(key);
            if (override != null) {
                loaded.setProperty(key, override);
                found = true;
            }
        }
        if (!found || loaded.getProperty("db.url") == null) {
            throw new SQLException("Could not find " + CONFIG_FILE
                    + " (with db.url). Place it in the resources folder or on the classpath.");
        }
        props = loaded;
        return props;
    }

    public static Connection getConnection() throws SQLException {
        Properties p = config();
        return DriverManager.getConnection(
                p.getProperty("db.url"),
                p.getProperty("db.user"),
                p.getProperty("db.password"));
    }

    /** Startup check using a plain Statement. */
    public static void testConnection() throws SQLException {
        try (Connection con = getConnection(); Statement st = con.createStatement()) {
            st.executeQuery("SELECT 1").close();
        }
    }
}
