package foodtrack;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class ProductDAO {

    private static final int NEAR_EXPIRY_DAYS = 14;

    private String getExpirationStatus(LocalDate expirationDate) {

        long daysRemaining = ChronoUnit.DAYS.between(
                LocalDate.now(), expirationDate);

        if (daysRemaining <= 0) {
            return "Expired";
        } else if (daysRemaining <= NEAR_EXPIRY_DAYS) {
            return "Near Expiry";
        }

        return "Normal";
    }

    public void updateExpirationStatuses() {

        String sql = "UPDATE products SET status = CASE "
                + "WHEN expiration_date <= CURRENT_DATE THEN 'Expired' "
                + "WHEN expiration_date <= DATE_ADD(CURRENT_DATE, INTERVAL "
                + NEAR_EXPIRY_DAYS + " DAY) THEN 'Near Expiry' "
                + "ELSE 'Normal' END";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.executeUpdate();

        } catch (SQLException e) {
            System.out.println(
                    "Error recalculating expiration statuses: "
                    + e.getMessage());
        }
    }

   
    public boolean addProduct(
            String productName, String category, int quantity,
            String quantityUnit, String unitOfMeasurement,
            LocalDate deliveryDate, String deliveryCompany,
            LocalDate manufacturingDate, LocalDate expirationDate) {

        return addProduct(
            productName, category, quantity, quantityUnit,
            unitOfMeasurement, deliveryDate, deliveryCompany,
            manufacturingDate, expirationDate, null, null, 1
        );
    }

    public boolean addProduct(
            String productName, String category, int quantity,
            String quantityUnit, String unitOfMeasurement,
            LocalDate deliveryDate, String deliveryCompany,
            LocalDate manufacturingDate, LocalDate expirationDate,
            String imagePath) {

        return addProduct(
            productName, category, quantity, quantityUnit,
            unitOfMeasurement, deliveryDate, deliveryCompany,
            manufacturingDate, expirationDate, imagePath, null, 1
        );
    }

   
    public boolean addProduct(
            String productName, String category, int quantity,
            String quantityUnit, String unitOfMeasurement,
            LocalDate deliveryDate, String deliveryCompany,
            LocalDate manufacturingDate, LocalDate expirationDate,
            String imagePath, String trackingNumber, int userId) {

        String sql = "INSERT INTO products "
                + "(tracking_number, delivery_tracking_number, product_name, category_id, quantity, quantity_unit, "
                + "unit_of_measurement, delivery_date, delivery_company, "
                + "manufacturing_date, expiration_date, status, image_path) "
                + "VALUES (CONCAT('TMP-', UUID_SHORT()), ?, ?, "
                + "(SELECT category_id FROM categories WHERE category_name = ?), "
                + "?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                int productId;

                try (PreparedStatement statement = connection.prepareStatement(
                        sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, trackingNumber == null || trackingNumber.trim().isEmpty() ? null : trackingNumber.trim());
                    statement.setString(2, productName);
                    statement.setString(3, category);
                    statement.setInt(4, quantity);
                    statement.setString(5, quantityUnit);
                    statement.setString(6, unitOfMeasurement);
                    statement.setDate(7, java.sql.Date.valueOf(deliveryDate));
                    statement.setString(8, deliveryCompany);
                    statement.setDate(9, java.sql.Date.valueOf(manufacturingDate));
                    statement.setDate(10, java.sql.Date.valueOf(expirationDate));
                    statement.setString(11, getExpirationStatus(expirationDate));
                    statement.setString(12, imagePath);

                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Unable to generate product ID.");
                        }
                        productId = keys.getInt(1);
                    }
                }

                String generatedTrackingNumber = String.format("FT-%06d", productId);
                try (PreparedStatement updateTracking = connection.prepareStatement(
                        "UPDATE products SET tracking_number = ? WHERE product_id = ?")) {
                    updateTracking.setString(1, generatedTrackingNumber);
                    updateTracking.setInt(2, productId);
                    updateTracking.executeUpdate();
                }

                insertActivityLog(
                    connection, "ADD", productId, productName, userId
                );

                connection.commit();
                return true;

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.out.println("ERROR ADDING PRODUCT:");
            e.printStackTrace();
            return false;
        }
    }

    private void insertActivityLog(
            Connection connection, String action, int productId,
            String productName, int userId) throws SQLException {

        String logSql =
            "INSERT INTO product_activity_logs " +
            "(action_type, product_id, product_name, user_id, performed_by, role) " +
            "SELECT ?, ?, ?, user_id, " +
            "CONCAT(first_name, ' ', last_name), role " +
            "FROM users WHERE user_id = ?";

        try (PreparedStatement ps = connection.prepareStatement(logSql)) {
            ps.setString(1, action);
            ps.setInt(2, productId);
            ps.setString(3, productName);
            ps.setInt(4, userId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Unable to record product activity. User account was not found.");
            }
        }
    }


    private void displayProduct(ResultSet resultSet) throws SQLException {

        System.out.println("----------------------------------");

        System.out.println("Product ID: "
                + resultSet.getInt("product_id"));

        System.out.println("Name: "
                + resultSet.getString("product_name"));

        System.out.println("Category: "
                + resultSet.getString("category_name"));

        System.out.println("Quantity: "
                + resultSet.getInt("quantity"));

        System.out.println("Quantity Unit: "
                + resultSet.getString("quantity_unit"));

        System.out.println("Unit of Measurement: "
                + resultSet.getString("unit_of_measurement"));

        System.out.println("Delivery Date: "
                + resultSet.getDate("delivery_date"));

        System.out.println("Delivery Company: "
                + resultSet.getString("delivery_company"));

        System.out.println("Manufacturing Date: "
                + resultSet.getDate("manufacturing_date"));

        System.out.println("Expiration Date: "
                + resultSet.getDate("expiration_date"));

        System.out.println("Status: "
                + resultSet.getString("status"));
    }

    public void viewProducts() {

        updateExpirationStatuses();

        String sql = "SELECT p.product_id, p.product_name, c.category_name, "
                + "p.quantity, p.quantity_unit, p.unit_of_measurement, "
                + "p.delivery_date, p.delivery_company, "
                + "p.manufacturing_date, p.expiration_date, p.status "
                + "FROM products p "
                + "JOIN categories c ON p.category_id = c.category_id "
                + "ORDER BY p.product_id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            boolean foundProduct = false;

            System.out.println("\n========== PRODUCT LIST ==========");

            while (resultSet.next()) {
                foundProduct = true;
                displayProduct(resultSet);
            }

            if (!foundProduct) {
                System.out.println("No products found.");
            }

            System.out.println("==================================");

        } catch (SQLException e) {
            System.out.println("Error viewing products: " + e.getMessage());
        }
    }

    public void searchProduct(String searchName) {

        updateExpirationStatuses();

        String sql = "SELECT p.product_id, p.product_name, c.category_name, "
                + "p.quantity, p.quantity_unit, p.unit_of_measurement, "
                + "p.delivery_date, p.delivery_company, "
                + "p.manufacturing_date, p.expiration_date, p.status "
                + "FROM products p "
                + "JOIN categories c ON p.category_id = c.category_id "
                + "WHERE LOWER(p.product_name) LIKE LOWER(?) "
                + "ORDER BY p.product_id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + searchName + "%");

            try (ResultSet resultSet = statement.executeQuery()) {

                boolean foundProduct = false;

                System.out.println("\n========== SEARCH RESULTS ==========");

                while (resultSet.next()) {
                    foundProduct = true;
                    displayProduct(resultSet);
                }

                if (!foundProduct) {
                    System.out.println("Product not found.");
                }

                System.out.println("====================================");
            }

        } catch (SQLException e) {
            System.out.println("Error searching products: " + e.getMessage());
        }
    }

    
    public boolean editProduct(
            int productId,
            String productName,
            String category,
            int quantity,
            String quantityUnit,
            String unitOfMeasurement,
            LocalDate deliveryDate,
            String deliveryCompany,
            LocalDate manufacturingDate,
            LocalDate expirationDate) {

        return editProductInternal(
                productId, productName, category, quantity,
                quantityUnit, unitOfMeasurement, deliveryDate,
                deliveryCompany, manufacturingDate, expirationDate,
                null, false);
    }

   
    public boolean editProduct(
            int productId,
            String productName,
            String category,
            int quantity,
            String quantityUnit,
            String unitOfMeasurement,
            LocalDate deliveryDate,
            String deliveryCompany,
            LocalDate manufacturingDate,
            LocalDate expirationDate,
            String imagePath) {

        return editProductInternal(
                productId, productName, category, quantity,
                quantityUnit, unitOfMeasurement, deliveryDate,
                deliveryCompany, manufacturingDate, expirationDate,
                imagePath, true);
    }

    // GUI overload: preserves the generated delivery tracking number and records the user.
    public boolean editProduct(
            int productId, String productName, String category, int quantity,
            String quantityUnit, String unitOfMeasurement,
            LocalDate deliveryDate, String deliveryCompany,
            LocalDate manufacturingDate, LocalDate expirationDate,
            String imagePath, String trackingNumber, int userId) {

        String sql = "UPDATE products SET "
                + "product_name = ?, "
                + "category_id = (SELECT category_id FROM categories WHERE category_name = ?), "
                + "quantity = ?, quantity_unit = ?, unit_of_measurement = ?, "
                + "delivery_date = ?, delivery_company = ?, "
                + "manufacturing_date = ?, expiration_date = ?, status = ?, "
                + "image_path = ?, delivery_tracking_number = ? "
                + "WHERE product_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setString(1, productName);
                    ps.setString(2, category);
                    ps.setInt(3, quantity);
                    ps.setString(4, quantityUnit);
                    ps.setString(5, unitOfMeasurement);
                    ps.setDate(6, java.sql.Date.valueOf(deliveryDate));
                    ps.setString(7, deliveryCompany);
                    ps.setDate(8, java.sql.Date.valueOf(manufacturingDate));
                    ps.setDate(9, java.sql.Date.valueOf(expirationDate));
                    ps.setString(10, getExpirationStatus(expirationDate));
                    ps.setString(11, imagePath);
                    ps.setString(12, trackingNumber == null || trackingNumber.trim().isEmpty() ? null : trackingNumber.trim());
                    ps.setInt(13, productId);
                    updated = ps.executeUpdate();
                }

                if (updated > 0) {
                    insertActivityLog(
                        connection, "EDIT", productId, productName, userId
                    );
                }
                connection.commit();
                return updated > 0;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.out.println("ERROR EDITING PRODUCT:");
            e.printStackTrace();
            return false;
        }
    }

    private boolean editProductInternal(
            int productId,
            String productName,
            String category,
            int quantity,
            String quantityUnit,
            String unitOfMeasurement,
            LocalDate deliveryDate,
            String deliveryCompany,
            LocalDate manufacturingDate,
            LocalDate expirationDate,
            String imagePath,
            boolean updateImage) {

        String sql = "UPDATE products SET "
                + "product_name = ?, "
                + "category_id = (SELECT category_id FROM categories "
                + "WHERE category_name = ?), "
                + "quantity = ?, "
                + "quantity_unit = ?, "
                + "unit_of_measurement = ?, "
                + "delivery_date = ?, "
                + "delivery_company = ?, "
                + "manufacturing_date = ?, "
                + "expiration_date = ?, "
                + "status = ?"
                + (updateImage ? ", image_path = ?" : "")
                + " WHERE product_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            int i = 1;

            statement.setString(i++, productName);
            statement.setString(i++, category);
            statement.setInt(i++, quantity);
            statement.setString(i++, quantityUnit);
            statement.setString(i++, unitOfMeasurement);
            statement.setDate(i++, java.sql.Date.valueOf(deliveryDate));
            statement.setString(i++, deliveryCompany);
            statement.setDate(i++, java.sql.Date.valueOf(manufacturingDate));
            statement.setDate(i++, java.sql.Date.valueOf(expirationDate));
            statement.setString(i++, getExpirationStatus(expirationDate));

            if (updateImage) {
                statement.setString(i++, imagePath);
            }

            statement.setInt(i, productId);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("ERROR UPDATING PRODUCT:");
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteProduct(int productId) {
        return deleteProduct(productId, 1);
    }

    public boolean deleteProduct(int productId, int userId) {

        String selectSql = "SELECT product_name FROM products WHERE product_id = ?";
        String deleteSql = "DELETE FROM products WHERE product_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String productName = null;

                try (PreparedStatement ps = connection.prepareStatement(selectSql)) {
                    ps.setInt(1, productId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) productName = rs.getString("product_name");
                    }
                }

                if (productName == null) {
                    connection.rollback();
                    return false;
                }

                insertActivityLog(
                    connection, "DELETE", productId, productName, userId
                );

                int deleted;
                try (PreparedStatement ps = connection.prepareStatement(deleteSql)) {
                    ps.setInt(1, productId);
                    deleted = ps.executeUpdate();
                }

                connection.commit();
                return deleted > 0;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.out.println("Error deleting product: " + e.getMessage());
            return false;
        }
    }
}
