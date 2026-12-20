package foodtrack;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAO {

    public static class UserAccount {
        private final int userId;
        private final String firstName;
        private final String lastName;
        private final String username;
        private final String role;

        public UserAccount(
                int userId, String firstName, String lastName,
                String username, String role) {
            this.userId = userId;
            this.firstName = firstName;
            this.lastName = lastName;
            this.username = username;
            this.role = role;
        }

        
        public UserAccount(int userId, String username, String role) {
            this(userId, username, "", username, role);
        }

        public int getUserId() { return userId; }
        public String getFirstName() { return firstName; }
        public String getLastName() { return lastName; }
        public String getUsername() { return username; }
        public String getRole() { return role; }

        public String getFullName() {
            String fullName = ((firstName == null ? "" : firstName) + " "
                    + (lastName == null ? "" : lastName)).trim();
            return fullName.isEmpty() ? username : fullName;
        }
    }

    public UserAccount authenticate(String username, String password) {
        String sql = "SELECT user_id, first_name, last_name, username, role "
                + "FROM users WHERE username = ? AND password = ? "
                + "AND status = 'Active'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setString(2, password);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return new UserAccount(
                        rs.getInt("user_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("username"),
                        rs.getString("role")
                    );
                }
            }
        } catch (SQLException e) {
            System.out.println("Login database error: " + e.getMessage());
        }
        return null;
    }

    public void viewUsers() {
        String sql = "SELECT user_id, first_name, last_name, username, role, status "
                + "FROM users ORDER BY user_id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            System.out.println("\\n================ USER ACCOUNTS ================");
            System.out.printf("%-8s %-16s %-16s %-20s %-14s %-10s%n",
                    "User ID", "First Name", "Last Name", "Username", "Role", "Status");

            while (rs.next()) {
                System.out.printf("%-8d %-16s %-16s %-20s %-14s %-10s%n",
                    rs.getInt("user_id"), rs.getString("first_name"),
                    rs.getString("last_name"), rs.getString("username"),
                    rs.getString("role"), rs.getString("status"));
            }
        } catch (SQLException e) {
            System.out.println("Error viewing users: " + e.getMessage());
        }
    }

    
    public boolean addUser(String username, String password, String role) {
        return addUser("Console", "User", username, password, role);
    }

    public boolean addUser(
            String firstName, String lastName,
            String username, String password, String role) {

        if (firstName == null || firstName.trim().isEmpty()
                || firstName.length() > 50
                || lastName == null || lastName.trim().isEmpty()
                || lastName.length() > 50) {
            System.out.println("Invalid first name or last name.");
            return false;
        }

        if (username == null || username.length() < 3
                || username.length() > 50
                || !username.matches("[A-Za-z0-9._]+")) {
            System.out.println("Invalid username.");
            return false;
        }

        if (password == null || password.trim().length() < 6
                || password.length() > 255) {
            System.out.println("Invalid password.");
            return false;
        }

        if (!"admin".equalsIgnoreCase(role)
                && !"personnel".equalsIgnoreCase(role)) {
            System.out.println("Invalid role.");
            return false;
        }

        String sql = "INSERT INTO users "
                + "(first_name, last_name, username, password, role, status) "
                + "VALUES (?, ?, ?, ?, ?, 'Active')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, firstName.trim());
            statement.setString(2, lastName.trim());
            statement.setString(3, username.trim());
            statement.setString(4, password);
            statement.setString(5, role.toLowerCase());

            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            System.out.println("Error adding user: " + e.getMessage());
            return false;
        }
    }

    public boolean changeUserStatus(
            int userId, String status, int currentUserId) {

        if (userId <= 0 || userId == currentUserId) {
            System.out.println("You cannot change your own account status.");
            return false;
        }
        if (!"Active".equals(status) && !"Inactive".equals(status)) return false;

        String sql = "UPDATE users SET status = ? WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setInt(2, userId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            System.out.println("Error updating user status: " + e.getMessage());
            return false;
        }
    }

    public boolean deleteUser(int userId, int currentUserId) {
        if (userId <= 0 || userId == currentUserId) {
            System.out.println("You cannot delete your own account.");
            return false;
        }

        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            System.out.println("Error deleting user: " + e.getMessage());
            return false;
        }
    }
}
