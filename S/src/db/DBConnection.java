package db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {
    private static final Properties settings = loadSettings();

    // Reads db.properties from the project folder (the folder that contains src and lib)
    private static Properties loadSettings() {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream("db.properties")) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("Could not read db.properties: " + e.getMessage());
        }
        return p;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                settings.getProperty("db.url", "jdbc:mysql://localhost:3306/sms"),
                settings.getProperty("db.user", "root"),
                settings.getProperty("db.password", ""));
    }
}