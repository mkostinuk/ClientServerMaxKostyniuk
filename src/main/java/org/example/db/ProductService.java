package org.example.db;

import org.example.domain.Inventory;
import org.example.domain.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductService implements Inventory {

    private static final String DUPLICATE_KEY = "23505";

    private final Database database;

    public ProductService(Database database) {
        this.database = database;
    }

    public Product create(Product product) {
        String sql = "INSERT INTO products(name, category, quantity, price) VALUES(?, ?, ?, ?)";
        try (Connection connection = database.connection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, product.name);
            statement.setString(2, product.category);
            statement.setInt(3, product.quantity);
            statement.setLong(4, product.price);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    product.id = keys.getLong(1);
                }
            }
            return product;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Optional<Product> read(long id) {
        String sql = "SELECT id, name, category, quantity, price FROM products WHERE id = ?";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Optional<Product> findByName(String name) {
        String sql = "SELECT id, name, category, quantity, price FROM products WHERE name = ?";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean update(Product product) {
        String sql = "UPDATE products SET name = ?, category = ?, quantity = ?, price = ? WHERE id = ?";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product.name);
            statement.setString(2, product.category);
            statement.setInt(3, product.quantity);
            statement.setLong(4, product.price);
            statement.setLong(5, product.id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean delete(long id) {
        try (Connection connection = database.connection();
             PreparedStatement statement =
                     connection.prepareStatement("DELETE FROM products WHERE id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Product> search(ProductFilter filter) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, name, category, quantity, price FROM products");
        List<Object> params = new ArrayList<>();
        appendWhere(sql, params, filter);
        sql.append(" ORDER BY id LIMIT ? OFFSET ?");
        params.add(filter.getSize());
        params.add((long) filter.getPage() * filter.getSize());

        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, params);
            try (ResultSet rows = statement.executeQuery()) {
                List<Product> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(map(rows));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public long count(ProductFilter filter) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM products");
        List<Object> params = new ArrayList<>();
        appendWhere(sql, params, filter);
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, params);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int getQuantity(String product) {
        String sql = "SELECT quantity FROM products WHERE name = ?";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void deposit(String product, int amount) {
        try (Connection connection = database.connection()) {
            ensureProduct(connection, product);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE products SET quantity = quantity + ? WHERE name = ?")) {
                statement.setInt(1, amount);
                statement.setString(2, product);
                statement.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean withdraw(String product, int amount) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE products SET quantity = quantity - ? WHERE name = ? AND quantity >= ?")) {
            statement.setInt(1, amount);
            statement.setString(2, product);
            statement.setInt(3, amount);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void addGroup(String group) {
    }

    @Override
    public void addProduct(String group, String product) {
        try (Connection connection = database.connection()) {
            ensureProduct(connection, product);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE products SET category = ? WHERE name = ?")) {
                statement.setString(1, group);
                statement.setString(2, product);
                statement.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void setPrice(String product, long price) {
        try (Connection connection = database.connection()) {
            ensureProduct(connection, product);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE products SET price = ? WHERE name = ?")) {
                statement.setLong(1, price);
                statement.setString(2, product);
                statement.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void ensureProduct(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("INSERT INTO products(name) VALUES(?)")) {
            statement.setString(1, name);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (!DUPLICATE_KEY.equals(e.getSQLState())) {
                throw e;
            }
        }
    }

    private static void appendWhere(StringBuilder sql, List<Object> params, ProductFilter filter) {
        List<String> conditions = new ArrayList<>();
        if (filter.getName() != null) {
            conditions.add("LOWER(name) LIKE ?");
            params.add("%" + filter.getName().toLowerCase() + "%");
        }
        if (filter.getCategory() != null) {
            conditions.add("category = ?");
            params.add(filter.getCategory());
        }
        if (filter.getMinQuantity() != null) {
            conditions.add("quantity >= ?");
            params.add(filter.getMinQuantity());
        }
        if (filter.getMaxQuantity() != null) {
            conditions.add("quantity <= ?");
            params.add(filter.getMaxQuantity());
        }
        if (filter.getMinPrice() != null) {
            conditions.add("price >= ?");
            params.add(filter.getMinPrice());
        }
        if (filter.getMaxPrice() != null) {
            conditions.add("price <= ?");
            params.add(filter.getMaxPrice());
        }
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
    }

    private static void bind(PreparedStatement statement, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            statement.setObject(i + 1, params.get(i));
        }
    }

    private static Product map(ResultSet rows) throws SQLException {
        return new Product(
                rows.getLong("id"),
                rows.getString("name"),
                rows.getString("category"),
                rows.getInt("quantity"),
                rows.getLong("price"));
    }
}
