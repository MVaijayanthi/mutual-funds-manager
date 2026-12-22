import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.util.ArrayList;
import java.util.HexFormat;

public class MutualFundManager extends JFrame {

    private static final String DB_URL =
            System.getenv().getOrDefault("DB_URL", "jdbc:mysql://localhost:3306/miniproj");
   private static final String DB_USER =
        System.getenv("DB_USER");

private static final String DB_PASSWORD =
        System.getenv("DB_PASSWORD");

    // Pastel Neumorphic Purple/Pink Gradient-Inspired Theme (No White)
    private final Font fontMain = new Font("Segoe UI", Font.PLAIN, 14);
    private final Font fontBold = new Font("Segoe UI", Font.BOLD, 14);
    private final Font fontHeading = new Font("Segoe UI", Font.BOLD, 22);

    private final Color primaryPurple = new Color(130, 95, 215);
    private final Color sidebarBg = new Color(145, 110, 225);
    private final Color bgColorful = new Color(230, 215, 248);
    private final Color cardBg = new Color(248, 240, 252);
    private final Color borderColor = new Color(210, 185, 238);
    private final Color textDark = new Color(55, 35, 75);
    private final Color textMuted = new Color(110, 90, 135);

    private final CardLayout rootCardLayout = new CardLayout();
    private final JPanel rootContainer = new JPanel(rootCardLayout);

    private final JTextField loginEmail = new JTextField();
    private final JPasswordField loginPassword = new JPasswordField();
    private final JComboBox<String> loginRole =
            new JComboBox<>(new String[]{"USER", "ADMIN"});

    private String currentEmail = "";
    private String currentRole = "USER";

    private JPanel userViewportPanel;
    private JPanel adminViewportPanel;
    private JLabel statusBanner;

    public MutualFundManager() {
        setTitle("Mutual Fund Portfolio Manager");
        setSize(1300, 850);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        ensureTables();

        rootContainer.add(createLoginPage(), "Login");
        rootContainer.add(createCreateAccountPage(), "CreateAccount");
        rootContainer.add(createDashboardShell("USER"), "UserMenu");
        rootContainer.add(createDashboardShell("ADMIN"), "AdminMenu");

        add(rootContainer);
        setVisible(true);
    }

    // ---------------- DATABASE ----------------

    private Connection connect() throws SQLException {
        if (DB_USER == null || DB_USER.isBlank()
                || DB_PASSWORD == null || DB_PASSWORD.isBlank()) {
            throw new SQLException("Set DB_USER and DB_PASSWORD environment variables.");
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    private String hashPassword(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private void ensureTables() {
        String[] sql = {
            "CREATE TABLE IF NOT EXISTS users (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(150) NOT NULL, " +
            "gender VARCHAR(30), dob DATE, email VARCHAR(190) UNIQUE NOT NULL, " +
            "phone VARCHAR(30), address TEXT, CATEGORY VARCHAR(30) NOT NULL, " +
            "PASSWORD VARCHAR(255) NOT NULL)",

            "CREATE TABLE IF NOT EXISTS fund_catalog (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, fund_name VARCHAR(150) NOT NULL, " +
            "amc_name VARCHAR(150) NOT NULL, scheme VARCHAR(50) NOT NULL, " +
            "risk_level VARCHAR(50) NOT NULL, nav DECIMAL(14,4) NOT NULL)",

            "CREATE TABLE IF NOT EXISTS sip_catalog (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, sip_name VARCHAR(150) NOT NULL, " +
            "fund_name VARCHAR(150) NOT NULL, frequency VARCHAR(30) NOT NULL, " +
            "minimum_amount DECIMAL(14,2) NOT NULL)",

            "CREATE TABLE IF NOT EXISTS fund_transactions (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, user_email VARCHAR(190) NOT NULL, " +
            "fund_id INT NOT NULL, action_type VARCHAR(10) NOT NULL, " +
            "units DECIMAL(14,4) NOT NULL, nav DECIMAL(14,4) NOT NULL, " +
            "transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",

            "CREATE TABLE IF NOT EXISTS outside_holdings (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, user_email VARCHAR(190) NOT NULL, " +
            "fund_name VARCHAR(150) NOT NULL, amc_name VARCHAR(150), " +
            "scheme VARCHAR(50), risk_level VARCHAR(50), " +
            "units DECIMAL(14,4) NOT NULL, purchase_nav DECIMAL(14,4) NOT NULL, " +
            "current_nav DECIMAL(14,4) NOT NULL)",

            "CREATE TABLE IF NOT EXISTS nav_history (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, fund_id INT NOT NULL, " +
            "nav DECIMAL(14,4) NOT NULL, nav_date DATE NOT NULL)",

            "CREATE TABLE IF NOT EXISTS user_sips (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, user_email VARCHAR(190) NOT NULL, " +
            "sip_name VARCHAR(150) NOT NULL, fund_name VARCHAR(150) NOT NULL, " +
            "amount DECIMAL(14,2) NOT NULL, frequency VARCHAR(30) NOT NULL, " +
            "start_date DATE NOT NULL)",

            "CREATE TABLE IF NOT EXISTS risk_assessment (" +
            "user_email VARCHAR(190) PRIMARY KEY, risk_level VARCHAR(30) NOT NULL, " +
            "score INT NOT NULL)",

            "CREATE TABLE IF NOT EXISTS investment_goals (" +
            "id INT AUTO_INCREMENT PRIMARY KEY, user_email VARCHAR(190) NOT NULL, " +
            "goal_name VARCHAR(150) NOT NULL, target_amount DECIMAL(14,2) NOT NULL, " +
            "months INT NOT NULL)"
        };

        try (Connection con = connect();
             Statement st = con.createStatement()) {
            for (String q : sql) {
                st.executeUpdate(q);
            }
        } catch (SQLException ex) {
            System.err.println("Database setup error: " + ex.getMessage());
        }
    }

    // ---------------- UI HELPERS ----------------

    private JLabel heading(String s) {
        JLabel l = new JLabel(s, SwingConstants.LEFT);
        l.setFont(fontHeading);
        l.setForeground(textDark);
        return l;
    }

    private JButton styledButton(String s) {
        JButton b = new JButton(s);
        b.setFont(fontBold);
        b.setForeground(Color.WHITE);
        b.setBackground(primaryPurple);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        return b;
    }

    private JButton secondaryButton(String s) {
        JButton b = new JButton(s);
        b.setFont(fontBold);
        b.setForeground(textDark);
        b.setBackground(new Color(240, 220, 248));
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        return b;
    }

    private JPanel getActiveViewport() {
        return currentRole.equals("ADMIN")
                ? adminViewportPanel : userViewportPanel;
    }

    private void showInlineMessage(String msg, boolean isError) {
        JPanel viewport = getActiveViewport();
        if (viewport == null) return;

        JPanel banner = new JPanel(new BorderLayout(12, 6));
        banner.setBackground(isError
                ? new Color(255, 225, 230)
                : new Color(230, 245, 235));

        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        isError ? new Color(235, 140, 150)
                                : new Color(130, 205, 160)),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));

        JTextArea text = new JTextArea(msg);
        text.setFont(fontMain);
        text.setForeground(isError
                ? new Color(165, 30, 45)
                : new Color(20, 90, 50));
        text.setBackground(banner.getBackground());
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);

        JButton dismissBtn = new JButton("✕");
        dismissBtn.setFont(fontBold);
        dismissBtn.setBorderPainted(false);
        dismissBtn.setContentAreaFilled(false);
        dismissBtn.setFocusPainted(false);
        dismissBtn.setForeground(textMuted);
        dismissBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        dismissBtn.addActionListener(e -> {
            Container parent = banner.getParent();
            if (parent != null) {
                parent.remove(banner);
                parent.revalidate();
                parent.repaint();
            }
        });

        banner.add(text, BorderLayout.CENTER);
        banner.add(dismissBtn, BorderLayout.EAST);

        BorderLayout layout = (BorderLayout) viewport.getLayout();
        Component existingSouth = layout.getLayoutComponent(BorderLayout.SOUTH);
        if (existingSouth != null) {
            viewport.remove(existingSouth);
        }

        viewport.add(banner, BorderLayout.SOUTH);
        viewport.revalidate();
        viewport.repaint();
    }

    private void message(String s) {
        showInlineMessage(s, false);
    }

    private void dbError(SQLException ex) {
        showInlineMessage("Database error:\n" + ex.getMessage(), true);
    }

    private BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    // ---------------- LOGIN & CREATE ACCOUNT PAGES ----------------

    private JPanel createLoginPage() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(bgColorful);
        wrapper.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JPanel card = new JPanel(new BorderLayout(20, 20));
        card.setBackground(cardBg);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 185, 238), 2, true),
                BorderFactory.createEmptyBorder(45, 50, 45, 50)));
        card.setPreferredSize(new Dimension(520, 600));

        JLabel title = new JLabel("MUTUAL FUND", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 32));
        title.setForeground(primaryPurple);

        JLabel subtitle = new JLabel("PORTFOLIO MANAGER", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        subtitle.setForeground(new Color(185, 110, 195));

        JPanel header = new JPanel(new GridLayout(2, 1, 4, 4));
        header.setBackground(cardBg);
        header.add(title);
        header.add(subtitle);
        card.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(7, 1, 8, 8));
        form.setBackground(cardBg);

        JLabel welcome = new JLabel("Sign In to Your Workspace");
        welcome.setFont(new Font("Segoe UI", Font.BOLD, 16));
        welcome.setForeground(textDark);
        form.add(welcome);

        JLabel lblEmail = new JLabel("Email Address");
        lblEmail.setFont(fontMain);
        form.add(lblEmail);

        loginEmail.setFont(fontMain);
        form.add(loginEmail);

        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(fontMain);
        form.add(lblPass);

        loginPassword.setFont(fontMain);
        form.add(loginPassword);

        JPanel rolePanel = new JPanel(new GridLayout(1, 2, 12, 0));
        rolePanel.setBackground(cardBg);

        JLabel roleLbl = new JLabel("Role Selection");
        roleLbl.setFont(fontMain);
        rolePanel.add(roleLbl);

        loginRole.setFont(fontMain);
        rolePanel.add(loginRole);
        form.add(rolePanel);

        statusBanner = new JLabel("", SwingConstants.CENTER);
        statusBanner.setFont(fontBold);
        statusBanner.setForeground(new Color(200, 50, 70));
        form.add(statusBanner);

        card.add(form, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(1, 2, 12, 0));
        bottom.setBackground(cardBg);

        JButton loginBtn = styledButton("SIGN IN");
        JButton createBtn = secondaryButton("CREATE ACCOUNT");

        bottom.add(loginBtn);
        bottom.add(createBtn);
        card.add(bottom, BorderLayout.SOUTH);

        loginBtn.addActionListener(e -> performLogin());

        createBtn.addActionListener(e -> {
            statusBanner.setText("");
            rootCardLayout.show(rootContainer, "CreateAccount");
        });

        wrapper.add(card);
        return wrapper;
    }

    private void setLoginError(String text) {
        statusBanner.setForeground(new Color(200, 50, 70));
        statusBanner.setText(text);
    }

    private void performLogin() {
    String email = loginEmail.getText().trim();
    String pass = new String(loginPassword.getPassword());
    String role = loginRole.getSelectedItem().toString();

    if (email.isEmpty() || pass.isEmpty()) {
        setLoginError("Please enter both email and password.");
        return;
    }

    String sql = "SELECT `PASSWORD`, `CATEGORY` FROM users WHERE email=?";

    try (Connection con = connect();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, email);

        try (ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                String savedPass = rs.getString("PASSWORD");
                String savedRole = rs.getString("CATEGORY");

                boolean passwordMatch = savedPass != null &&
                        (savedPass.equals(pass) ||
                         savedPass.equals(hashPassword(pass)));

                boolean roleMatch = savedRole != null &&
                        savedRole.trim().equalsIgnoreCase(role);

                if (passwordMatch && roleMatch) {
                    statusBanner.setText("");
                    currentEmail = email;
                    currentRole = role;

                    if (role.equalsIgnoreCase("ADMIN")) {
                        rootCardLayout.show(rootContainer, "AdminMenu");
                    } else {
                        rootCardLayout.show(rootContainer, "UserMenu");
                    }
                } else {
                    setLoginError("Invalid credentials or role mismatch.");
                }

            } else {
                setLoginError("Account not found.");
            }
        }

    } catch (SQLException ex) {
        setLoginError("Database error: " + ex.getMessage());
    }
}

    private JPanel createCreateAccountPage() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(bgColorful);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel card = new JPanel(new BorderLayout(15, 15));
        card.setBackground(cardBg);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 185, 238), 2, true),
                BorderFactory.createEmptyBorder(35, 45, 35, 45)));
        card.setPreferredSize(new Dimension(560, 640));

        card.add(heading("Register New Account"), BorderLayout.NORTH);

        JTextField name = new JTextField();
        JTextField gender = new JTextField();
        JTextField dob = new JTextField();
        JTextField email = new JTextField();
        JTextField phone = new JTextField();
        JTextField address = new JTextField();
        JPasswordField pass = new JPasswordField();

        JLabel regStatus = new JLabel("", SwingConstants.CENTER);
        regStatus.setFont(fontBold);

        JPanel p = new JPanel(new GridLayout(8, 2, 10, 10));
        p.setBackground(cardBg);

        String[] labels = {
            "Full Name", "Gender", "DOB (YYYY-MM-DD)",
            "Email Address", "Phone Number",
            "Residential Address", "Password"
        };

        JComponent[] fields = {name, gender, dob, email, phone, address, pass};

        for (int i = 0; i < labels.length; i++) {
            JLabel lbl = new JLabel(labels[i]);
            lbl.setFont(fontMain);
            fields[i].setFont(fontMain);
            p.add(lbl);
            p.add(fields[i]);
        }

        p.add(new JLabel(""));
        p.add(regStatus);
        card.add(p, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(1, 2, 12, 0));
        bottom.setBackground(cardBg);

        JButton submitBtn = styledButton("REGISTER");
        JButton backBtn = secondaryButton("BACK TO LOGIN");

        bottom.add(submitBtn);
        bottom.add(backBtn);
        card.add(bottom, BorderLayout.SOUTH);

        submitBtn.addActionListener(e -> {
            if (name.getText().trim().isEmpty()
                    || email.getText().trim().isEmpty()
                    || pass.getPassword().length == 0) {

                regStatus.setForeground(new Color(200, 50, 70));
                regStatus.setText("Required fields cannot be empty.");
                return;
            }

            try {
                Date d = Date.valueOf(dob.getText().trim());

                String sql = "INSERT INTO users "
                        + "(name, gender, dob, email, phone, address, CATEGORY, PASSWORD) "
                        + "VALUES (?, ?, ?, ?, ?, ?, 'USER', ?)";

                try (Connection con = connect();
                     PreparedStatement ps = con.prepareStatement(sql)) {

                    ps.setString(1, name.getText().trim());
                    ps.setString(2, gender.getText().trim());
                    ps.setDate(3, d);
                    ps.setString(4, email.getText().trim());
                    ps.setString(5, phone.getText().trim());
                    ps.setString(6, address.getText().trim());
                    ps.setString(7, hashPassword(new String(pass.getPassword())));

                    ps.executeUpdate();
                }

                statusBanner.setForeground(new Color(20, 110, 50));
                statusBanner.setText("Account created successfully. Please sign in.");
                rootCardLayout.show(rootContainer, "Login");

            } catch (IllegalArgumentException ex) {
                regStatus.setForeground(new Color(200, 50, 70));
                regStatus.setText("Invalid date format (Use YYYY-MM-DD).");
            } catch (SQLException ex) {
                regStatus.setForeground(new Color(200, 50, 70));
                regStatus.setText("DB Error: " + ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> {
            regStatus.setText("");
            rootCardLayout.show(rootContainer, "Login");
        });

        wrapper.add(card);
        return wrapper;
    }

    // ---------------- DASHBOARD SHELL & COLORFUL LAYOUT ----------------

    private JPanel createDashboardShell(String role) {
        boolean admin = role.equals("ADMIN");

        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(bgColorful);

        JPanel sidebar = new JPanel(new BorderLayout(10, 20));
        sidebar.setBackground(sidebarBg);
        sidebar.setPreferredSize(new Dimension(300, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(25, 20, 25, 20));

        JPanel brandPanel = new JPanel(new GridLayout(2, 1, 2, 2));
        brandPanel.setBackground(sidebarBg);

        JLabel bTitle = new JLabel("MUTUAL FUND", SwingConstants.CENTER);
        bTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        bTitle.setForeground(new Color(255, 235, 250));

        JLabel bSub = new JLabel("PORTFOLIO MANAGER", SwingConstants.CENTER);
        bSub.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bSub.setForeground(new Color(225, 200, 250));

        brandPanel.add(bTitle);
        brandPanel.add(bSub);
        sidebar.add(brandPanel, BorderLayout.NORTH);

        String[] navNames = admin ? new String[]{
            "Add Mutual Fund", "Manage Mutual Funds",
            "Update Fund NAV", "Add SIP Name",
            "Manage SIP Names", "View / Remove Users",
            "View Reports", "My Profile"
        } : new String[]{
            "View Available Funds", "My Portfolio",
            "Buy Mutual Fund", "Sell Mutual Fund Units",
            "Compare Funds", "View SIP Names",
            "Add My SIP", "My SIPs", "My Transactions",
            "Add Outside Investment", "Risk Assessment",
            "SIP Calculator", "Investment Goal", "My Profile"
        };

        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBackground(sidebarBg);
        navList.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        JLabel menuHeading = new JLabel("  NAVIGATION");
        menuHeading.setFont(new Font("Segoe UI", Font.BOLD, 11));
        menuHeading.setForeground(new Color(230, 210, 245));
        menuHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

        navList.add(menuHeading);
        navList.add(Box.createVerticalStrut(12));

        for (String navName : navNames) {
            JButton navBtn = new JButton(navName);
            navBtn.setFont(fontMain);
            navBtn.setForeground(new Color(250, 245, 255));
            navBtn.setBackground(new Color(165, 130, 240));
            navBtn.setFocusPainted(false);
            navBtn.setHorizontalAlignment(SwingConstants.LEFT);
            navBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
            navBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            navBtn.setPreferredSize(new Dimension(260, 44));

            navBtn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(185, 155, 250), 1),
                    BorderFactory.createEmptyBorder(8, 14, 8, 14)));

            navBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            navBtn.addActionListener(e -> executeMenuAction(navName, admin));

            navList.add(navBtn);
            navList.add(Box.createVerticalStrut(8));
        }

        JScrollPane navScroll = new JScrollPane(navList);
        navScroll.setBorder(null);
        navScroll.getViewport().setBackground(sidebarBg);
        sidebar.add(navScroll, BorderLayout.CENTER);

        JButton logoutBtn = new JButton("SIGN OUT");
        logoutBtn.setFont(fontBold);
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setBackground(new Color(210, 80, 110));
        logoutBtn.setFocusPainted(false);
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutBtn.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        logoutBtn.addActionListener(e -> {
            currentEmail = "";
            currentRole = "USER";
            loginEmail.setText("");
            loginPassword.setText("");
            rootCardLayout.show(rootContainer, "Login");
        });

        sidebar.add(logoutBtn, BorderLayout.SOUTH);
        shell.add(sidebar, BorderLayout.WEST);

        JPanel rightContentArea = new JPanel(new BorderLayout(15, 15));
        rightContentArea.setBackground(bgColorful);
        rightContentArea.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JPanel headerPanel = new JPanel(new BorderLayout(5, 5));
        headerPanel.setBackground(bgColorful);

        JLabel pageTitle = new JLabel(
                admin ? "Administrator Console" : "Investor Workspace");
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 28));
        pageTitle.setForeground(textDark);

        JLabel subTitle = new JLabel(admin
                ? "Manage mutual fund catalogs, user accounts, and system analytics."
                : "Track your investment portfolio, execute transactions, and plan financial goals.");

        subTitle.setFont(fontMain);
        subTitle.setForeground(textMuted);

        headerPanel.add(pageTitle, BorderLayout.NORTH);
        headerPanel.add(subTitle, BorderLayout.CENTER);
        rightContentArea.add(headerPanel, BorderLayout.NORTH);

        JPanel viewport = new JPanel(new BorderLayout(15, 15));
        viewport.setBackground(cardBg);
        viewport.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 190, 240), 2, true),
                BorderFactory.createEmptyBorder(25, 25, 25, 25)));

        JPanel welcomeWidget = new JPanel(new BorderLayout(12, 12));
        welcomeWidget.setBackground(cardBg);

        JLabel wTitle = new JLabel(admin ? "Welcome, Administrator" : "Welcome Back");
        wTitle.setFont(fontHeading);
        wTitle.setForeground(primaryPurple);

        JTextArea wDesc = new JTextArea(admin
                ? "Select any option from the left navigation panel to load administrative tools, maintain fund catalogs, or review system activity reports."
                : "Select any option from the left navigation panel to check your holdings, trade mutual fund units, calculate SIP returns, or set investment milestones.");

        wDesc.setFont(fontMain);
        wDesc.setForeground(textDark);
        wDesc.setLineWrap(true);
        wDesc.setWrapStyleWord(true);
        wDesc.setEditable(false);
        wDesc.setBackground(cardBg);

        welcomeWidget.add(wTitle, BorderLayout.NORTH);
        welcomeWidget.add(wDesc, BorderLayout.CENTER);
        viewport.add(welcomeWidget, BorderLayout.CENTER);

        rightContentArea.add(viewport, BorderLayout.CENTER);
        shell.add(rightContentArea, BorderLayout.CENTER);

        if (admin) {
            adminViewportPanel = viewport;
        } else {
            userViewportPanel = viewport;
        }

        return shell;
    }

    private void executeMenuAction(String name, boolean admin) {
        if (name.equals("My Profile")) {
            showProfileInViewport();
            return;
        }

        if (admin) {
            switch (name) {
                case "Add Mutual Fund": addFundForm(); break;
                case "Manage Mutual Funds": manageCatalogInViewport("fund"); break;
                case "Update Fund NAV": updateFundNavForm(); break;
                case "Add SIP Name": addSipNameForm(); break;
                case "Manage SIP Names": manageCatalogInViewport("sip"); break;
                case "View / Remove Users": manageUsersInViewport(); break;
                case "View Reports": showReportInViewport(); break;
            }
        } else {
            switch (name) {
                case "View Available Funds":
                    showTableInViewport("Available Funds", "SELECT * FROM fund_catalog");
                    break;
                case "Buy Mutual Fund": buyFundForm(); break;
                case "Sell Mutual Fund Units": sellFundForm(); break;
                case "View SIP Names":
                    showTableInViewport("Available SIPs", "SELECT * FROM sip_catalog");
                    break;
                case "My Transactions": showMyTransactionsInViewport(); break;
                case "Add My SIP": addMySipForm(); break;
                case "My SIPs": showMySipsInViewport(); break;
                case "Add Outside Investment": addOutsideInvestmentForm(); break;
                case "My Portfolio": showPortfolioInViewport(); break;
                case "Compare Funds": compareFundsInViewport(); break;
                case "Risk Assessment": assessRiskForm(); break;
                case "SIP Calculator": sipCalculatorForm(); break;
                case "Investment Goal": investmentGoalForm(); break;
            }
        }
    }

    private void loadIntoViewport(String title, JComponent comp) {
        JPanel viewport = getActiveViewport();
        if (viewport == null) return;

        viewport.removeAll();

        JPanel wrapper = new JPanel(new BorderLayout(15, 15));
        wrapper.setBackground(cardBg);
        wrapper.add(heading(title), BorderLayout.NORTH);
        wrapper.add(comp, BorderLayout.CENTER);

        viewport.add(wrapper, BorderLayout.CENTER);
        viewport.revalidate();
        viewport.repaint();
    }

    private void clearViewport() {
        JPanel viewport = getActiveViewport();
        if (viewport == null) return;

        viewport.removeAll();
        viewport.revalidate();
        viewport.repaint();
    }

    // ---------------- ADMIN FORMS & PANELS ----------------

    private void addFundForm() {
        JTextField name = new JTextField();
        name.setFont(fontMain);
        JTextField amc = new JTextField();
        amc.setFont(fontMain);
        JTextField nav = new JTextField();
        nav.setFont(fontMain);

        JComboBox<String> scheme = new JComboBox<>(
                new String[]{"Equity", "Debt", "Hybrid", "Index", "Other"});
        scheme.setFont(fontMain);

        JComboBox<String> risk = new JComboBox<>(
                new String[]{"Low", "Moderate", "High", "Very High"});
        risk.setFont(fontMain);

        JPanel p = new JPanel(new GridLayout(6, 2, 12, 12));
        p.setBackground(cardBg);

        JLabel[] lbls = {
            new JLabel("Fund Name"), new JLabel("AMC Name"),
            new JLabel("Scheme Type"), new JLabel("Risk Level"),
            new JLabel("Initial NAV")
        };
        JComponent[] comps = {name, amc, scheme, risk, nav};

        for (int i = 0; i < lbls.length; i++) {
            lbls[i].setFont(fontMain);
            p.add(lbls[i]);
            p.add(comps[i]);
        }

        JButton saveBtn = styledButton("Save Fund");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(saveBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        saveBtn.addActionListener(e -> {
            try {
                BigDecimal n = new BigDecimal(nav.getText().trim());
                if (name.getText().trim().isEmpty()
                        || amc.getText().trim().isEmpty()
                        || n.signum() <= 0) {
                    message("Please provide valid fund details and positive NAV.");
                    return;
                }

                String sql = "INSERT INTO fund_catalog "
                        + "(fund_name, amc_name, scheme, risk_level, nav) "
                        + "VALUES (?, ?, ?, ?, ?)";

                try (Connection con = connect();
                     PreparedStatement ps = con.prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, name.getText().trim());
                    ps.setString(2, amc.getText().trim());
                    ps.setString(3, scheme.getSelectedItem().toString());
                    ps.setString(4, risk.getSelectedItem().toString());
                    ps.setBigDecimal(5, n);
                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) {
                            saveNavHistory(con, rs.getInt(1), n);
                        }
                    }
                }

                manageCatalogInViewport("fund");
                message("Mutual fund added successfully.");
            } catch (NumberFormatException ex) {
                message("Enter a valid numerical NAV.");
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> manageCatalogInViewport("fund"));
        loadIntoViewport("Add Mutual Fund", p);
    }

    private void addSipNameForm() {
        JTextField name = new JTextField();
        name.setFont(fontMain);
        JTextField fund = new JTextField();
        fund.setFont(fontMain);
        JTextField amount = new JTextField();
        amount.setFont(fontMain);

        JComboBox<String> frequency = new JComboBox<>(
                new String[]{"Monthly", "Quarterly"});
        frequency.setFont(fontMain);

        JPanel p = new JPanel(new GridLayout(5, 2, 12, 12));
        p.setBackground(cardBg);

        JLabel[] lbls = {
            new JLabel("SIP Name"), new JLabel("Fund Name"),
            new JLabel("Frequency"), new JLabel("Minimum Amount")
        };
        JComponent[] comps = {name, fund, frequency, amount};

        for (int i = 0; i < lbls.length; i++) {
            lbls[i].setFont(fontMain);
            p.add(lbls[i]);
            p.add(comps[i]);
        }

        JButton saveBtn = styledButton("Save SIP Plan");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(saveBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        saveBtn.addActionListener(e -> {
            try {
                BigDecimal a = new BigDecimal(amount.getText().trim());
                if (name.getText().trim().isEmpty()
                        || fund.getText().trim().isEmpty()
                        || a.signum() <= 0) {
                    message("Please provide valid SIP details.");
                    return;
                }

                String sql = "INSERT INTO sip_catalog "
                        + "(sip_name, fund_name, frequency, minimum_amount) "
                        + "VALUES (?, ?, ?, ?)";

                try (Connection con = connect();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, name.getText().trim());
                    ps.setString(2, fund.getText().trim());
                    ps.setString(3, frequency.getSelectedItem().toString());
                    ps.setBigDecimal(4, a);
                    ps.executeUpdate();
                }

                manageCatalogInViewport("sip");
                message("SIP catalog record added.");
            } catch (NumberFormatException ex) {
                message("Enter a valid amount.");
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> manageCatalogInViewport("sip"));
        loadIntoViewport("Add SIP Name", p);
    }

    private void manageCatalogInViewport(String type) {
        boolean funds = type.equals("fund");

        String sql = funds
                ? "SELECT id, fund_name, amc_name, scheme, risk_level, nav FROM fund_catalog"
                : "SELECT id, sip_name, fund_name, frequency, minimum_amount FROM sip_catalog";

        String title = funds ? "Manage Mutual Funds" : "Manage SIP Names";

        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            DefaultTableModel model = modelFrom(rs);
            JTable table = new JTable(model);
            table.setFont(fontMain);
            table.setRowHeight(28);
            table.getTableHeader().setFont(fontBold);

            JScrollPane scroll = new JScrollPane(table);

            JButton deleteBtn = new JButton("Delete Selected");
            deleteBtn.setFont(fontBold);
            deleteBtn.setForeground(Color.WHITE);
            deleteBtn.setBackground(new Color(210, 80, 110));
            deleteBtn.setFocusPainted(false);
            deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            deleteBtn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            bottom.setBackground(cardBg);
            bottom.add(deleteBtn);

            JPanel panel = new JPanel(new BorderLayout(12, 12));
            panel.setBackground(cardBg);
            panel.add(scroll, BorderLayout.CENTER);
            panel.add(bottom, BorderLayout.SOUTH);

            deleteBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0) {
                    message("Select a row in the table first.");
                    return;
                }

                final int selectedRow = table.convertRowIndexToModel(row);

                JPanel confirmBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));
                confirmBar.setBackground(new Color(252, 230, 240));
                confirmBar.setBorder(BorderFactory.createLineBorder(new Color(230, 160, 190)));

                JLabel warnLbl = new JLabel("Confirm deletion of selected record?");
                warnLbl.setFont(fontMain);
                confirmBar.add(warnLbl);

                JButton yesBtn = new JButton("Yes, Delete");
                yesBtn.setFont(fontBold);
                yesBtn.setForeground(Color.WHITE);
                yesBtn.setBackground(new Color(210, 80, 110));
                yesBtn.setFocusPainted(false);

                JButton noBtn = secondaryButton("Cancel");

                confirmBar.add(yesBtn);
                confirmBar.add(noBtn);

                panel.remove(bottom);
                panel.add(confirmBar, BorderLayout.SOUTH);
                panel.revalidate();
                panel.repaint();

                yesBtn.addActionListener(ev -> {
                    int id = Integer.parseInt(model.getValueAt(selectedRow, 0).toString());
                    String del = funds
                            ? "DELETE FROM fund_catalog WHERE id=?"
                            : "DELETE FROM sip_catalog WHERE id=?";

                    try (Connection c = connect();
                         PreparedStatement ps = c.prepareStatement(del)) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                        model.removeRow(selectedRow);
                        message("Record deleted successfully.");
                    } catch (SQLException ex) {
                        dbError(ex);
                    } finally {
                        panel.remove(confirmBar);
                        panel.add(bottom, BorderLayout.SOUTH);
                        panel.revalidate();
                        panel.repaint();
                    }
                });

                noBtn.addActionListener(ev -> {
                    panel.remove(confirmBar);
                    panel.add(bottom, BorderLayout.SOUTH);
                    panel.revalidate();
                    panel.repaint();
                });
            });

            loadIntoViewport(title, panel);
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private void updateFundNavForm() {
        JPanel p = new JPanel(new GridLayout(4, 2, 12, 12));
        p.setBackground(cardBg);

        JComboBox<String> fundCombo = new JComboBox<>();
        fundCombo.setFont(fontMain);

        ArrayList<Integer> ids = new ArrayList<>();

        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, fund_name, nav FROM fund_catalog ORDER BY fund_name")) {

            while (rs.next()) {
                ids.add(rs.getInt("id"));
                fundCombo.addItem(
                        rs.getString("fund_name") + " | Current NAV ₹" + rs.getBigDecimal("nav"));
            }
        } catch (SQLException ex) {
            dbError(ex);
            return;
        }

        if (ids.isEmpty()) {
            loadIntoViewport("Update Fund NAV", new JLabel("No funds available in catalog."));
            return;
        }

        JTextField navField = new JTextField();
        navField.setFont(fontMain);

        JLabel lbl1 = new JLabel("Select Fund");
        lbl1.setFont(fontMain);
        JLabel lbl2 = new JLabel("New NAV Value");
        lbl2.setFont(fontMain);

        p.add(lbl1);
        p.add(fundCombo);
        p.add(lbl2);
        p.add(navField);

        JButton saveBtn = styledButton("Update NAV");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(saveBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        saveBtn.addActionListener(e -> {
            int idx = fundCombo.getSelectedIndex();
            if (idx < 0) return;
            int id = ids.get(idx);

            try {
                BigDecimal nav = new BigDecimal(navField.getText().trim());
                if (nav.signum() <= 0) {
                    message("NAV must be greater than zero.");
                    return;
                }

                try (Connection con = connect()) {
                    try (PreparedStatement ps =
                                 con.prepareStatement("UPDATE fund_catalog SET nav=? WHERE id=?")) {
                        ps.setBigDecimal(1, nav);
                        ps.setInt(2, id);
                        ps.executeUpdate();
                    }
                    saveNavHistory(con, id, nav);
                }

                updateFundNavForm();
                message("Fund NAV updated successfully.");
            } catch (NumberFormatException ex) {
                message("Enter a valid numeric NAV.");
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("Update Fund NAV", p);
    }

    private void saveNavHistory(Connection con, int id, BigDecimal nav) throws SQLException {
        String sql = "INSERT INTO nav_history (fund_id, nav, nav_date) VALUES (?, ?, CURRENT_DATE)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setBigDecimal(2, nav);
            ps.executeUpdate();
        }
    }

    private void manageUsersInViewport() {
        String sql = "SELECT name, email, phone, CATEGORY "
                + "FROM users WHERE UPPER(CATEGORY)='USER'";

        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            DefaultTableModel model = modelFrom(rs);

            JTable table = new JTable(model);
            table.setFont(fontMain);
            table.setRowHeight(28);
            table.getTableHeader().setFont(fontBold);

            JScrollPane scroll = new JScrollPane(table);

            JButton removeBtn = new JButton("Remove Selected User");
            removeBtn.setFont(fontBold);
            removeBtn.setForeground(Color.WHITE);
            removeBtn.setBackground(new Color(210, 80, 110));
            removeBtn.setFocusPainted(false);
            removeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            removeBtn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            bottom.setBackground(cardBg);
            bottom.add(removeBtn);

            JPanel panel = new JPanel(new BorderLayout(12, 12));
            panel.setBackground(cardBg);
            panel.add(scroll, BorderLayout.CENTER);
            panel.add(bottom, BorderLayout.SOUTH);

            removeBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0) {
                    message("Select a user row first.");
                    return;
                }

                final int selectedRow = table.convertRowIndexToModel(row);
                String email = model.getValueAt(selectedRow, 1).toString();

                JPanel confirmBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));
                confirmBar.setBackground(new Color(252, 230, 240));
                confirmBar.setBorder(BorderFactory.createLineBorder(new Color(230, 160, 190)));

                JLabel warnLbl = new JLabel("Remove user " + email + "?");
                warnLbl.setFont(fontMain);
                confirmBar.add(warnLbl);

                JButton yesBtn = new JButton("Yes, Remove");
                yesBtn.setFont(fontBold);
                yesBtn.setForeground(Color.WHITE);
                yesBtn.setBackground(new Color(210, 80, 110));
                yesBtn.setFocusPainted(false);

                JButton noBtn = secondaryButton("Cancel");

                confirmBar.add(yesBtn);
                confirmBar.add(noBtn);

                panel.remove(bottom);
                panel.add(confirmBar, BorderLayout.SOUTH);
                panel.revalidate();
                panel.repaint();

                yesBtn.addActionListener(ev -> {
                    String del = "DELETE FROM users WHERE email=? AND UPPER(CATEGORY)='USER'";

                    try (Connection c = connect();
                         PreparedStatement ps = c.prepareStatement(del)) {
                        ps.setString(1, email);
                        int count = ps.executeUpdate();

                        if (count > 0) {
                            model.removeRow(selectedRow);
                            message("User removed successfully.");
                        } else {
                            message("User not found.");
                        }
                    } catch (SQLException ex) {
                        dbError(ex);
                    } finally {
                        panel.remove(confirmBar);
                        panel.add(bottom, BorderLayout.SOUTH);
                        panel.revalidate();
                        panel.repaint();
                    }
                });

                noBtn.addActionListener(ev -> {
                    panel.remove(confirmBar);
                    panel.add(bottom, BorderLayout.SOUTH);
                    panel.revalidate();
                    panel.repaint();
                });
            });

            loadIntoViewport("View / Remove Users", panel);
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    // ---------------- USER TRANSACTION & INVESTMENT FORMS ----------------

    private void buyFundForm() {
        JPanel p = new JPanel(new GridLayout(4, 2, 12, 12));
        p.setBackground(cardBg);

        JComboBox<String> fundCombo = new JComboBox<>();
        fundCombo.setFont(fontMain);

        ArrayList<Integer> ids = new ArrayList<>();
        ArrayList<BigDecimal> navs = new ArrayList<>();

        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, fund_name, nav FROM fund_catalog ORDER BY fund_name")) {

            while (rs.next()) {
                ids.add(rs.getInt("id"));
                navs.add(rs.getBigDecimal("nav"));
                fundCombo.addItem(
                        rs.getString("fund_name") + " | NAV ₹" + rs.getBigDecimal("nav"));
            }
        } catch (SQLException ex) {
            dbError(ex);
            return;
        }

        if (ids.isEmpty()) {
            loadIntoViewport("Buy Mutual Fund", new JLabel("No funds available for purchase."));
            return;
        }

        JTextField unitsField = new JTextField();
        unitsField.setFont(fontMain);

        JLabel lbl1 = new JLabel("Select Fund");
        lbl1.setFont(fontMain);
        JLabel lbl2 = new JLabel("Units to Buy");
        lbl2.setFont(fontMain);

        p.add(lbl1);
        p.add(fundCombo);
        p.add(lbl2);
        p.add(unitsField);

        JButton buyBtn = styledButton("Confirm Purchase");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(buyBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        buyBtn.addActionListener(e -> {
            int idx = fundCombo.getSelectedIndex();
            if (idx < 0) return;

            int id = ids.get(idx);
            try {
                BigDecimal units = new BigDecimal(unitsField.getText().trim());
                BigDecimal nav = navs.get(idx);

                if (units.signum() <= 0) {
                    message("Units must be greater than zero.");
                    return;
                }

                if (recordTransaction(id, "BUY", units, nav)) {
                    buyFundForm();
                }
            } catch (NumberFormatException ex) {
                message("Enter valid units.");
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("Buy Mutual Fund", p);
    }

    private void sellFundForm() {
        JPanel p = new JPanel(new GridLayout(5, 2, 12, 12));
        p.setBackground(cardBg);

        JComboBox<String> fundCombo = new JComboBox<>();
        fundCombo.setFont(fontMain);

        ArrayList<Integer> ids = new ArrayList<>();
        ArrayList<BigDecimal> ownedList = new ArrayList<>();

        String sql = "SELECT DISTINCT f.id, f.fund_name "
                + "FROM fund_transactions t "
                + "JOIN fund_catalog f ON t.fund_id=f.id "
                + "WHERE t.user_email=? ORDER BY f.fund_name";

        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, currentEmail);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int fid = rs.getInt("id");
                    BigDecimal owned = getOwnedUnits(con, fid);

                    if (owned.signum() > 0) {
                        ids.add(fid);
                        ownedList.add(owned);
                        fundCombo.addItem(
                                rs.getString("fund_name") + " | Owned Units: " + owned);
                    }
                }
            }
        } catch (SQLException ex) {
            dbError(ex);
            return;
        }

        if (ids.isEmpty()) {
            loadIntoViewport("Sell Mutual Fund Units",
                    new JLabel("You do not own units in any fund."));
            return;
        }

        JLabel ownedLabel = new JLabel(ownedList.get(0).toString());
        ownedLabel.setFont(fontBold);

        JTextField unitsField = new JTextField();
        unitsField.setFont(fontMain);

        fundCombo.addActionListener(e -> {
            int idx = fundCombo.getSelectedIndex();
            if (idx >= 0 && idx < ownedList.size()) {
                ownedLabel.setText(ownedList.get(idx).toString());
            }
        });

        JLabel l1 = new JLabel("Select Fund");
        l1.setFont(fontMain);
        JLabel l2 = new JLabel("Units Owned");
        l2.setFont(fontMain);
        JLabel l3 = new JLabel("Units to Sell");
        l3.setFont(fontMain);

        p.add(l1);
        p.add(fundCombo);
        p.add(l2);
        p.add(ownedLabel);
        p.add(l3);
        p.add(unitsField);

        JButton sellBtn = styledButton("Confirm Sale");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(sellBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        sellBtn.addActionListener(e -> {
            int idx = fundCombo.getSelectedIndex();
            if (idx < 0) return;

            int id = ids.get(idx);
            try {
                BigDecimal units = new BigDecimal(unitsField.getText().trim());
                BigDecimal owned;
                BigDecimal nav;

                try (Connection con = connect()) {
                    owned = getOwnedUnits(con, id);
                    nav = getNav(con, id);
                }

                if (units.signum() <= 0 || units.compareTo(owned) > 0) {
                    message("Enter a valid number of units within your holdings.");
                    return;
                }

                if (recordTransaction(id, "SELL", units, nav)) {
                    sellFundForm();
                }
            } catch (NumberFormatException ex) {
                message("Enter valid units.");
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("Sell Mutual Fund Units", p);
    }

    private BigDecimal getNav(Connection con, int id) throws SQLException {
        String sql = "SELECT nav FROM fund_catalog WHERE id=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal(1);
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal getOwnedUnits(Connection con, int id) throws SQLException {
        String sql = "SELECT COALESCE(SUM("
                + "CASE WHEN action_type='BUY' THEN units ELSE -units END),0) "
                + "FROM fund_transactions WHERE user_email=? AND fund_id=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, currentEmail);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    private boolean recordTransaction(int id, String action, BigDecimal units, BigDecimal nav) {
        String sql = "INSERT INTO fund_transactions "
                + "(user_email, fund_id, action_type, units, nav) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, currentEmail);
            ps.setInt(2, id);
            ps.setString(3, action);
            ps.setBigDecimal(4, units);
            ps.setBigDecimal(5, nav);
            ps.executeUpdate();

            message(action + " recorded successfully.\n"
                    + "Units: " + units
                    + "\nNAV: ₹" + money(nav)
                    + "\nTotal Value: ₹" + money(units.multiply(nav)));
            return true;
        } catch (SQLException ex) {
            dbError(ex);
            return false;
        }
    }

    private void addOutsideInvestmentForm() {
        JTextField name = new JTextField();
        name.setFont(fontMain);
        JTextField amc = new JTextField();
        amc.setFont(fontMain);
        JTextField units = new JTextField();
        units.setFont(fontMain);
        JTextField buyNav = new JTextField();
        buyNav.setFont(fontMain);
        JTextField currentNav = new JTextField();
        currentNav.setFont(fontMain);

        JComboBox<String> scheme = new JComboBox<>(
                new String[]{"Equity", "Debt", "Hybrid", "Index", "Other"});
        scheme.setFont(fontMain);

        JComboBox<String> risk = new JComboBox<>(
                new String[]{"Low", "Moderate", "High", "Very High"});
        risk.setFont(fontMain);

        JPanel p = new JPanel(new GridLayout(8, 2, 12, 12));
        p.setBackground(cardBg);

        JLabel[] lbls = {
            new JLabel("Fund Name"), new JLabel("AMC Name"),
            new JLabel("Scheme"), new JLabel("Risk Level"),
            new JLabel("Units"), new JLabel("Purchase NAV"),
            new JLabel("Current NAV")
        };
        JComponent[] comps = {name, amc, scheme, risk, units, buyNav, currentNav};

        for (int i = 0; i < lbls.length; i++) {
            lbls[i].setFont(fontMain);
            p.add(lbls[i]);
            p.add(comps[i]);
        }

        JButton saveBtn = styledButton("Save Investment");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(saveBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        saveBtn.addActionListener(e -> {
            try {
                BigDecimal u = new BigDecimal(units.getText().trim());
                BigDecimal b = new BigDecimal(buyNav.getText().trim());
                BigDecimal c = new BigDecimal(currentNav.getText().trim());

                if (name.getText().trim().isEmpty()
                        || u.signum() <= 0 || b.signum() <= 0 || c.signum() <= 0) {
                    message("Enter valid positive numbers for outside investment.");
                    return;
                }

                String sql = "INSERT INTO outside_holdings "
                        + "(user_email, fund_name, amc_name, scheme, risk_level, "
                        + "units, purchase_nav, current_nav) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

                try (Connection con = connect();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, currentEmail);
                    ps.setString(2, name.getText().trim());
                    ps.setString(3, amc.getText().trim());
                    ps.setString(4, scheme.getSelectedItem().toString());
                    ps.setString(5, risk.getSelectedItem().toString());
                    ps.setBigDecimal(6, u);
                    ps.setBigDecimal(7, b);
                    ps.setBigDecimal(8, c);
                    ps.executeUpdate();
                }

                addOutsideInvestmentForm();
                message("Outside investment recorded.");
            } catch (NumberFormatException ex) {
                message("Enter valid numeric values.");
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("Add Outside Investment", p);
    }

    // ---------------- PORTFOLIO, COMPARISON & CALCULATORS ----------------

    private void showPortfolioInViewport() {
        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal current = BigDecimal.ZERO;
        BigDecimal sold = BigDecimal.ZERO;

        StringBuilder report = new StringBuilder("MY PORTFOLIO REPORT\n\n");

        String sql = "SELECT f.fund_name, "
                + "SUM(CASE WHEN t.action_type='BUY' THEN t.units ELSE -t.units END) AS units, "
                + "SUM(CASE WHEN t.action_type='BUY' THEN t.units*t.nav ELSE 0 END) AS bought, "
                + "SUM(CASE WHEN t.action_type='SELL' THEN t.units*t.nav ELSE 0 END) AS sold, "
                + "f.nav FROM fund_transactions t "
                + "JOIN fund_catalog f ON t.fund_id=f.id "
                + "WHERE t.user_email=? GROUP BY f.id, f.fund_name, f.nav";

        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, currentEmail);

            try (ResultSet rs = ps.executeQuery()) {
                report.append("APPLICATION INVESTMENTS:\n");
                while (rs.next()) {
                    BigDecimal units = rs.getBigDecimal("units");
                    BigDecimal bought = rs.getBigDecimal("bought");
                    BigDecimal sale = rs.getBigDecimal("sold");
                    BigDecimal nav = rs.getBigDecimal("nav");
                    BigDecimal value = units.multiply(nav);

                    invested = invested.add(bought);
                    current = current.add(value);
                    sold = sold.add(sale);

                    report.append("• ")
                            .append(rs.getString("fund_name"))
                            .append(" | Units: ").append(units)
                            .append(" | Current Value: ₹").append(money(value))
                            .append("\n");
                }
            }

            String outside = "SELECT fund_name, units, purchase_nav, current_nav "
                    + "FROM outside_holdings WHERE user_email=?";

            try (PreparedStatement ps2 = con.prepareStatement(outside)) {
                ps2.setString(1, currentEmail);

                try (ResultSet rs = ps2.executeQuery()) {
                    report.append("\nOUTSIDE INVESTMENTS:\n");
                    while (rs.next()) {
                        BigDecimal u = rs.getBigDecimal("units");
                        BigDecimal b = rs.getBigDecimal("purchase_nav");
                        BigDecimal c = rs.getBigDecimal("current_nav");

                        invested = invested.add(u.multiply(b));
                        BigDecimal currentValue = u.multiply(c);
                        current = current.add(currentValue);

                        report.append("• ")
                                .append(rs.getString("fund_name"))
                                .append(" | Units: ").append(u)
                                .append(" | Current Value: ₹").append(money(currentValue))
                                .append("\n");
                    }
                }
            }

            BigDecimal profit = current.add(sold).subtract(invested);
            BigDecimal percent = BigDecimal.ZERO;

            if (invested.signum() > 0) {
                percent = profit.multiply(new BigDecimal("100"))
                        .divide(invested, 2, RoundingMode.HALF_UP);
            }

            report.append("\n--------------------------------------------------\n")
                    .append("Total Amount Invested: ₹").append(money(invested)).append("\n")
                    .append("Current Portfolio Value: ₹").append(money(current)).append("\n")
                    .append("Amount Received from Sales: ₹").append(money(sold)).append("\n")
                    .append("Overall Profit/Loss: ₹").append(money(profit)).append("\n")
                    .append("Percentage Return: ").append(percent).append("%");

            JTextArea area = new JTextArea(report.toString());
            area.setFont(fontMain);
            area.setEditable(false);
            area.setBackground(cardBg);
            area.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            loadIntoViewport("My Portfolio", new JScrollPane(area));
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private void compareFundsInViewport() {
        String sql = "SELECT id, fund_name FROM fund_catalog";

        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            ArrayList<Integer> ids = new ArrayList<>();
            ArrayList<String> names = new ArrayList<>();

            while (rs.next()) {
                ids.add(rs.getInt("id"));
                names.add(rs.getString("fund_name"));
            }

            if (names.size() < 2) {
                loadIntoViewport("Compare Funds",
                        new JLabel("At least two funds are required in catalog to compare."));
                return;
            }

            JList<String> list = new JList<>(names.toArray(new String[0]));
            list.setFont(fontMain);
            list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

            JScrollPane listScroll = new JScrollPane(list);
            listScroll.setPreferredSize(new Dimension(300, 180));

            JButton compareBtn = styledButton("Compare Selected Funds");

            JPanel p = new JPanel(new BorderLayout(12, 12));
            p.setBackground(cardBg);

            JLabel lbl = new JLabel("Select at least two funds to compare (Ctrl/Cmd + Click):");
            lbl.setFont(fontMain);

            p.add(lbl, BorderLayout.NORTH);
            p.add(listScroll, BorderLayout.CENTER);
            p.add(compareBtn, BorderLayout.SOUTH);

            compareBtn.addActionListener(e -> {
                int[] selected = list.getSelectedIndices();
                if (selected.length < 2) {
                    message("Select at least two funds.");
                    return;
                }

                StringBuilder output = new StringBuilder("FUND COMPARISON RESULTS\n\n");
                BigDecimal best = null;
                String bestName = "";

                try (Connection c = connect()) {
                    for (int index : selected) {
                        int id = ids.get(index);
                        String q = "SELECT fund_name, scheme, risk_level, nav "
                                + "FROM fund_catalog WHERE id=?";

                        try (PreparedStatement ps = c.prepareStatement(q)) {
                            ps.setInt(1, id);
                            try (ResultSet fr = ps.executeQuery()) {
                                if (!fr.next()) continue;

                                String fund = fr.getString("fund_name");
                                BigDecimal nav = fr.getBigDecimal("nav");

                                output.append("Fund: ").append(fund)
                                        .append("\nCategory: ").append(fr.getString("scheme"))
                                        .append("\nRisk: ").append(fr.getString("risk_level"))
                                        .append("\nCurrent NAV: ₹").append(money(nav));

                                String h = "SELECT nav FROM nav_history "
                                        + "WHERE fund_id=? ORDER BY nav_date ASC, id ASC LIMIT 1";
                                String h2 = "SELECT nav FROM nav_history "
                                        + "WHERE fund_id=? ORDER BY nav_date DESC, id DESC LIMIT 1";

                                BigDecimal oldNav = null;
                                BigDecimal newNav = null;

                                try (PreparedStatement hp = c.prepareStatement(h)) {
                                    hp.setInt(1, id);
                                    try (ResultSet hr = hp.executeQuery()) {
                                        if (hr.next()) oldNav = hr.getBigDecimal(1);
                                    }
                                }

                                try (PreparedStatement hp = c.prepareStatement(h2)) {
                                    hp.setInt(1, id);
                                    try (ResultSet hr = hp.executeQuery()) {
                                        if (hr.next()) newNav = hr.getBigDecimal(1);
                                    }
                                }

                                if (oldNav != null && newNav != null && oldNav.signum() > 0) {
                                    BigDecimal ret = newNav.subtract(oldNav)
                                            .multiply(new BigDecimal("100"))
                                            .divide(oldNav, 2, RoundingMode.HALF_UP);

                                    output.append("\nRecorded NAV change: ").append(ret).append("%");

                                    if (best == null || ret.compareTo(best) > 0) {
                                        best = ret;
                                        bestName = fund;
                                    }
                                } else {
                                    output.append("\nNAV history not available.");
                                }

                                output.append("\n\n");
                            }
                        }
                    }
                } catch (SQLException ex) {
                    dbError(ex);
                    return;
                }

                if (best != null) {
                    output.append("Best recorded NAV performer: ")
                            .append(bestName).append(" (").append(best).append("%)");
                } else {
                    output.append("Not enough NAV history to compare returns.");
                }

                JTextArea area = new JTextArea(output.toString());
                area.setFont(fontMain);
                area.setEditable(false);
                area.setBackground(cardBg);

                p.removeAll();
                p.add(new JScrollPane(area), BorderLayout.CENTER);
                p.revalidate();
                p.repaint();
            });

            loadIntoViewport("Compare Funds", p);
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private void assessRiskForm() {
        JComboBox<String> q1 = new JComboBox<>(new String[]{"Low", "Moderate", "High"});
        q1.setFont(fontMain);
        JComboBox<String> q2 = new JComboBox<>(
                new String[]{"Less than 1 year", "1 to 5 years", "More than 5 years"});
        q2.setFont(fontMain);
        JComboBox<String> q3 = new JComboBox<>(
                new String[]{"Avoid losses", "Accept small changes", "Accept large changes"});
        q3.setFont(fontMain);

        JPanel p = new JPanel(new GridLayout(4, 2, 12, 12));
        p.setBackground(cardBg);

        JLabel l1 = new JLabel("Risk Tolerance");
        l1.setFont(fontMain);
        JLabel l2 = new JLabel("Investment Horizon");
        l2.setFont(fontMain);
        JLabel l3 = new JLabel("Market Volatility Reaction");
        l3.setFont(fontMain);

        p.add(l1);
        p.add(q1);
        p.add(l2);
        p.add(q2);
        p.add(l3);
        p.add(q3);

        JButton submitBtn = styledButton("Calculate Risk Profile");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(submitBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        submitBtn.addActionListener(e -> {
            int score = q1.getSelectedIndex() + q2.getSelectedIndex() + q3.getSelectedIndex();
            String risk = (score <= 1) ? "Low" : (score <= 4) ? "Moderate" : "High";

            try (Connection con = connect()) {
                String sql = "INSERT INTO risk_assessment (user_email, risk_level, score) "
                        + "VALUES (?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE risk_level=VALUES(risk_level), score=VALUES(score)";

                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, currentEmail);
                    ps.setString(2, risk);
                    ps.setInt(3, score);
                    ps.executeUpdate();
                }

                StringBuilder output = new StringBuilder();
                output.append("Your Risk Category: ").append(risk)
                        .append("\n\nRecommended Funds:\n");

                String query = "SELECT fund_name, scheme FROM fund_catalog WHERE LOWER(risk_level)=?";
                try (PreparedStatement ps = con.prepareStatement(query)) {
                    ps.setString(1, risk.toLowerCase());
                    try (ResultSet rs = ps.executeQuery()) {
                        boolean found = false;
                        while (rs.next()) {
                            found = true;
                            output.append("\n• ")
                                    .append(rs.getString("fund_name"))
                                    .append(" - ")
                                    .append(rs.getString("scheme"));
                        }
                        if (!found) {
                            output.append("\nNo matching funds found in catalog.");
                        }
                    }
                }

                JTextArea area = new JTextArea(output.toString());
                area.setFont(fontMain);
                area.setEditable(false);
                area.setBackground(cardBg);

                loadIntoViewport("Risk Assessment Results", new JScrollPane(area));
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("Risk Assessment", p);
    }

    private void addMySipForm() {
        JComboBox<String> sipList = new JComboBox<>();
        sipList.setFont(fontMain);

        ArrayList<String> funds = new ArrayList<>();
        ArrayList<String> frequencies = new ArrayList<>();
        ArrayList<BigDecimal> minimums = new ArrayList<>();

        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM sip_catalog ORDER BY sip_name")) {

            while (rs.next()) {
                sipList.addItem(rs.getString("sip_name"));
                funds.add(rs.getString("fund_name"));
                frequencies.add(rs.getString("frequency"));
                minimums.add(rs.getBigDecimal("minimum_amount"));
            }
        } catch (SQLException ex) {
            dbError(ex);
            return;
        }

        if (funds.isEmpty()) {
            loadIntoViewport("Add My SIP",
                    new JLabel("No SIP plans available. Contact administrator."));
            return;
        }

        JLabel fundLabel = new JLabel();
        fundLabel.setFont(fontBold);
        JLabel frequencyLabel = new JLabel();
        frequencyLabel.setFont(fontMain);
        JLabel minimumLabel = new JLabel();
        minimumLabel.setFont(fontMain);

        JTextField amount = new JTextField();
        amount.setFont(fontMain);
        JTextField date = new JTextField();
        date.setFont(fontMain);

        Runnable updateDetails = () -> {
            int i = sipList.getSelectedIndex();
            if (i >= 0) {
                fundLabel.setText(funds.get(i));
                frequencyLabel.setText(frequencies.get(i));
                minimumLabel.setText("₹" + money(minimums.get(i)));
            }
        };

        sipList.addActionListener(e -> updateDetails.run());
        updateDetails.run();

        JPanel p = new JPanel(new GridLayout(7, 2, 12, 12));
        p.setBackground(cardBg);

        JLabel[] lbls = {
            new JLabel("Select SIP Plan"), new JLabel("Fund Name"),
            new JLabel("Frequency"), new JLabel("Minimum Amount"),
            new JLabel("Your SIP Amount"), new JLabel("Start Date (YYYY-MM-DD)")
        };
        JComponent[] comps = {sipList, fundLabel, frequencyLabel, minimumLabel, amount, date};

        for (int i = 0; i < lbls.length; i++) {
            lbls[i].setFont(fontMain);
            p.add(lbls[i]);
            p.add(comps[i]);
        }

        JButton saveBtn = styledButton("Save Personal SIP");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(saveBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        saveBtn.addActionListener(e -> {
            try {
                int i = sipList.getSelectedIndex();
                if (i < 0) {
                    message("Select a SIP.");
                    return;
                }

                BigDecimal a = new BigDecimal(amount.getText().trim());
                Date d = Date.valueOf(date.getText().trim());

                if (a.signum() <= 0 || a.compareTo(minimums.get(i)) < 0) {
                    message("Amount must be equal to or greater than minimum SIP amount.");
                    return;
                }

                String sql = "INSERT INTO user_sips "
                        + "(user_email, sip_name, fund_name, amount, frequency, start_date) "
                        + "VALUES (?, ?, ?, ?, ?, ?)";

                try (Connection con = connect();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, currentEmail);
                    ps.setString(2, sipList.getSelectedItem().toString());
                    ps.setString(3, funds.get(i));
                    ps.setBigDecimal(4, a);
                    ps.setString(5, frequencies.get(i));
                    ps.setDate(6, d);
                    ps.executeUpdate();
                }

                addMySipForm();
                message("Personal SIP created successfully.");
            } catch (NumberFormatException ex) {
                message("Enter a valid amount.");
            } catch (IllegalArgumentException ex) {
                message("Enter date in YYYY-MM-DD format.");
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("Add My SIP", p);
    }

    private void showMySipsInViewport() {
        String sql = "SELECT sip_name AS `SIP Name`, "
                + "fund_name AS Fund, amount AS Amount, "
                + "frequency AS Frequency, start_date AS `Start Date` "
                + "FROM user_sips WHERE user_email=?";

        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, currentEmail);
            try (ResultSet rs = ps.executeQuery()) {
                JTable table = new JTable(modelFrom(rs));
                table.setFont(fontMain);
                table.setRowHeight(28);
                table.getTableHeader().setFont(fontBold);
                loadIntoViewport("My SIPs", new JScrollPane(table));
            }
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private void sipCalculatorForm() {
        JTextField amountField = new JTextField();
        amountField.setFont(fontMain);
        JTextField yearsField = new JTextField();
        yearsField.setFont(fontMain);
        JTextField rateField = new JTextField();
        rateField.setFont(fontMain);

        JPanel p = new JPanel(new GridLayout(4, 2, 12, 12));
        p.setBackground(cardBg);

        JLabel l1 = new JLabel("Monthly SIP Amount");
        l1.setFont(fontMain);
        JLabel l2 = new JLabel("Investment Period (Years)");
        l2.setFont(fontMain);
        JLabel l3 = new JLabel("Expected Annual Return (%)");
        l3.setFont(fontMain);

        p.add(l1);
        p.add(amountField);
        p.add(l2);
        p.add(yearsField);
        p.add(l3);
        p.add(rateField);

        JButton calcBtn = styledButton("Calculate Returns");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(calcBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        calcBtn.addActionListener(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                int years = Integer.parseInt(yearsField.getText().trim());
                double rate = Double.parseDouble(rateField.getText().trim());

                if (!Double.isFinite(amount) || !Double.isFinite(rate)
                        || amount <= 0 || years <= 0 || rate < 0) {
                    message("Enter valid positive values.");
                    return;
                }

                int months = years * 12;
                double monthlyRate = rate / 1200.0;
                double value = (monthlyRate == 0)
                        ? amount * months
                        : amount * (Math.pow(1 + monthlyRate, months) - 1)
                                / monthlyRate * (1 + monthlyRate);

                double invested = amount * months;
                double profit = value - invested;

                String res = "SIP CALCULATOR RESULTS\n\n"
                        + "Monthly SIP: ₹" + String.format("%.2f", amount)
                        + "\nPeriod: " + years + " years"
                        + "\nExpected return: " + rate + "%"
                        + "\nTotal invested: ₹" + String.format("%.2f", invested)
                        + "\nEstimated value: ₹" + String.format("%.2f", value)
                        + "\nEstimated profit: ₹" + String.format("%.2f", profit);

                JTextArea area = new JTextArea(res);
                area.setFont(fontMain);
                area.setEditable(false);
                area.setBackground(cardBg);

                JPanel resultPanel = new JPanel(new BorderLayout(12, 12));
                resultPanel.setBackground(cardBg);
                resultPanel.add(p, BorderLayout.NORTH);
                resultPanel.add(new JScrollPane(area), BorderLayout.CENTER);

                loadIntoViewport("SIP Calculator", resultPanel);
            } catch (NumberFormatException ex) {
                message("Enter valid numbers.");
            } catch (ArithmeticException ex) {
                message("The entered values are too large to calculate.");
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("SIP Calculator", p);
    }

    private void investmentGoalForm() {
        JTextField name = new JTextField();
        name.setFont(fontMain);
        JTextField target = new JTextField();
        target.setFont(fontMain);
        JTextField months = new JTextField();
        months.setFont(fontMain);

        JPanel p = new JPanel(new GridLayout(4, 2, 12, 12));
        p.setBackground(cardBg);

        JLabel l1 = new JLabel("Goal Name");
        l1.setFont(fontMain);
        JLabel l2 = new JLabel("Target Amount");
        l2.setFont(fontMain);
        JLabel l3 = new JLabel("Time Period (Months)");
        l3.setFont(fontMain);

        p.add(l1);
        p.add(name);
        p.add(l2);
        p.add(target);
        p.add(l3);
        p.add(months);

        JButton saveBtn = styledButton("Save Goal");
        JButton cancelBtn = secondaryButton("Cancel");

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnBar.setBackground(cardBg);
        btnBar.add(cancelBtn);
        btnBar.add(saveBtn);

        p.add(new JLabel(""));
        p.add(btnBar);

        saveBtn.addActionListener(e -> {
            try {
                BigDecimal amount = new BigDecimal(target.getText().trim());
                int m = Integer.parseInt(months.getText().trim());

                if (name.getText().trim().isEmpty() || amount.signum() <= 0 || m <= 0) {
                    message("Enter valid goal details.");
                    return;
                }

                String goalName = name.getText().trim();
                String sql = "INSERT INTO investment_goals "
                        + "(user_email, goal_name, target_amount, months) "
                        + "VALUES (?, ?, ?, ?)";

                try (Connection con = connect();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, currentEmail);
                    ps.setString(2, goalName);
                    ps.setBigDecimal(3, amount);
                    ps.setInt(4, m);
                    ps.executeUpdate();
                }

                BigDecimal monthly = amount.divide(
                        new BigDecimal(m), 2, RoundingMode.HALF_UP);

                investmentGoalForm();
                message("Goal saved successfully!\n"
                        + "Goal: " + goalName
                        + "\nTarget: ₹" + money(amount)
                        + "\nMonthly investment needed: ₹" + monthly);
            } catch (NumberFormatException ex) {
                message("Enter valid numbers.");
            } catch (SQLException ex) {
                dbError(ex);
            }
        });

        cancelBtn.addActionListener(e -> clearViewport());
        loadIntoViewport("Investment Goal", p);
    }

    private void showMyTransactionsInViewport() {
        String sql = "SELECT t.id AS `Transaction ID`, "
                + "f.fund_name AS Fund, t.action_type AS Action, "
                + "t.units AS Units, t.nav AS NAV, "
                + "(t.units*t.nav) AS Value, "
                + "t.transaction_date AS Date "
                + "FROM fund_transactions t "
                + "LEFT JOIN fund_catalog f ON t.fund_id=f.id "
                + "WHERE t.user_email=? ORDER BY t.transaction_date DESC";

        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, currentEmail);
            try (ResultSet rs = ps.executeQuery()) {
                JTable table = new JTable(modelFrom(rs));
                table.setFont(fontMain);
                table.setRowHeight(28);
                table.getTableHeader().setFont(fontBold);
                loadIntoViewport("My Transactions", new JScrollPane(table));
            }
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private void showReportInViewport() {
        String[] queries = {
            "SELECT COUNT(*) FROM fund_catalog",
            "SELECT COUNT(*) FROM sip_catalog",
            "SELECT COUNT(*) FROM users WHERE UPPER(CATEGORY)='USER'",
            "SELECT COUNT(*) FROM fund_transactions",
            "SELECT COUNT(*) FROM outside_holdings",
            "SELECT COUNT(*) FROM user_sips"
        };

        String[] labels = {
            "Available mutual funds: ",
            "Available SIP names: ",
            "Registered users: ",
            "Buy/sell transactions: ",
            "Outside investments: ",
            "Personal SIP records: "
        };

        StringBuilder report = new StringBuilder("ADMIN SYSTEM REPORTS SUMMARY\n\n");

        try (Connection con = connect();
             Statement st = con.createStatement()) {
            for (int i = 0; i < queries.length; i++) {
                try (ResultSet rs = st.executeQuery(queries[i])) {
                    if (rs.next()) {
                        report.append("• ").append(labels[i]).append(rs.getInt(1)).append("\n");
                    }
                }
            }

            JTextArea area = new JTextArea(report.toString());
            area.setFont(fontMain);
            area.setEditable(false);
            area.setBackground(cardBg);

            loadIntoViewport("View Reports", new JScrollPane(area));
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private void showTableInViewport(String title, String sql) {
        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            JTable table = new JTable(modelFrom(rs));
            table.setFont(fontMain);
            table.setRowHeight(28);
            table.getTableHeader().setFont(fontBold);
            loadIntoViewport(title, new JScrollPane(table));
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private void showProfileInViewport() {
        String sql = "SELECT name, gender, dob, email, phone, address, CATEGORY "
                + "FROM users WHERE email=?";

        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, currentEmail);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String info = "ACCOUNT PROFILE DETAILS\n\n"
                            + "Name: " + rs.getString("name") + "\n"
                            + "Gender: " + rs.getString("gender") + "\n"
                            + "DOB: " + rs.getDate("dob") + "\n"
                            + "Email: " + rs.getString("email") + "\n"
                            + "Phone: " + rs.getString("phone") + "\n"
                            + "Address: " + rs.getString("address") + "\n"
                            + "Account Type: " + rs.getString("CATEGORY");

                    JTextArea area = new JTextArea(info);
                    area.setFont(fontMain);
                    area.setEditable(false);
                    area.setBackground(cardBg);

                    loadIntoViewport("My Profile", new JScrollPane(area));
                } else {
                    loadIntoViewport("My Profile", new JLabel("Profile not found."));
                }
            }
        } catch (SQLException ex) {
            dbError(ex);
        }
    }

    private DefaultTableModel modelFrom(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();

        DefaultTableModel model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (int i = 1; i <= md.getColumnCount(); i++) {
            model.addColumn(md.getColumnLabel(i));
        }

        while (rs.next()) {
            Object[] row = new Object[md.getColumnCount()];
            for (int i = 1; i <= row.length; i++) {
                row[i - 1] = rs.getObject(i);
            }
            model.addRow(row);
        }

        return model;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MutualFundManager::new);
    }
}
