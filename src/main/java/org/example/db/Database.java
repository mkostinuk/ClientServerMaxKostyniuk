package org.example.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    private final String url;

    public Database(String url) {
        this.url = url;
    }

    public static Database inMemory(String name) {
        return new Database("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1");
    }

    public Connection connection() throws SQLException {
        return DriverManager.getConnection(url);
    }

    public void initSchema() {
        String drop = "DROP TABLE IF EXISTS products";
        String create = "CREATE TABLE products ("
                + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                + "name VARCHAR(255) NOT NULL UNIQUE, "
                + "category VARCHAR(255), "
                + "quantity INT NOT NULL DEFAULT 0, "
                + "price BIGINT NOT NULL DEFAULT 0)";
        try (Connection connection = connection();
             Statement statement = connection.createStatement()) {
            statement.execute(drop);
            statement.execute(create);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
