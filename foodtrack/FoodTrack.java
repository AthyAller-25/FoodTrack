package foodtrack;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class FoodTrack {

    private static final int NEAR_EXPIRY_DAYS = 14;

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            UserDAO userDAO = new UserDAO();
            UserDAO.UserAccount account = login(input, userDAO);
            if (account == null) {
                System.out.println("Exiting FOODTRACK.");
                return;
            }

            boolean running = true;
            while (running) {
                boolean admin = account.getRole().equalsIgnoreCase("admin");

                System.out.println("\n==================================");
                System.out.println("          FOODTRACK SYSTEM");
                System.out.println("Grocery Food Inventory and Expiration Monitoring");
                System.out.println("Logged in: " + account.getUsername());
                System.out.println("Role: " + account.getRole());
                System.out.println("==================================");
                System.out.println("[1] View Products");
                System.out.println("[2] Add Product");
                System.out.println("[3] Search Product");
                System.out.println("[4] Edit Product");
                System.out.println("[5] Delete Product");
                if (admin) {
                    System.out.println("[6] User Management");
                    System.out.println("[7] Logout");
                    System.out.println("[8] Exit");
                } else {
                    System.out.println("[6] Logout");
                    System.out.println("[7] Exit");
                }

                System.out.print("Enter your choice: ");
                switch (input.nextLine().trim()) {
                    case "1": viewProducts(); break;
                    case "2": addProduct(input); break;
                    case "3": searchProduct(input); break;
                    case "4": editProduct(input); break;
                    case "5": deleteProduct(input); break;
                    case "6":
                        if (admin) userManagement(input, userDAO, account);
                        else {
                            account = login(input, userDAO);
                            if (account == null) running = false;
                        }
                        break;
                    case "7":
                        if (admin) {
                            account = login(input, userDAO);
                            if (account == null) running = false;
                        } else running = false;
                        break;
                    case "8":
                        if (admin) running = false;
                        else System.out.println("Invalid choice.");
                        break;
                    default: System.out.println("Invalid choice.");
                }
            }
            System.out.println("Thank you for using FOODTRACK!");
        }
    }

    private static UserDAO.UserAccount login(Scanner in, UserDAO dao) {
        System.out.println("\n========== FOODTRACK LOGIN ==========");
        for (int attempt = 1; attempt <= 3; attempt++) {
            System.out.print("Username (CANCEL to exit): ");
            String username = in.nextLine().trim();
            if (username.equalsIgnoreCase("CANCEL")) return null;
            if (username.isEmpty() || username.length() > 50) {
                System.out.println("Invalid username.");
                attempt--;
                continue;
            }

            System.out.print("Password (CANCEL to exit): ");
            String password = in.nextLine();
            if (password.equalsIgnoreCase("CANCEL")) return null;
            if (password.trim().isEmpty() || password.length() > 255) {
                System.out.println("Invalid password.");
                attempt--;
                continue;
            }

            UserDAO.UserAccount account = dao.authenticate(username, password);
            if (account != null) {
                System.out.println("Login successful! Welcome, " + account.getUsername() + "!");
                return account;
            }
            System.out.println("Invalid username/password or inactive account.");
            System.out.println("Attempts remaining: " + (3 - attempt));
        }
        System.out.println("Maximum login attempts reached.");
        return null;
    }

    private static void userManagement(Scanner in, UserDAO dao, UserDAO.UserAccount account) {
        if (!account.getRole().equalsIgnoreCase("admin")) {
            System.out.println("Access denied. Administrator only.");
            return;
        }
        boolean managing = true;
        while (managing) {
            System.out.println("\n========== USER MANAGEMENT ==========");
            System.out.println("[1] View All Users");
            System.out.println("[2] Add New User");
            System.out.println("[3] Deactivate User");
            System.out.println("[4] Reactivate User");
            System.out.println("[5] Delete User");
            System.out.println("[0] Back");
            System.out.print("Enter choice: ");
            switch (in.nextLine().trim()) {
                case "1": dao.viewUsers(); break;
                case "2":
                    String username = readText(in, "Username: ");
                    if (username == null) break;
                    String password = readText(in, "Password: ");
                    if (password == null) break;
                    System.out.print("Role (1 Admin / 2 Personnel): ");
                    String roleChoice = in.nextLine().trim();
                    String role = roleChoice.equals("1") ? "admin"
                            : roleChoice.equals("2") ? "personnel" : null;
                    if (role == null) System.out.println("Invalid role.");
                    else if (dao.addUser(username, password, role))
                        System.out.println("User account created successfully!");
                    else System.out.println("Unable to create account.");
                    break;
                case "3": changeUserStatus(in, dao, account, "Inactive"); break;
                case "4": changeUserStatus(in, dao, account, "Active"); break;
                case "5":
                    dao.viewUsers();
                    int deleteId = readId(in, "User ID to delete (0 to cancel): ");
                    if (deleteId > 0) {
                        System.out.print("Type YES to confirm: ");
                        if (in.nextLine().trim().equals("YES")) {
                            System.out.println(dao.deleteUser(deleteId, account.getUserId())
                                    ? "User deleted." : "Unable to delete user.");
                        }
                    }
                    break;
                case "0": managing = false; break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    private static void changeUserStatus(Scanner in, UserDAO dao,
            UserDAO.UserAccount account, String status) {
        dao.viewUsers();
        int id = readId(in, "User ID (0 to cancel): ");
        if (id > 0) {
            System.out.println(dao.changeUserStatus(id, status, account.getUserId())
                    ? "User status changed to " + status + "."
                    : "Unable to update user.");
        }
    }

    public static void addProduct(Scanner in) {
        System.out.println("\n===== ADD PRODUCT =====");
        String name = readText(in, "Product name: ");
        if (name == null) return;
        String category = selectCategory(in);
        if (category == null) return;
        int quantity = readId(in, "Quantity (0 to cancel): ");
        if (quantity <= 0) return;
        String quantityUnit = selectQuantityUnit(in);
        if (quantityUnit == null) return;
        String measurement = readText(in, "Unit of Measurement (e.g., 500 g, 1 kg, 1 L): ");
        if (measurement == null || measurement.length() > 30) {
            System.out.println("Unit of measurement must be 1 to 30 characters.");
            return;
        }
        LocalDate delivery = readDate(in, "Delivery date (YYYY-MM-DD): ");
        if (delivery == null) return;
        String company = readText(in, "Delivery company: ");
        if (company == null) return;
        LocalDate manufacturing = readDate(in, "Manufacturing date (YYYY-MM-DD): ");
        if (manufacturing == null) return;
        LocalDate expiration = readExpirationDate(in, manufacturing);
        if (expiration == null) return;

        boolean ok = new ProductDAO().addProduct(name, category, quantity,
                quantityUnit, measurement, delivery, company, manufacturing, expiration);
        System.out.println(ok ? "Product added successfully!" : "Failed to add product.");
        if (ok) System.out.println("Expiration Status: " + getExpirationStatus(expiration));
    }

    public static void editProduct(Scanner in) {
        System.out.println("\n===== EDIT PRODUCT =====");
        viewProducts();
        int id = readId(in, "Product ID to edit (0 to cancel): ");
        if (id <= 0) return;
        String name = readText(in, "New product name: ");
        if (name == null) return;
        String category = selectCategory(in);
        if (category == null) return;
        int quantity = readId(in, "New quantity (0 to cancel): ");
        if (quantity <= 0) return;
        String quantityUnit = selectQuantityUnit(in);
        if (quantityUnit == null) return;
        String measurement = readText(in, "Unit of Measurement (e.g., 500 g, 1 kg, 1 L): ");
        if (measurement == null || measurement.length() > 30) {
            System.out.println("Unit of measurement must be 1 to 30 characters.");
            return;
        }
        LocalDate delivery = readDate(in, "Delivery date (YYYY-MM-DD): ");
        if (delivery == null) return;
        String company = readText(in, "Delivery company: ");
        if (company == null) return;
        LocalDate manufacturing = readDate(in, "Manufacturing date (YYYY-MM-DD): ");
        if (manufacturing == null) return;
        LocalDate expiration = readExpirationDate(in, manufacturing);
        if (expiration == null) return;

        boolean ok = new ProductDAO().editProduct(id, name, category, quantity,
                quantityUnit, measurement, delivery, company, manufacturing, expiration);
        System.out.println(ok ? "Product updated successfully!" : "Product was not updated.");
    }

    public static void viewProducts() {
        new ProductDAO().viewProducts();
    }

    public static void searchProduct(Scanner in) {
        String search = readText(in, "Enter product name to search: ");
        if (search != null) new ProductDAO().searchProduct(search);
    }

    public static void deleteProduct(Scanner in) {
        viewProducts();
        int id = readId(in, "Product ID to delete (0 to cancel): ");
        if (id <= 0) return;
        System.out.print("Confirm deletion (Y/N): ");
        if (in.nextLine().trim().equalsIgnoreCase("Y")) {
            System.out.println(new ProductDAO().deleteProduct(id)
                    ? "Product deleted successfully!" : "Product was not deleted.");
        } else System.out.println("Deletion cancelled.");
    }

    private static String readText(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt + " (CANCEL to stop): ");
            String value = in.nextLine().trim();
            if (value.equalsIgnoreCase("CANCEL")) return null;
            if (!value.isEmpty()) return value;
            System.out.println("This field cannot be empty.");
        }
    }

    private static int readId(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = in.nextLine().trim();
            if (value.equals("0") || value.equalsIgnoreCase("CANCEL")) return -1;
            try {
                int number = Integer.parseInt(value);
                if (number > 0) return number;
            } catch (NumberFormatException ignored) { }
            System.out.println("Enter a valid positive whole number, or 0 to cancel.");
        }
    }

    private static String selectCategory(Scanner in) {
        String[] values = {"Fruits & Vegetables", "Meat & Poultry", "Seafood",
            "Dairy", "Bakery & Grains", "Canned & Packed Goods", "Snacks & Sweets",
            "Baking Ingredients", "Condiments & Seasonings", "Beverages"};
        return selectOption(in, "FOOD CATEGORIES", "Select category", values);
    }

    private static String selectQuantityUnit(Scanner in) {
        String[] values = {"Piece", "Box", "Pack", "Bottle", "Can",
            "Carton", "Sack", "Jar", "Tray", "Tub"};
        return selectOption(in, "QUANTITY UNIT", "Select quantity unit", values);
    }


    private static String selectOption(Scanner in, String title, String prompt, String[] values) {
        while (true) {
            System.out.println("\n===== " + title + " =====");
            for (int i = 0; i < values.length; i++)
                System.out.println("[" + (i + 1) + "] " + values[i]);
            System.out.println("[0] Cancel");
            System.out.print(prompt + ": ");
            String choice = in.nextLine().trim();
            if (choice.equals("0")) return null;
            try {
                int index = Integer.parseInt(choice) - 1;
                if (index >= 0 && index < values.length) return values[index];
            } catch (NumberFormatException ignored) { }
            System.out.println("Invalid selection.");
        }
    }

    private static LocalDate readDate(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt + " (CANCEL to stop): ");
            String value = in.nextLine().trim();
            if (value.equalsIgnoreCase("CANCEL")) return null;
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date. Use YYYY-MM-DD.");
            }
        }
    }

    private static LocalDate readExpirationDate(Scanner in, LocalDate manufacturing) {
        while (true) {
            LocalDate expiration = readDate(in, "Expiration date (YYYY-MM-DD)");
            if (expiration == null) return null;
            if (expiration.isBefore(manufacturing))
                System.out.println("Expiration date cannot be earlier than manufacturing date.");
            else return expiration;
        }
    }

    public static String getExpirationStatus(LocalDate expiration) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), expiration);
        if (days <= 0) return "Expired";
        if (days <= NEAR_EXPIRY_DAYS) return "Near Expiry";
        return "Normal";
    }
}
