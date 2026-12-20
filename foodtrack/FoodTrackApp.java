package foodtrack;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.AbstractCellEditor;
import raven.toast.Notifications;
import com.formdev.flatlaf.FlatIntelliJLaf;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.filechooser.FileNameExtensionFilter;


public class FoodTrackApp extends JFrame {

    private final ProductDAO productDAO = new ProductDAO();
    private final UserDAO userDAO = new UserDAO();

    private UserDAO.UserAccount account;

    private final Color DARK_GREEN = new Color(10, 65, 52);
    private final Color GREEN = new Color(31, 135, 99);
    private final Color BG = new Color(246, 249, 247);
    private final Color TEXT = new Color(35, 55, 48);
    private final Color BORDER = new Color(225, 233, 228);

    private JPanel content;
    private JTable productTable;
    private JTable userTable;

    private JTextField searchField;
    private JComboBox<String> categoryFilter;
    private JComboBox<String> statusFilter;
    private Runnable productReload;
    private String selectedImagePath = null;

    public FoodTrackApp() {
        Notifications.getInstance().setJFrame(this);
        showLogin();
    }

    public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> {
        FlatIntelliJLaf.setup();
        new FoodTrackApp();
    });
}

    private void showLogin() {

        setTitle("FoodTrack - Login");
        setSize(480, 550);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel background = new JPanel(new GridBagLayout());
        background.setBackground(BG);

        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
            new LineBorder(BORDER),
            new EmptyBorder(35, 40, 35, 40)
        ));

        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel("FoodTrack");
        logo.setFont(new Font("SansSerif", Font.BOLD, 32));
        logo.setForeground(DARK_GREEN);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel(
            "Grocery Inventory and Expiration Monitoring"
        );
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(Color.GRAY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();

        styleField(username);
        styleField(password);

  
    username.setAlignmentX(Component.CENTER_ALIGNMENT);
    username.setMaximumSize(new Dimension(350, 40));

   
    JPanel passwordPanel = new JPanel(new BorderLayout(5, 0));
    passwordPanel.setOpaque(false);
    passwordPanel.setMaximumSize(new Dimension(350, 40));
    passwordPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

    JButton showPassword = createPasswordToggleButton(password);

    passwordPanel.add(password, BorderLayout.CENTER);
    passwordPanel.add(showPassword, BorderLayout.EAST);

        JButton login = createButton("SIGN IN", GREEN);

        login.setAlignmentX(Component.CENTER_ALIGNMENT);
        login.setMaximumSize(new Dimension(350, 45));

        card.add(logo);
        card.add(Box.createVerticalStrut(8));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(35));

        JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(usernameLabel);
        card.add(Box.createVerticalStrut(7));
        card.add(username);

        card.add(Box.createVerticalStrut(18));

        card.add(passwordLabel);
        card.add(Box.createVerticalStrut(7));
        card.add(passwordPanel);

        card.add(Box.createVerticalStrut(25));
        card.add(login);

        background.add(card);
        setContentPane(background);

        Runnable loginAction = () -> {

            String user = username.getText().trim();
            String pass = new String(password.getPassword());

            if (user.isEmpty() || pass.isEmpty()) {
                message("Please enter your username and password.");
                return;
            }

            account = userDAO.authenticate(user, pass);

            if (account == null) {
                error("Invalid username/password or inactive account.");
                password.setText("");
                return;
            }

            showMain();
        };

        login.addActionListener(e -> loginAction.run());
        password.addActionListener(e -> loginAction.run());

        setVisible(true);
    }

    private void showMain() {

        setTitle("FoodTrack - Grocery Inventory and Expiration Monitoring System");
        setSize(1350, 800);
        setMinimumSize(new Dimension(1050, 650));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);

        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBackground(DARK_GREEN);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel(
            "<html><div style='color:white;font-size:25px'>" +
            "<b>FoodTrack</b></div>" +
            "<div style='color:#cce5d9;font-size:10px'>" +
            "Grocery Inventory and Expiration Monitoring System</div></html>"
        );

        brand.setName("sidebarBrand");
        brand.setBorder(new EmptyBorder(28, 20, 35, 10));
        sidebar.add(brand);

        addNav(sidebar, "Dashboard");
        addNav(sidebar, "Products");
        addNav(sidebar, "Inventory");
        addNav(sidebar, "Expirations");

        if (account.getRole().equalsIgnoreCase("admin")) {
        addNav(sidebar, "Reports");
        addNav(sidebar, "Activity Logs");
        addNav(sidebar, "User Management");
}

        sidebar.add(Box.createVerticalGlue());

        addNav(sidebar, "Logout");


        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setBackground(Color.WHITE);
        topbar.setBorder(new EmptyBorder(18, 25, 18, 25));

        JLabel userLabel = new JLabel(
            "Logged in as: " + account.getFullName() +
            " (" + account.getUsername() + ")  |  " + account.getRole()
        );

        userLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        topbar.add(userLabel, BorderLayout.EAST);


        content = new JPanel(new BorderLayout());
        content.setBackground(BG);

        JPanel right = new JPanel(new BorderLayout());
        right.add(topbar, BorderLayout.NORTH);
        right.add(content, BorderLayout.CENTER);

        JLayeredPane layeredPane = new JLayeredPane();
        layeredPane.setLayout(null);
        layeredPane.setOpaque(true);
        layeredPane.setBackground(BG);

        layeredPane.add(right, JLayeredPane.DEFAULT_LAYER);

        final int expandedWidth = 230;
        final int collapsedWidth = 64;
        final int[] visibleWidth = {collapsedWidth};
        final boolean[] shouldExpand = {false};

        sidebar.setPreferredSize(new Dimension(expandedWidth, 0));
        sidebar.setMinimumSize(new Dimension(collapsedWidth, 0));
        sidebar.setBounds(0, 0, collapsedWidth, getHeight());
        layeredPane.add(sidebar, JLayeredPane.PALETTE_LAYER);

        updateSidebarPresentation(sidebar, false);

        layeredPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int height = layeredPane.getHeight();
                int pageWidth = layeredPane.getWidth() - visibleWidth[0];

                sidebar.setBounds(
                    0, 0,
                    visibleWidth[0],
                    height
                );

                right.setBounds(
                    visibleWidth[0], 0,
                    Math.max(0, pageWidth),
                    height
                );
            }
        });

        Timer sidebarAnimation = new Timer(12, e -> {
            int targetWidth = shouldExpand[0]
                ? expandedWidth
                : collapsedWidth;

            int step = 18;

            if (visibleWidth[0] < targetWidth) {
                visibleWidth[0] = Math.min(
                    visibleWidth[0] + step,
                    targetWidth
                );
            } else if (visibleWidth[0] > targetWidth) {
                visibleWidth[0] = Math.max(
                    visibleWidth[0] - step,
                    targetWidth
                );
            }

            int height = layeredPane.getHeight();

            sidebar.setBounds(
                0, 0,
                visibleWidth[0],
                height
            );

            right.setBounds(
                visibleWidth[0], 0,
                Math.max(0, layeredPane.getWidth() - visibleWidth[0]),
                height
            );

            sidebar.revalidate();
            sidebar.repaint();
            right.revalidate();

            if (visibleWidth[0] == targetWidth) {
                ((Timer) e.getSource()).stop();
            }
        });

        Runnable expandSidebar = () -> {
            if (!shouldExpand[0]) {
                shouldExpand[0] = true;
                updateSidebarPresentation(sidebar, true);
            }

            if (!sidebarAnimation.isRunning()) {
                sidebarAnimation.start();
            }
        };

        Runnable collapseSidebar = () -> {
            if (shouldExpand[0]) {
                shouldExpand[0] = false;
                updateSidebarPresentation(sidebar, false);
            }

            if (!sidebarAnimation.isRunning()) {
                sidebarAnimation.start();
            }
        };

       
        AWTEventListener sidebarHoverListener = event -> {
            if (!(event instanceof MouseEvent)) {
                return;
            }

            MouseEvent mouseEvent = (MouseEvent) event;

            if (mouseEvent.getID() != MouseEvent.MOUSE_MOVED
                    && mouseEvent.getID() != MouseEvent.MOUSE_DRAGGED
                    && mouseEvent.getID() != MouseEvent.MOUSE_ENTERED) {
                return;
            }

            if (!(mouseEvent.getSource() instanceof Component)) {
                return;
            }

            Component source = (Component) mouseEvent.getSource();

            Window sourceWindow = source instanceof Window
                ? (Window) source
                : SwingUtilities.getWindowAncestor(source);

            if (sourceWindow != FoodTrackApp.this) {
                return;
            }

            try {
                Point point = SwingUtilities.convertPoint(
                    source,
                    mouseEvent.getPoint(),
                    layeredPane
                );

                if (point.x >= 0 && point.x <= visibleWidth[0]) {
                    expandSidebar.run();
                } else {
                    collapseSidebar.run();
                }
            } catch (IllegalArgumentException ignored) {
               
            }
        };

        Toolkit.getDefaultToolkit().addAWTEventListener(
            sidebarHoverListener,
            AWTEvent.MOUSE_EVENT_MASK
                | AWTEvent.MOUSE_MOTION_EVENT_MASK
        );

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                Toolkit.getDefaultToolkit().removeAWTEventListener(
                    sidebarHoverListener
                );
                sidebarAnimation.stop();
            }
        });

        root.add(layeredPane, BorderLayout.CENTER);
        setContentPane(root);

        showDashboard();

        setVisible(true);
    }


    private void addNav(JPanel sidebar, String name) {

        String icon = navIconFor(name);

       JButton button = new JButton(icon + "   " + name);

        if (name.equals("Logout")) {
        button.setBackground(new Color(190, 54, 61));
        } else {
        button.setBackground(DARK_GREEN);
    }
        
        button.putClientProperty("navFullText", icon + "   " + name);
        button.putClientProperty("navIconText", icon);

        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(15, 18, 15, 10));
        button.setMaximumSize(new Dimension(230, 52));
        button.setPreferredSize(new Dimension(230, 52));

        button.addActionListener(e -> {
            switch (name) {
                case "Dashboard":
                    showDashboard();
                    break;
                case "Products":
                    showProducts();
                    break;
                case "Inventory":
                    showInventory();
                    break;
                case "Expirations":
                    showExpirations();
                    break;
                case "Reports":
                    showReports();
                    break;
                case "Activity Logs":
                    if (account.getRole().equalsIgnoreCase("admin")) {
                        showActivityLogs();
                    }
                    break;
                case "User Management":
                    if (account.getRole().equalsIgnoreCase("admin")) {
                        showUserManagement();
                    }
                    break;
                case "Logout":
                    logout();
                    break;
            }
        });

        sidebar.add(button);
    }

    private String navIconFor(String name) {
        switch (name) {
            case "Dashboard": return "\u2302";
            case "Products": return "\u25A3";
            case "Inventory": return "\u25A4";
            case "Expirations": return "\u25F7";
            case "Reports": return "\u25A8";
            case "User Management": return "\u2659";
            case "Activity Logs": return "\uD83D\uDCC1";
            case "Logout": return "\u21E5";
            default: return "\u2022";
        }
    }

    private void updateSidebarPresentation(JPanel sidebar, boolean expanded) {

        for (Component component : sidebar.getComponents()) {

            if (component instanceof JButton) {
                JButton button = (JButton) component;

                String fullText = (String) button.getClientProperty("navFullText");
                String iconText = (String) button.getClientProperty("navIconText");

                if (expanded) {
                    button.setText(fullText);
                    button.setHorizontalAlignment(SwingConstants.LEFT);
                    button.setBorder(new EmptyBorder(15, 18, 15, 10));
                } else {
                    button.setText(iconText);
                    button.setHorizontalAlignment(SwingConstants.CENTER);
                    button.setBorder(new EmptyBorder(15, 5, 15, 5));
                }

                button.setMaximumSize(
                    new Dimension(expanded ? 230 : 64, 52)
                );
                button.setPreferredSize(
                    new Dimension(expanded ? 230 : 64, 52)
                );

            } else if (component instanceof JLabel
                    && "sidebarBrand".equals(component.getName())) {

                JLabel brand = (JLabel) component;

                if (expanded) {
                    brand.setText(
                        "<html><div style='color:white;font-size:25px;text-align:center'>" +
                        "<b>FoodTrack</b></div>" +
                        "<div style='color:#cce5d9;font-size:10px;text-align:center'>" +
                        "Grocery Inventory and Expiration Monitoring System</div></html>"
                    );
                    brand.setHorizontalAlignment(SwingConstants.LEFT);
                    brand.setBorder(new EmptyBorder(28, 20, 35, 10));
                } else {
                    brand.setText(
                        "<html><div style='color:white;font-size:25px'>" +
                        "<b>F</b></div></html>"
                    );
                    brand.setHorizontalAlignment(SwingConstants.CENTER);
                    brand.setBorder(new EmptyBorder(28, 5, 35, 5));
                }
            }
        }

        sidebar.revalidate();
        sidebar.repaint();
    }

    private void preparePage(String title, String description) {

        content.removeAll();

        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setBackground(BG);
        page.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 27));
        titleLabel.setForeground(TEXT);

        JLabel descLabel = new JLabel(description);
        descLabel.setForeground(Color.GRAY);

        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(5));
        heading.add(descLabel);

        page.add(heading, BorderLayout.NORTH);

        content.add(page, BorderLayout.CENTER);
    }

    private JPanel getPage() {
        return (JPanel) content.getComponent(0);
    }


    private void showDashboard() {

        preparePage(
            "Dashboard",
            "Overview of your grocery inventory."
        );

        JPanel page = getPage();

        try {

            int total = getCount("SELECT COUNT(*) FROM products");

            int normal = getCount(
                "SELECT COUNT(*) FROM products WHERE status='Normal'"
            );

            int near = getCount(
                "SELECT COUNT(*) FROM products WHERE status='Near Expiry'"
            );

            int expired = getCount(
                "SELECT COUNT(*) FROM products WHERE status='Expired'"
            );

            int low = getCount(
                "SELECT COUNT(*) FROM products WHERE quantity<=5"
            );

            JPanel cards = new JPanel(new GridLayout(1, 5, 12, 0));
            cards.setOpaque(false);

           
            cards.add(createCard("Total Products", total,
            new Color(231, 244, 251), new Color(48, 130, 177)));

            cards.add(createCard("Normal", normal,
            new Color(232, 248, 239), GREEN));

            cards.add(createCard("Near Expiry", near,
                new Color(255, 248, 226), new Color(195, 140, 30)));

            cards.add(createCard("Expired", expired,
                new Color(253, 235, 235), new Color(190, 54, 61)));

            cards.add(createCard("Low Stock", low,
                new Color(241, 239, 250), new Color(104, 81, 163)));

            page.add(cards, BorderLayout.NORTH);

            JPanel lower = new JPanel(new BorderLayout(0, 12));
            lower.setBackground(new Color(232,248,239));
            lower.setBorder(new CompoundBorder(
                new LineBorder(BORDER),
                new EmptyBorder(18, 18, 18, 18)
            ));

            JLabel heading = new JLabel("Recent Products");
            heading.setFont(new Font("SansSerif", Font.BOLD, 17));

            lower.add(heading, BorderLayout.NORTH);

            JTable table = new JTable();
            styleTable(table);

            loadProductTable(table, "", "All Categories", "All Status");

            lower.add(new JScrollPane(table), BorderLayout.CENTER);

            page.add(lower, BorderLayout.CENTER);

        } catch (Exception e) {
            error(e.getMessage());
        }

        refresh();
    }

    private int getCount(String sql) throws SQLException {

        try (
            Connection con = DatabaseConnection.getConnection();
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql)
        ) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        return 0;
    }

    private JPanel createCard(
        String title, int value, Color background, Color accent
    ) {

        JPanel card = new JPanel(new BorderLayout(0, 15));
        card.setBackground(background);
        card.setBorder(new EmptyBorder(18, 15, 18, 15));

        JLabel name = new JLabel(title);
        name.setForeground(accent);
        name.setFont(new Font("SansSerif", Font.BOLD, 13));

        JLabel number = new JLabel(String.valueOf(value));
        number.setForeground(TEXT);
        number.setFont(new Font("SansSerif", Font.BOLD, 29));

        card.add(name, BorderLayout.NORTH);
        card.add(number, BorderLayout.CENTER);

        return card;
    }
    
    private void showProducts() {

        preparePage(
            "Products",
            "Add, search, edit, and manage grocery products."
        );

        JPanel page = getPage();

        JPanel panel = createPanel();
        panel.setLayout(new BorderLayout(0, 12));
        panel.setBackground(new Color(232,248,239));
        panel.setLayout(new BorderLayout(0,12));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.setOpaque(false);

        searchField = new JTextField(15);
        searchField.setToolTipText("Search product name");

        categoryFilter = new JComboBox<>();

        statusFilter = new JComboBox<>(new String[]{
            "All Status", "Normal", "Near Expiry", "Expired"
        });

        // Unicode magnifying-glass: U+1F50D (🔍)
        String magnifyingGlass = new String(Character.toChars(0x1F50D));
        JButton search = createButton(magnifyingGlass, GREEN);
        search.setToolTipText("Search");

        // Use a font that actually contains U+1F50D on this computer.
        Font searchIconFont = new Font("Segoe UI Symbol", Font.PLAIN, 22);
        if (!searchIconFont.canDisplay(0x1F50D)) {
            searchIconFont = new Font("Segoe UI Emoji", Font.PLAIN, 22);
        }
        if (!searchIconFont.canDisplay(0x1F50D)) {
            searchIconFont = new Font("Dialog", Font.PLAIN, 22);
        }
        search.setFont(searchIconFont);
        search.setHorizontalAlignment(SwingConstants.CENTER);
        search.setHorizontalTextPosition(SwingConstants.CENTER);
        search.setMargin(new Insets(0, 0, 0, 0));
        search.setBorder(new EmptyBorder(2, 2, 2, 2));
        search.setPreferredSize(new Dimension(48, 38));
        search.setMinimumSize(new Dimension(48, 38));

        JButton clear = createButton("Clear", Color.GRAY);
        JButton add = createButton("+ Add Product", GREEN);

        loadCategories(categoryFilter, true);

        filters.add(searchField);
        filters.add(categoryFilter);
        filters.add(statusFilter);
        filters.add(search);
        filters.add(clear);
        filters.add(add);

        panel.add(filters, BorderLayout.NORTH);

        productTable = new JTable();
        styleTable(productTable);

        panel.add(new JScrollPane(productTable), BorderLayout.CENTER);

        Runnable load = () -> loadProductTable(
            productTable,
            searchField.getText(),
            (String) categoryFilter.getSelectedItem(),
            (String) statusFilter.getSelectedItem()
        );

        // The row action buttons use this to refresh the current filtered list.
        productReload = load;

        search.addActionListener(e -> load.run());

        searchField.getDocument().addDocumentListener(
            new javax.swing.event.DocumentListener() {

                private void updateSearch() {
                    load.run();
                }

                @Override
                public void insertUpdate(javax.swing.event.DocumentEvent e) {
                    updateSearch();
                }

                @Override
                public void removeUpdate(javax.swing.event.DocumentEvent e) {
                    updateSearch();
                }

                @Override
                public void changedUpdate(javax.swing.event.DocumentEvent e) {
                    updateSearch();
                }
            }
        );

        searchField.addActionListener(e -> load.run());
        categoryFilter.addActionListener(e -> load.run());
        statusFilter.addActionListener(e -> load.run());

        clear.addActionListener(e -> {
            searchField.setText("");
            categoryFilter.setSelectedIndex(0);
            statusFilter.setSelectedIndex(0);
            load.run();
        });

        add.addActionListener(e -> productDialog(null, load));

        load.run();

        page.add(panel, BorderLayout.CENTER);

        refresh();
    }


    private void loadProductTable(
        JTable table,
        String search,
        String category,
        String status
    ) {

        String sql =
        "SELECT p.product_id, p.product_name, c.category_name, " +
        "p.quantity, p.quantity_unit, p.unit_of_measurement, p.delivery_date, " +
        "p.delivery_company, p.manufacturing_date, " +
        "p.expiration_date, p.status, p.delivery_tracking_number, p.tracking_number, p.image_path " +
        "FROM products p " +
        "JOIN categories c ON p.category_id=c.category_id " +
        "WHERE 1=1";

        if (search != null && !search.trim().isEmpty()) {
            sql += " AND LOWER(p.product_name) LIKE ?";
        }

        if (category != null && !category.equals("All Categories")) {
            sql += " AND c.category_name=?";
        }

        if (status != null && !status.equals("All Status")) {
            sql += " AND p.status=?";
        }

        sql += " ORDER BY p.expiration_date ASC";

        boolean showActions = table == productTable;

        String[] columns = {
            "Product Number", "Delivery Tracking Number", "Product Name", "Category",
            "Quantity", "Quantity Unit", "Unit of Measurement",
            "Delivery Date", "Delivery Company", "Manufacturing Date",
            "Expiration Date", "Status", "Product Number Data", "Image Data"
        };
        if (showActions) {
            columns = new String[]{
                "Product Number", "Delivery Tracking Number", "Product Name", "Category",
                "Quantity", "Quantity Unit", "Unit of Measurement",
                "Delivery Date", "Delivery Company", "Manufacturing Date",
                "Expiration Date", "Status", "Edit", "Delete",
                "Product Number Data", "Image Data"
            };
        }

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Only the Edit and Delete action cells are editable so JTable
                // can activate their button cell editors. Product data stays read-only.
                return showActions && column >= 12 && column <= 13;
            }
        };

        try (
            Connection con = DatabaseConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)
        ) {

            int i = 1;

            if (search != null && !search.trim().isEmpty()) {
                ps.setString(i++, "%" + search.trim().toLowerCase() + "%");
            }

            if (category != null && !category.equals("All Categories")) {
                ps.setString(i++, category);
            }

            if (status != null && !status.equals("All Status")) {
                ps.setString(i++, status);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Object[] rowData = {
                        rs.getInt("product_id"),
                        rs.getString("delivery_tracking_number"),
                        rs.getString("product_name"),
                        rs.getString("category_name"),
                        rs.getInt("quantity"),
                        rs.getString("quantity_unit"),
                        rs.getString("unit_of_measurement"),
                        rs.getDate("delivery_date"),
                        rs.getString("delivery_company"),
                        rs.getDate("manufacturing_date"),
                        rs.getDate("expiration_date"),
                        rs.getString("status"),
                        rs.getString("tracking_number"),
                        rs.getString("image_path")
                    };

                    if (showActions) {
                        rowData = new Object[]{
                            rowData[0], rowData[1], rowData[2], rowData[3],
                            rowData[4], rowData[5], rowData[6], rowData[7],
                            rowData[8], rowData[9], rowData[10], rowData[11],
                            "Edit", "Delete", rowData[12], rowData[13]
                        };
                    }

                    model.addRow(rowData);
                }
            }

            table.setModel(model);
            styleTable(table);

// Allow horizontal scrolling instead of squeezing columns.
            table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);


            int trackingColumn = showActions ? 14 : 12;

// Display the generated Product Number (FT-000001) instead of the numeric database ID.
table.getColumnModel().getColumn(0)
        .setCellRenderer(new TrackingNumberRenderer(trackingColumn));

// Hide Tracking Data column.
table.removeColumn(
        table.getColumnModel().getColumn(trackingColumn)
);

// Keep Image column visible.
int imageViewColumn = table.getColumnCount() - 1;

table.getColumnModel().getColumn(imageViewColumn)
        .setHeaderValue("Image");

table.getColumnModel().getColumn(imageViewColumn)
        .setCellRenderer(new ImageRenderer());

table.setRowHeight(65);

// Edit and Delete buttons.
if (showActions) {

    table.getColumnModel().getColumn(12).setPreferredWidth(85);
    table.getColumnModel().getColumn(13).setPreferredWidth(85);

    table.getColumnModel().getColumn(12).setCellRenderer(
        new ProductButtonRenderer(new Color(60, 110, 160))
    );
    table.getColumnModel().getColumn(13).setCellRenderer(
        new ProductButtonRenderer(new Color(190, 54, 61))
    );

    table.getColumnModel().getColumn(12)
            .setCellEditor(new ProductButtonEditor(table, "Edit"));

    table.getColumnModel().getColumn(13)
            .setCellEditor(new ProductButtonEditor(table, "Delete"));
}

// Automatically adjust columns based on their headers and values.
            adjustProductColumnWidths(table);

            // Keep the Image column readable after automatic width adjustment.
            table.getColumnModel().getColumn(imageViewColumn)
                    .setPreferredWidth(90);
            table.setRowHeight(65);

        } catch (Exception e) {
            error("Unable to load products:\n" + e.getMessage());
        }
    }
private void adjustProductColumnWidths(JTable table) {

    FontMetrics headerMetrics = table.getTableHeader()
            .getFontMetrics(table.getTableHeader().getFont());

    FontMetrics cellMetrics = table.getFontMetrics(table.getFont());

    for (int column = 0; column < table.getColumnCount(); column++) {

        int width = 0;

        String header = table.getColumnName(column);

        // Measure the complete column header.
        width = headerMetrics.stringWidth(header) + 30;

        // Measure the actual cell values.
        for (int row = 0; row < table.getRowCount(); row++) {

            Object value = table.getValueAt(row, column);

            if (value != null) {

                String text = String.valueOf(value);

                int valueWidth = cellMetrics.stringWidth(text) + 30;

                width = Math.max(width, valueWidth);
            }
        }

        // Special column widths.
        if (header.equals("Delivery Tracking Number")) {
            width = Math.max(width, 170);
        }

        if (header.equals("Status")) {
            width = Math.max(width, 125);
        }

        if (header.equals("Edit") || header.equals("Delete")) {
            width = 85;
        }

        if (header.equals("Image")) {
            width = 100;
        }

        table.getColumnModel()
                .getColumn(column)
                .setPreferredWidth(width);
    }

    // Give the headers enough vertical space.
    table.getTableHeader().setPreferredSize(
            new Dimension(0, 48)
    );

    table.getTableHeader().revalidate();
    table.getTableHeader().repaint();

    table.revalidate();
    table.repaint();
}
    private void loadCategories(JComboBox<String> combo, boolean includeAll) {

    combo.removeAllItems();

    if (includeAll) {
        combo.addItem("All Categories");
    }

    try (
        Connection con = DatabaseConnection.getConnection();
        Statement st = con.createStatement();
        ResultSet rs = st.executeQuery(
            "SELECT DISTINCT category_name FROM categories ORDER BY category_name"
        )
    ) {

        while (rs.next()) {
            combo.addItem(rs.getString("category_name"));
        }

    } catch (Exception e) {
        error("Unable to load categories:\n" + e.getMessage());
    }
}

    
private void productDialog(Integer selectedRow, Runnable reload) {

    boolean editing = selectedRow != null;

    JTextField name = new JTextField();
    JComboBox<String> category = new JComboBox<>();
    JTextField quantity = new JTextField();

    JComboBox<String> quantityUnit = new JComboBox<>(new String[]{
        "Piece", "Box", "Pack", "Bottle", "Can",
        "Carton", "Sack", "Jar", "Tray", "Tub"
    });

    JTextField unitOfMeasurement = new JTextField();
    unitOfMeasurement.setToolTipText("Example: 500 g, 1 kg, 1 L, 250 mL");
    JTextField deliveryTrackingNumber = new JTextField();
    JTextField deliveryDate = new JTextField();
    JTextField deliveryCompany = new JTextField();
    JTextField manufacturingDate = new JTextField();
    JTextField expirationDate = new JTextField();

    styleProductInput(name);
    styleProductInput(category);
    styleProductInput(quantity);
    styleProductInput(quantityUnit);
    styleProductInput(unitOfMeasurement);
    styleProductInput(deliveryTrackingNumber);
    styleProductInput(deliveryDate);
    styleProductInput(deliveryCompany);
    styleProductInput(manufacturingDate);
    styleProductInput(expirationDate);

    javax.swing.border.Border normalInputBorder = new CompoundBorder(
        new LineBorder(new Color(190, 210, 198), 1),
        new EmptyBorder(6, 10, 6, 10)
    );
    javax.swing.border.Border invalidInputBorder = new CompoundBorder(
        new LineBorder(new Color(210, 45, 55), 2),
        new EmptyBorder(5, 9, 5, 9)
    );

    JLabel imagePreview = new JLabel("No image selected");
    imagePreview.setHorizontalAlignment(SwingConstants.CENTER);
    imagePreview.setPreferredSize(new Dimension(150, 120));
    imagePreview.setBorder(new LineBorder(BORDER));

    JButton uploadImage = createButton("Upload Image", GREEN);
    JButton removeImage = createButton("Remove Image", Color.GRAY);
    selectedImagePath = null;

    loadCategories(category, false);

    if (editing) {
        int row = selectedRow;
        deliveryTrackingNumber.setText(String.valueOf(productTable.getValueAt(row, 1)));
        name.setText(String.valueOf(productTable.getValueAt(row, 2)));
        category.setSelectedItem(productTable.getValueAt(row, 3));
        quantity.setText(String.valueOf(productTable.getValueAt(row, 4)));
        quantityUnit.setSelectedItem(productTable.getValueAt(row, 5));
        unitOfMeasurement.setText(String.valueOf(productTable.getValueAt(row, 6)));
        deliveryDate.setText(String.valueOf(productTable.getValueAt(row, 7)));
        deliveryCompany.setText(String.valueOf(productTable.getValueAt(row, 8)));
        manufacturingDate.setText(String.valueOf(productTable.getValueAt(row, 9)));
        expirationDate.setText(String.valueOf(productTable.getValueAt(row, 10)));

        int productId = Integer.parseInt(
            String.valueOf(productTable.getValueAt(row, 0))
        );

        try (
            Connection con = DatabaseConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(
                "SELECT image_path, delivery_tracking_number FROM products WHERE product_id = ?"
            )
        ) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    selectedImagePath = rs.getString("image_path");
                }
            }
        } catch (SQLException e) {
            error("Unable to load product details:\n" + e.getMessage());
        }
        updateImagePreview(imagePreview, selectedImagePath);
    }

    uploadImage.addActionListener(e -> {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(
            "Image Files (JPG, JPEG, PNG, GIF)",
            "jpg", "jpeg", "png", "gif"
        ));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File selectedFile = chooser.getSelectedFile();
                BufferedImage image = ImageIO.read(selectedFile);
                if (image == null) {
                    error("Invalid image file.");
                    return;
                }
                selectedImagePath = copyImageToProject(selectedFile);
                updateImagePreview(imagePreview, selectedImagePath);
            } catch (Exception ex) {
                error("Unable to upload image:\n" + ex.getMessage());
            }
        }
    });

    JPanel fields = new JPanel(new GridLayout(10, 2, 12, 14));
    fields.setBackground(Color.WHITE);
    fields.setBorder(new EmptyBorder(12, 15, 12, 15));

    Font labelFont = new Font("SansSerif", Font.BOLD, 15);
    JLabel[] labels = {
        new JLabel("Product Name:"),
        new JLabel("Category:"),
        new JLabel("Quantity:"),
        new JLabel("Quantity Unit:"),
        new JLabel("Unit of Measurement:"),
        new JLabel("Delivery Tracking Number:"),
        new JLabel("Delivery Date (YYYY-MM-DD):"),
        new JLabel("Delivery Company:"),
        new JLabel("Manufacturing Date (YYYY-MM-DD):"),
        new JLabel("Expiration Date (YYYY-MM-DD):")
    };

    JComponent[] inputs = {
        name, category, quantity, quantityUnit, unitOfMeasurement,
        deliveryTrackingNumber, deliveryDate, deliveryCompany,
        manufacturingDate, expirationDate
    };

    for (int i = 0; i < labels.length; i++) {
        labels[i].setFont(labelFont);
        fields.add(labels[i]);
        fields.add(inputs[i]);
    }

    JPanel imageButtons = new JPanel();
    imageButtons.setOpaque(false);
    imageButtons.setLayout(new BoxLayout(imageButtons, BoxLayout.Y_AXIS));
    uploadImage.setAlignmentX(Component.LEFT_ALIGNMENT);
    imageButtons.add(uploadImage);
    imageButtons.add(Box.createVerticalStrut(5));
    imageButtons.add(removeImage);

    removeImage.addActionListener(e -> {
        selectedImagePath = null;
        updateImagePreview(imagePreview, null);
    });

    JPanel imagePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
    imagePanel.setOpaque(false);
    imagePanel.add(new JLabel("Product Image:"));
    imagePanel.add(imagePreview);
    imagePanel.add(imageButtons);

    JPanel form = new JPanel(new BorderLayout(0, 10));
    form.add(fields, BorderLayout.CENTER);
    form.add(imagePanel, BorderLayout.SOUTH);

    while (true) {
        int result = JOptionPane.showConfirmDialog(
            this, form, editing ? "Edit Product" : "Add Product",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) return;

        for (int i = 0; i < labels.length; i++) {
            labels[i].setText(labels[i].getText().replace(" *", ""));
            labels[i].setForeground(TEXT);
            inputs[i].setBorder(normalInputBorder);
        }

        int invalidIndex = -1;
        String validationMessage = null;

        String productName = name.getText().trim();
        String selectedCategory = (String) category.getSelectedItem();
        String selectedQuantityUnit = (String) quantityUnit.getSelectedItem();
        String selectedUnitOfMeasurement = unitOfMeasurement.getText().trim();
        String company = deliveryCompany.getText().trim();
        String deliveryTrackingText = deliveryTrackingNumber.getText().trim();
        String quantityText = quantity.getText().trim();
        String deliveryText = deliveryDate.getText().trim();
        String manufacturingText = manufacturingDate.getText().trim();
        String expirationText = expirationDate.getText().trim();

        if (productName.isEmpty() || productName.length() > 100) {
            invalidIndex = 0;
            validationMessage = "Product name is required and must not exceed 100 characters.";
        } else if (selectedCategory == null || selectedCategory.trim().isEmpty()) {
            invalidIndex = 1;
            validationMessage = "Please select a product category.";
        } else if (quantityText.isEmpty()) {
            invalidIndex = 2;
            validationMessage = "Quantity is required.";
        } else if (selectedQuantityUnit == null) {
            invalidIndex = 3;
            validationMessage = "Please select a quantity unit.";
        } else if (selectedUnitOfMeasurement.isEmpty()
        || selectedUnitOfMeasurement.length() > 30) {
                invalidIndex = 4;
                validationMessage = "Enter a valid unit of measurement (maximum 30 characters).";

        } else if (deliveryTrackingText.isEmpty()) {
                invalidIndex = 5;
                validationMessage = "Delivery Tracking Number is required.";

        } else if (deliveryTrackingText.length() > 100) {
                invalidIndex = 5;
                validationMessage = "Delivery Tracking Number must not exceed 100 characters.";

        } else if (deliveryText.isEmpty()) {
                invalidIndex = 6;
                validationMessage = "Delivery date is required (YYYY-MM-DD).";
        } else if (company.isEmpty() || company.length() > 100) {
            invalidIndex = 7;
            validationMessage = "Delivery company is required and must not exceed 100 characters.";
        } else if (manufacturingText.isEmpty()) {
            invalidIndex = 8;
            validationMessage = "Manufacturing date is required (YYYY-MM-DD).";
        } else if (expirationText.isEmpty()) {
            invalidIndex = 9;
            validationMessage = "Expiration date is required (YYYY-MM-DD).";
        }

        int qty = 0;
        LocalDate delivery = null;
        LocalDate manufacturing = null;
        LocalDate expiration = null;

        if (invalidIndex == -1) {
            try {
                qty = Integer.parseInt(quantityText);
                if (qty <= 0) {
                    invalidIndex = 2;
                    validationMessage = "Quantity must be greater than zero.";
                }
            } catch (NumberFormatException ex) {
                invalidIndex = 2;
                validationMessage = "Quantity must be a valid whole number.";
            }
        }

        if (invalidIndex == -1) {
            try {
                delivery = LocalDate.parse(deliveryText);
            } catch (Exception ex) {
                invalidIndex = 6;
                validationMessage = "Enter a valid delivery date using YYYY-MM-DD.";
            }
        }

        if (invalidIndex == -1) {
            try {
                manufacturing = LocalDate.parse(manufacturingText);
            } catch (Exception ex) {
                invalidIndex = 8;
                validationMessage = "Enter a valid manufacturing date using YYYY-MM-DD.";
            }
        }

        if (invalidIndex == -1) {
            try {
                expiration = LocalDate.parse(expirationText);
            } catch (Exception ex) {
                invalidIndex = 9;
                validationMessage = "Enter a valid expiration date using YYYY-MM-DD.";
            }
        }

        if (invalidIndex == -1 && !expiration.isAfter(manufacturing)) {
            invalidIndex = 9;
            validationMessage = "Expiration date must be later than manufacturing date.";
        }

        if (invalidIndex == -1 && delivery.isAfter(expiration)) {
            invalidIndex = 6;
            validationMessage = "Delivery date cannot be later than expiration date.";
        }

        if (invalidIndex != -1) {
            labels[invalidIndex].setText(labels[invalidIndex].getText() + " *");
            labels[invalidIndex].setForeground(new Color(190, 35, 45));
            inputs[invalidIndex].setBorder(invalidInputBorder);
            error(validationMessage);
            final int focusIndex = invalidIndex;
            SwingUtilities.invokeLater(() -> inputs[focusIndex].requestFocusInWindow());
            continue;
        }

        boolean success;
        try {
            if (editing) {
                int id = Integer.parseInt(
                    String.valueOf(productTable.getValueAt(selectedRow, 0))
                );
                success = productDAO.editProduct(
                    id, productName, selectedCategory, qty,
                    selectedQuantityUnit, selectedUnitOfMeasurement,
                    delivery, company, manufacturing, expiration,
                    selectedImagePath, deliveryTrackingText, account.getUserId()
                );
            } else {
                success = productDAO.addProduct(
                    productName, selectedCategory, qty,
                    selectedQuantityUnit, selectedUnitOfMeasurement,
                    delivery, company, manufacturing, expiration,
                    selectedImagePath, deliveryTrackingText, account.getUserId()
                );
            }
        } catch (Exception ex) {
            error("Unable to save product:\n" + ex.getMessage());
            continue;
        }

        if (success) {
            message(editing
                ? "Product updated successfully!"
                : "Product added successfully!");
            reload.run();
            return;
        } else {
            error("Unable to save product. Check the database and inputs.");
        }
    }
}


private void styleProductInput(JComponent component) {

    component.setFont(new Font("SansSerif", Font.PLAIN, 15));
    component.setPreferredSize(new Dimension(320, 42));

    component.setBackground(Color.WHITE);
    component.setForeground(new Color(35, 55, 48));

    component.setBorder(new CompoundBorder(
        new LineBorder(new Color(190, 210, 198), 1),
        new EmptyBorder(6, 10, 6, 10)
    ));
}
    private void deleteProductAtRow(int row, Runnable reload) {

        if (row < 0 || row >= productTable.getRowCount()) {
            return;
        }

        int id = Integer.parseInt(
            String.valueOf(productTable.getValueAt(row, 0))
        );

        String name = String.valueOf(
            productTable.getValueAt(row, 2)
        );

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Delete product: " + name + "?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            if (productDAO.deleteProduct(id, account.getUserId())) {
                message("Product deleted successfully!");
                reload.run();
            } else {
                error("Unable to delete product.");
            }
        }
    }

    private void showInventory() {

        preparePage(
            "Inventory",
            "Identify low-stock products."
        );

        JPanel page = getPage();

        JPanel panel = createPanel();
        panel.setLayout(new BorderLayout(0, 12));

        JLabel note = new JLabel(
            "Low Stock: Products with quantity of 5 or fewer."
        );

        panel.add(note, BorderLayout.NORTH);

        JTable table = new JTable();
        styleTable(table);

        loadProductTable(table, "", "All Categories", "All Status");

        DefaultTableModel model = (DefaultTableModel) table.getModel();

        for (int i = model.getRowCount() - 1; i >= 0; i--) {
            int qty = Integer.parseInt(
                String.valueOf(model.getValueAt(i, 4))
            );

            if (qty > 5) {
                model.removeRow(i);
            }
        }

        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        page.add(panel, BorderLayout.CENTER);

        refresh();
    }

    private void showExpirations() {

        preparePage(
            "Expirations",
            "Monitor products that are near expiry or already expired."
        );

        JPanel page = getPage();

        JPanel panel = createPanel();
        panel.setLayout(new BorderLayout());

        JTable table = new JTable();
        styleTable(table);

        updateStatuses();

        loadProductTable(table, "", "All Categories", "All Status");

        DefaultTableModel model = (DefaultTableModel) table.getModel();

        for (int i = model.getRowCount() - 1; i >= 0; i--) {

            String status = String.valueOf(model.getValueAt(i, 11));

            if (!status.equals("Near Expiry") &&
                !status.equals("Expired")) {
                model.removeRow(i);
            }
        }

        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        page.add(panel, BorderLayout.CENTER);

        refresh();
    }

    private void updateStatuses() {

        String sql =
            "UPDATE products SET status = CASE " +
            "WHEN DATEDIFF(expiration_date, CURRENT_DATE) <= 0 " +
            "THEN 'Expired' " +
            "WHEN DATEDIFF(expiration_date, CURRENT_DATE) <= 14 " +
            "THEN 'Near Expiry' " +
            "ELSE 'Normal' END";

        try (
            Connection con = DatabaseConnection.getConnection();
            Statement st = con.createStatement()
        ) {
            st.executeUpdate(sql);
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private void showReports() {

    if (account == null ||
            !account.getRole().equalsIgnoreCase("admin")) {
        error("Access Denied. Administrator only.");
        return;
    }

    preparePage(
        "Reports",
        "View and export grocery inventory records."
    );

        JPanel page = getPage();

        JPanel panel = createPanel();
        panel.setBackground(new Color(232, 248, 239));
        panel.setLayout(new BorderLayout());

        JTable table = new JTable();
        styleTable(table);

        loadProductTable(table, "", "All Categories", "All Status");

        JButton export = createButton("Export CSV", GREEN);

        export.addActionListener(e -> exportCSV(table));

        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(export, BorderLayout.SOUTH);

        page.add(panel, BorderLayout.CENTER);

        refresh();
    }

    private void exportCSV(JTable table) {

    if (account == null ||
            !account.getRole().equalsIgnoreCase("admin")) {
        error("Access Denied. Administrator only.");
        return;
    }

    JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(
            new java.io.File("FoodTrack_Report.csv")
        );

        if (chooser.showSaveDialog(this) !=
            JFileChooser.APPROVE_OPTION) {
            return;
        }

        try (
            java.io.PrintWriter writer = new java.io.PrintWriter(
                chooser.getSelectedFile(), "UTF-8"
            )
        ) {

            for (int c = 0; c < table.getColumnCount(); c++) {
                if (c > 0) writer.print(",");
                writer.print(csvValue(
                    table.getColumnName(c)
                ));
            }

            writer.println();

            for (int r = 0; r < table.getRowCount(); r++) {

                for (int c = 0; c < table.getColumnCount(); c++) {

                    if (c > 0) writer.print(",");

                    writer.print(csvValue(
                        String.valueOf(table.getValueAt(r, c))
                    ));
                }

                writer.println();
            }

            message("Report exported successfully!");

        } catch (Exception e) {
            error("Unable to export report:\n" + e.getMessage());
        }
    }

    private String csvValue(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void showActivityLogs() {

        if (account == null || !account.getRole().equalsIgnoreCase("admin")) {
            error("Administrator access only.");
            return;
        }

        preparePage(
            "Activity Logs",
            "Review who added, edited, or deleted grocery products."
        );

        JPanel page = getPage();
        JPanel panel = createPanel();
        panel.setLayout(new BorderLayout(0, 12));

        JTable logsTable = new JTable();
        styleTable(logsTable);

        String[] columns = {
            "Activity ID", "Action", "Product Name",
            "Performed By", "Role", "Date and Time"
        };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT log_id, action_type, product_name, " +
            "performed_by, role, performed_at " +
            "FROM product_activity_logs " +
            "ORDER BY performed_at DESC";

        try (
            Connection con = DatabaseConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("log_id"),
                    rs.getString("action_type"),
                    rs.getString("product_name"),
                    rs.getString("performed_by"),
                    rs.getString("role"),
                    rs.getTimestamp("performed_at")
                });
            }
            logsTable.setModel(model);
            styleTable(logsTable);
        } catch (SQLException e) {
            error("Unable to load activity logs:\n" + e.getMessage());
        }

        panel.add(new JScrollPane(logsTable), BorderLayout.CENTER);
        page.add(panel, BorderLayout.CENTER);
        refresh();
    }

    private void showUserManagement() {

        if (!account.getRole().equalsIgnoreCase("admin")) {
            error("Administrator access only.");
            return;
        }

        preparePage(
            "User Management",
            "Manage Administrator and Grocery Personnel accounts."
        );

        JPanel page = getPage();

        JPanel panel = createPanel();
        panel.setLayout(new BorderLayout(0, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel heading = new JLabel("Registered Users");
        heading.setFont(new Font("SansSerif", Font.BOLD, 17));

        JButton add = createButton("+ Add User", GREEN);

        top.add(heading, BorderLayout.WEST);
        top.add(add, BorderLayout.EAST);

        panel.add(top, BorderLayout.NORTH);

        userTable = new JTable();
        styleTable(userTable);

        loadUsers();

        panel.add(new JScrollPane(userTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);

        JButton toggle = createButton(
            "Activate / Deactivate", Color.GRAY
        );

        JButton delete = createButton(
            "Delete User", new Color(190, 54, 61)
        );

        actions.add(toggle);
        actions.add(delete);

        panel.add(actions, BorderLayout.SOUTH);

        add.addActionListener(e -> addUserDialog());

        toggle.addActionListener(e -> changeSelectedUserStatus());

        delete.addActionListener(e -> deleteSelectedUser());

        page.add(panel, BorderLayout.CENTER);

        refresh();
    }

    private void loadUsers() {

        String[] columns = {
            "User ID", "First Name", "Last Name", "Username", "Role", "Status"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT user_id, first_name, last_name, username, role, status " +
            "FROM users ORDER BY user_id";

        try (
            Connection con = DatabaseConnection.getConnection();
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql)
        ) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("user_id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getString("username"),
                    rs.getString("role"),
                    rs.getString("status")
                });
            }

            userTable.setModel(model);
            styleTable(userTable);

        } catch (Exception e) {
            error("Unable to load users:\n" + e.getMessage());
        }
    }

    private void addUserDialog() {

        JTextField firstName = new JTextField(18);
        JTextField lastName = new JTextField(18);
        JTextField username = new JTextField(18);
        JPasswordField password = new JPasswordField(18);

        JComboBox<String> role = new JComboBox<>(
            new String[]{"personnel", "admin"}
        );

        JPanel passwordPanel = new JPanel(new BorderLayout(6, 0));
        passwordPanel.setOpaque(false);
        JButton showPassword = createPasswordToggleButton(password);
        passwordPanel.add(password, BorderLayout.CENTER);
        passwordPanel.add(showPassword, BorderLayout.EAST);

        JPanel form = new JPanel(new GridLayout(5, 2, 10, 12));
        form.setBorder(new EmptyBorder(15, 15, 15, 15));
        form.add(new JLabel("First Name:"));
        form.add(firstName);
        form.add(new JLabel("Last Name:"));
        form.add(lastName);
        form.add(new JLabel("Username:"));
        form.add(username);
        form.add(new JLabel("Password:"));
        form.add(passwordPanel);
        form.add(new JLabel("Role:"));
        form.add(role);

        while (true) {
            int result = JOptionPane.showConfirmDialog(
                this, form, "Add New User",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
            );
            if (result != JOptionPane.OK_OPTION) return;

            String first = firstName.getText().trim();
            String last = lastName.getText().trim();
            String user = username.getText().trim();
            String pass = new String(password.getPassword());

            if (first.isEmpty() || last.isEmpty() || user.isEmpty() || pass.isEmpty()) {
                error("Please fill in all required fields.");
                continue;
            }
            if (first.length() > 50 || last.length() > 50
                    || !first.matches("[\\p{L} .'-]+")
                    || !last.matches("[\\p{L} .'-]+")) {
                error("Please enter valid first and last names (maximum 50 characters each).");
                continue;
            }
            if (user.length() < 3 || user.length() > 50
                    || !user.matches("[A-Za-z0-9._]+")) {
                error("Username must be 3-50 characters and may contain letters, numbers, periods, and underscores.");
                continue;
            }

            long nonSpaceCharacters = pass.chars()
                .filter(c -> !Character.isWhitespace(c))
                .count();
            if (nonSpaceCharacters < 6 || pass.length() > 255) {
                error("Password must contain at least 6 non-space characters and cannot exceed 255 characters.");
                continue;
            }

            if (userDAO.addUser(
                first, last, user, pass,
                (String) role.getSelectedItem()
            )) {
                message("User account created successfully!");
                loadUsers();
                return;
            } else {
                error("Unable to create account. Username may already exist.");
            }
        }
    }

    private void changeSelectedUserStatus() {

        int row = userTable.getSelectedRow();

        if (row < 0) {
            message("Please select a user.");
            return;
        }

        int id = Integer.parseInt(
            String.valueOf(userTable.getValueAt(row, 0))
        );

        String status = String.valueOf(
            userTable.getValueAt(row, 5)
        );

        String newStatus = status.equalsIgnoreCase("Active")
            ? "Inactive" : "Active";

        if (userDAO.changeUserStatus(
            id, newStatus, account.getUserId()
        )) {
            message("User status changed to " + newStatus + ".");
            loadUsers();
        } else {
            error("Unable to change user status. You cannot change your own account.");
        }
    }

    private void deleteSelectedUser() {

        int row = userTable.getSelectedRow();

        if (row < 0) {
            message("Please select a user.");
            return;
        }

        int id = Integer.parseInt(
            String.valueOf(userTable.getValueAt(row, 0))
        );

        String username = String.valueOf(
            userTable.getValueAt(row, 3)
        );

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Delete user account: " + username + "?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {

            if (userDAO.deleteUser(id, account.getUserId())) {
                message("User deleted successfully!");
                loadUsers();
            } else {
                error("Unable to delete user. You cannot delete your own account.");
            }
        }
    }

    private void logout() {

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to log out?",
            "Logout",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            account = null;
            showLogin();
        }
    }

    private JPanel createPanel() {

    JPanel panel = new JPanel();

    panel.setBackground(Color.WHITE);

    panel.setBorder(new CompoundBorder(
        new LineBorder(new Color(215, 228, 219), 1),
        new EmptyBorder(20, 20, 20, 20)
    ));

    return panel;
}

    
    private JButton createPasswordToggleButton(JPasswordField password) {
        final char maskedCharacter = password.getEchoChar();
        final boolean[] passwordVisible = {false};

        JButton button = new JButton() {

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g2 = (Graphics2D) graphics.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                        RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(DARK_GREEN);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND,
                                                BasicStroke.JOIN_ROUND));

                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;

                    
                    Path2D eyeShape = new Path2D.Float();
                    eyeShape.moveTo(cx - 11, cy);
                    eyeShape.quadTo(cx, cy - 10, cx + 11, cy);
                    eyeShape.quadTo(cx, cy + 10, cx - 11, cy);
                    eyeShape.closePath();
                    g2.draw(eyeShape);
                    g2.drawOval(cx - 3, cy - 3, 6, 6);

                    if (!passwordVisible[0]) {
                        
                        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND,
                                                    BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx - 12, cy + 11, cx + 12, cy - 11);
                    }
                } finally {
                    g2.dispose();
                }
            }

        };

        button.setToolTipText("Show password");
        button.setBackground(Color.WHITE);
        button.setForeground(DARK_GREEN);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorder(new LineBorder(BORDER));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(42, 40));
        button.setMinimumSize(new Dimension(42, 40));
        button.setMaximumSize(new Dimension(42, 40));
        button.setText(null);

        button.addActionListener(e -> {
            boolean show = password.getEchoChar() != (char) 0;
            if (show) {
                password.setEchoChar((char) 0);
                button.setToolTipText("Hide password");
            } else {
                password.setEchoChar(maskedCharacter);
                button.setToolTipText("Show password");
            }
            
            passwordVisible[0] = show;
            button.repaint();
        });
        return button;
    }

    private JButton createButton(String text, Color color) {

    JButton button = new JButton(text);

    button.setBackground(color);
    button.setForeground(Color.WHITE);
    button.setFont(new Font("SansSerif", Font.BOLD, 13));
    button.setFocusPainted(false);
    button.setOpaque(true);
    button.setBorderPainted(false);
    button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    button.setBorder(new EmptyBorder(11, 16, 11, 16));

    return button;
}

    private void styleField(JTextField field) {

    field.setFont(new Font("SansSerif", Font.PLAIN, 14));
    field.setForeground(new Color(35, 59, 50));
    field.setBackground(Color.WHITE);
    field.setCaretColor(new Color(10, 65, 52));
    field.setPreferredSize(new Dimension(300, 40));

    field.setBorder(new CompoundBorder(
        new LineBorder(new Color(190, 210, 198), 1),
        new EmptyBorder(7, 10, 7, 10)
    ));
}

    private void styleTable(JTable table) {

    table.setRowHeight(42);
    table.setFont(new Font("SansSerif", Font.PLAIN, 14));

    table.setForeground(Color.BLACK);
    table.setBackground(Color.WHITE);

    table.setGridColor(new Color(225, 233, 228));
    table.setSelectionBackground(new Color(205, 235, 218));
    table.setSelectionForeground(new Color(10, 65, 52));

    table.setFillsViewportHeight(true);
    table.setShowGrid(true);

    table.getTableHeader().setFont(
    new Font("SansSerif", Font.BOLD, 14)
);

    table.getTableHeader().setBackground(Color.WHITE);
    table.getTableHeader().setForeground(Color.BLACK);
    table.getTableHeader().setOpaque(true);

    table.getTableHeader().setPreferredSize(
        new Dimension(0, 42)
    );
   
if (table.getColumnCount() > 11) {
    table.getColumnModel()
         .getColumn(11)
         .setCellRenderer(new StatusRenderer());
}
}
    

    private void message(String text) {

        Notifications.getInstance().show(
                Notifications.Type.SUCCESS,
                Notifications.Location.TOP_CENTER,
                text
        );
    }

    private void error(String text) {

        Notifications.getInstance().show(
                Notifications.Type.ERROR,
                Notifications.Location.TOP_RIGHT,
                text
        );
    }
    
    private void warning(String text) {
        
        Notifications.getInstance().show(
                Notifications.Type.WARNING,
                Notifications.Location.TOP_RIGHT,
                text
        );
    }
    
    private void info(String text) {
        
        Notifications.getInstance().show(
                Notifications.Type.INFO,
                Notifications.Location.TOP_RIGHT,
                text
        );
    }

    private void refresh() {
        content.revalidate();
        content.repaint();
    }

    private class ProductButtonRenderer extends JButton
            implements TableCellRenderer {

        public ProductButtonRenderer(Color color) {
            setOpaque(true);
            setForeground(Color.WHITE);
            setBackground(color);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setFocusPainted(false);
            setBorder(new EmptyBorder(6, 10, 6, 10));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            setText(value == null ? "" : value.toString());
            return this;
        }
    }

    private class ProductButtonEditor extends AbstractCellEditor
            implements TableCellEditor {

        private final JTable table;
        private final String action;
        private final JButton button;

        public ProductButtonEditor(JTable table, String action) {
            this.table = table;
            this.action = action;

            Color color = action.equals("Edit")
                ? new Color(60, 110, 160)
                : new Color(190, 54, 61);

            button = new JButton(action);
            button.setForeground(Color.WHITE);
            button.setBackground(color);
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(6, 10, 6, 10));

            button.setCursor(new Cursor(Cursor.HAND_CURSOR));
            button.setOpaque(true);

            button.addActionListener(e -> {
              
                final int viewRow = table.getEditingRow();

                fireEditingStopped();

                SwingUtilities.invokeLater(() -> {
                    if (viewRow < 0 || viewRow >= table.getRowCount()) {
                        return;
                    }

                    if (action.equals("Edit")) {
                        productDialog(viewRow, productReload);
                    } else {
                        deleteProductAtRow(viewRow, productReload);
                    }
                });
            });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected,
                int row, int column) {
            button.setText(action);
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return action;
        }
    }

    private class StatusRenderer extends JLabel
            implements TableCellRenderer {

        public StatusRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setVerticalAlignment(SwingConstants.CENTER);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setOpaque(false);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {

            String status = value == null ? "" : value.toString();
            setText(status);

            switch (status) {
                case "Normal":
                    setForeground(new Color(22, 121, 74));
                    break;
                case "Near Expiry":
                    setForeground(new Color(166, 106, 0));
                    break;
                case "Expired":
                    setForeground(new Color(180, 35, 24));
                    break;
                default:
                    setForeground(Color.BLACK);
                    break;
            }

            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );

            String status = getText();
            Color pillColor;

            switch (status) {
                case "Normal":
                    pillColor = new Color(217, 245, 232);
                    break;
                case "Near Expiry":
                    pillColor = new Color(255, 240, 194);
                    break;
                case "Expired":
                    pillColor = new Color(250, 221, 221);
                    break;
                default:
                    pillColor = new Color(230, 230, 230);
                    break;
            }

            FontMetrics fm = g2.getFontMetrics();
            int pillWidth = fm.stringWidth(status) + 24;
            int pillHeight = 26;
            int x = (getWidth() - pillWidth) / 2;
            int y = (getHeight() - pillHeight) / 2;

            g2.setColor(pillColor);
            g2.fillRoundRect(
                x, y, pillWidth, pillHeight, 30, 30
            );

            g2.dispose();
            super.paintComponent(g);
        }
    }
private class TrackingNumberRenderer extends JLabel
        implements TableCellRenderer {

    private final int trackingColumn;

    public TrackingNumberRenderer(int trackingColumn) {
        this.trackingColumn = trackingColumn;
        setOpaque(true);
        setHorizontalAlignment(SwingConstants.CENTER);
        setFont(new Font("SansSerif", Font.BOLD, 12));
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean selected,
            boolean focus, int row, int column) {

        int modelRow = table.convertRowIndexToModel(row);

        Object tracking = table.getModel()
                .getValueAt(modelRow, trackingColumn);

        setText(tracking == null ? "" : tracking.toString());

        setBackground(selected
                ? table.getSelectionBackground()
                : table.getBackground());

        setForeground(new Color(10, 100, 70));

        return this;
    }
}
private class ImageRenderer extends JLabel
        implements TableCellRenderer {

    public ImageRenderer() {
        setHorizontalAlignment(SwingConstants.CENTER);
        setVerticalAlignment(SwingConstants.CENTER);
        setOpaque(true);
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean selected,
            boolean focus, int row, int column) {

        setText("");
        setIcon(null);

        if (value != null && !value.toString().isEmpty()) {
            File file = new File(value.toString());

            if (file.exists()) {
                ImageIcon original = new ImageIcon(value.toString());

                Image scaled = original.getImage()
                    .getScaledInstance(50, 50, Image.SCALE_SMOOTH);

                setIcon(new ImageIcon(scaled));
            } else {
                setText("No Image");
            }
        } else {
            setText("No Image");
        }

        setBackground(selected
            ? table.getSelectionBackground()
            : table.getBackground());

        return this;
    }
}


private String copyImageToProject(File source) throws IOException {

    File folder = new File("product_images");

    if (!folder.exists() && !folder.mkdirs()) {
        throw new IOException("Unable to create product_images folder.");
    }

    String extension = "jpg";
    String originalName = source.getName();

    int dot = originalName.lastIndexOf(".");
    if (dot >= 0) {
        extension = originalName.substring(dot + 1).toLowerCase();
    }

    String fileName = "product_" + System.currentTimeMillis()
            + "." + extension;

    File destination = new File(folder, fileName);

    Files.copy(source.toPath(), destination.toPath(),
            StandardCopyOption.REPLACE_EXISTING);

    return destination.getAbsolutePath();
}



private void updateImagePreview(JLabel preview, String path) {

    if (path == null || path.isEmpty()) {
        preview.setIcon(null);
        preview.setText("No image selected");
        return;
    }

    ImageIcon original = new ImageIcon(path);

    if (original.getIconWidth() <= 0) {
        preview.setIcon(null);
        preview.setText("Image unavailable");
        return;
    }

    Image scaled = original.getImage().getScaledInstance(
            150, 120, Image.SCALE_SMOOTH);

    preview.setText("");
    preview.setIcon(new ImageIcon(scaled));
}

}
