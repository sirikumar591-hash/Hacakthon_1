package com.electricity.ui;

import com.electricity.database.DatabaseHelper;
import com.electricity.database.DatabaseHelper.UserSession;
import com.electricity.model.Consumer;
import com.electricity.model.Bill;
import com.electricity.model.Rates;
import com.electricity.ui.components.AnalyticsPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

public class AdminDashboardFrame extends JFrame {
    private final DatabaseHelper dbHelper;
    private final UserSession session;

    // UI Panels
    private JPanel sidebarPanel;
    private JPanel mainContentPanel;
    private CardLayout cardLayout;

    // Colors
    private final Color primaryColor = new Color(41, 128, 185);
    private final Color secondaryColor = new Color(44, 62, 80);
    private final Color bgColor = new Color(245, 247, 250);

    // Sidebar navigation buttons
    private JButton btnDash, btnConsumers, btnBillGen, btnLedger, btnSettings, btnLogout;
    private JButton activeBtn;

    public AdminDashboardFrame(DatabaseHelper dbHelper, UserSession session) {
        this.dbHelper = dbHelper;
        this.session = session;

        setTitle("ElectraBill - Administrator Portal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1150, 750);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(1000, 650));

        JPanel layoutPanel = new JPanel(new BorderLayout());
        add(layoutPanel);

        // Build Sidebar
        buildSidebar();
        layoutPanel.add(sidebarPanel, BorderLayout.WEST);

        // Build Main Content
        cardLayout = new CardLayout();
        mainContentPanel = new JPanel(cardLayout);
        mainContentPanel.setBackground(bgColor);

        // Add views
        mainContentPanel.add(createDashboardPanel(), "DASHBOARD");
        mainContentPanel.add(createConsumersPanel(), "CONSUMERS");
        mainContentPanel.add(createBillGenPanel(), "BILLGEN");
        mainContentPanel.add(createLedgerPanel(), "LEDGER");
        mainContentPanel.add(createSettingsPanel(), "SETTINGS");

        layoutPanel.add(mainContentPanel, BorderLayout.CENTER);

        // Show Dashboard first
        switchView("DASHBOARD", btnDash);
    }

    private void buildSidebar() {
        sidebarPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, secondaryColor, getWidth(), getHeight(), new Color(24, 33, 43));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        sidebarPanel.setPreferredSize(new Dimension(240, getHeight()));
        sidebarPanel.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 15, 10, 15);
        gbc.gridx = 0;
        gbc.gridy = 0;

        // Branding
        JLabel lblLogo = new JLabel("⚡ ElectraBill");
        lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblLogo.setForeground(Color.WHITE);
        lblLogo.setHorizontalAlignment(SwingConstants.CENTER);
        sidebarPanel.add(lblLogo, gbc);

        gbc.gridy++;
        JLabel lblUser = new JLabel("Admin: " + session.getUsername());
        lblUser.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblUser.setForeground(new Color(189, 195, 199));
        lblUser.setHorizontalAlignment(SwingConstants.CENTER);
        sidebarPanel.add(lblUser, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(30, 0, 5, 0);

        // Navigation Buttons
        btnDash = createSidebarBtn("Dashboard", "DASHBOARD");
        sidebarPanel.add(btnDash, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(5, 0, 5, 0);
        btnConsumers = createSidebarBtn("Consumers", "CONSUMERS");
        sidebarPanel.add(btnConsumers, gbc);

        gbc.gridy++;
        btnBillGen = createSidebarBtn("Generate Bill", "BILLGEN");
        sidebarPanel.add(btnBillGen, gbc);

        gbc.gridy++;
        btnLedger = createSidebarBtn("Billing Ledger", "LEDGER");
        sidebarPanel.add(btnLedger, gbc);

        gbc.gridy++;
        btnSettings = createSidebarBtn("Settings & Rates", "SETTINGS");
        sidebarPanel.add(btnSettings, gbc);

        // Spacer to push Logout to bottom
        gbc.gridy++;
        gbc.weighty = 1.0;
        sidebarPanel.add(Box.createGlue(), gbc);

        gbc.gridy++;
        gbc.weighty = 0.0;
        gbc.insets = new Insets(10, 0, 20, 0);
        btnLogout = new JButton("Log Out");
        btnLogout.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnLogout.setBackground(new Color(192, 57, 43));
        btnLogout.setForeground(Color.WHITE);
        btnLogout.addActionListener(e -> handleLogout());
        sidebarPanel.add(btnLogout, gbc);
    }

    private JButton createSidebarBtn(String text, String cardName) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMargin(new Insets(10, 20, 10, 20));
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setForeground(new Color(200, 214, 229));
        btn.addActionListener(e -> switchView(cardName, btn));
        return btn;
    }

    private void switchView(String cardName, JButton btn) {
        cardLayout.show(mainContentPanel, cardName);

        // Style the active button
        if (activeBtn != null) {
            activeBtn.setForeground(new Color(200, 214, 229));
            activeBtn.setOpaque(false);
            activeBtn.setContentAreaFilled(false);
        }
        activeBtn = btn;
        activeBtn.setForeground(Color.WHITE);
        activeBtn.setContentAreaFilled(true);
        activeBtn.setBackground(primaryColor);

        // If switching to dashboard, refresh the analytics data
        if ("DASHBOARD".equals(cardName)) {
            refreshAnalytics();
        }
    }

    private void handleLogout() {
        this.dispose();
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(dbHelper);
            loginFrame.setVisible(true);
        });
    }

    // ==========================================
    // 1. DASHBOARD VIEW
    // ==========================================
    private AnalyticsPanel analyticsPanel;

    private JPanel createDashboardPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(20, 20, 5, 20));
        header.setOpaque(false);

        JLabel lblTitle = new JLabel("Overview Dashboard");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        header.add(lblTitle, BorderLayout.WEST);

        JButton btnRefresh = new JButton("🔄 Refresh Data");
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRefresh.addActionListener(e -> refreshAnalytics());
        header.add(btnRefresh, BorderLayout.EAST);

        outer.add(header, BorderLayout.NORTH);

        analyticsPanel = new AnalyticsPanel();
        outer.add(analyticsPanel, BorderLayout.CENTER);

        return outer;
    }

    private void refreshAnalytics() {
        List<Bill> bills = dbHelper.getAllBills();
        List<Consumer> consumers = dbHelper.getAllConsumers();

        double rev = 0;
        double pend = 0;
        double units = 0;

        for (Bill b : bills) {
            units += b.getUnitsConsumed();
            if ("Paid".equalsIgnoreCase(b.getStatus())) {
                rev += b.getTotalAmount();
            } else {
                pend += b.getTotalAmount();
            }
        }

        Map<String, Double> monthlyCons = new LinkedHashMap<>();
        // Pre-fill with recent months for visual continuity
        String[] monthsOrder = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        for (String m : monthsOrder) {
            monthlyCons.put(m, 0.0);
        }

        for (Bill b : bills) {
            String mKey = b.getMonth().substring(0, Math.min(3, b.getMonth().length()));
            if (monthlyCons.containsKey(mKey)) {
                monthlyCons.put(mKey, monthlyCons.get(mKey) + b.getUnitsConsumed());
            }
        }

        // Clean out empty months if needed, but keeping them looks nice on graph
        analyticsPanel.setData(rev, pend, consumers.size(), units, monthlyCons);
    }

    // ==========================================
    // 2. CONSUMERS REGISTRY VIEW
    // ==========================================
    private DefaultTableModel consumerModel;
    private JTable consumerTable;
    private JTextField txtCId, txtCName, txtCMeter, txtCAddress, txtCPhone, txtCEmail, txtCPassword;
    private JComboBox<String> cmbCPhase, cmbCConnType;

    private JPanel createConsumersPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setOpaque(false);

        // Left form
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Register / Edit Consumer"),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        formPanel.setPreferredSize(new Dimension(320, getHeight()));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 0, 5, 0);
        gbc.gridx = 0;
        gbc.gridy = 0;

        txtCId = new JTextField();
        txtCId.putClientProperty("JTextField.placeholderText", "e.g., CON1001");
        addFormInput(formPanel, gbc, "Consumer ID:", txtCId);

        txtCName = new JTextField();
        addFormInput(formPanel, gbc, "Full Name:", txtCName);

        txtCMeter = new JTextField();
        addFormInput(formPanel, gbc, "Meter Number:", txtCMeter);

        txtCAddress = new JTextField();
        addFormInput(formPanel, gbc, "Address:", txtCAddress);

        txtCPhone = new JTextField();
        addFormInput(formPanel, gbc, "Phone:", txtCPhone);

        txtCEmail = new JTextField();
        addFormInput(formPanel, gbc, "Email:", txtCEmail);

        cmbCPhase = new JComboBox<>(new String[]{"Single Phase", "Three Phase"});
        addFormInput(formPanel, gbc, "Phase:", cmbCPhase);

        cmbCConnType = new JComboBox<>(new String[]{"Domestic", "Commercial"});
        addFormInput(formPanel, gbc, "Type:", cmbCConnType);

        txtCPassword = new JTextField();
        txtCPassword.putClientProperty("JTextField.placeholderText", "Account Password");
        addFormInput(formPanel, gbc, "Password:", txtCPassword);

        // Buttons
        gbc.gridy++;
        gbc.insets = new Insets(15, 0, 5, 0);
        JPanel btnPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        btnPanel.setOpaque(false);
        JButton btnAdd = new JButton("Register");
        btnAdd.setBackground(new Color(46, 204, 113));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.addActionListener(this::handleAddConsumer);

        JButton btnUpdate = new JButton("Update");
        btnUpdate.setBackground(new Color(241, 196, 15));
        btnUpdate.setForeground(Color.BLACK);
        btnUpdate.addActionListener(this::handleUpdateConsumer);

        JButton btnDelete = new JButton("Delete");
        btnDelete.setBackground(new Color(231, 76, 60));
        btnDelete.setForeground(Color.WHITE);
        btnDelete.addActionListener(this::handleDeleteConsumer);

        JButton btnClear = new JButton("Clear");
        btnClear.addActionListener(e -> clearConsumerForm());

        btnPanel.add(btnAdd);
        btnPanel.add(btnUpdate);
        btnPanel.add(btnDelete);
        btnPanel.add(btnClear);
        formPanel.add(btnPanel, gbc);

        panel.add(formPanel, BorderLayout.WEST);

        // Right table display
        JPanel rightPanel = new JPanel(new BorderLayout(10, 10));
        rightPanel.setOpaque(false);

        JPanel searchPanel = new JPanel(new BorderLayout(5, 5));
        searchPanel.setOpaque(false);
        JTextField txtSearch = new JTextField();
        txtSearch.putClientProperty("JTextField.placeholderText", "Search by Consumer ID, Name or Meter Number...");
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtSearch.addCaretListener(e -> filterConsumers(txtSearch.getText().trim()));
        searchPanel.add(new JLabel("🔍 Search:"), BorderLayout.WEST);
        searchPanel.add(txtSearch, BorderLayout.CENTER);
        rightPanel.add(searchPanel, BorderLayout.NORTH);

        consumerModel = new DefaultTableModel(new String[]{"ID", "Name", "Meter No", "Address", "Phone", "Email", "Phase", "Type"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        consumerTable = new JTable(consumerModel);
        consumerTable.setRowHeight(25);
        consumerTable.getSelectionModel().addListSelectionListener(e -> populateConsumerFields());
        rightPanel.add(new JScrollPane(consumerTable), BorderLayout.CENTER);

        panel.add(rightPanel, BorderLayout.CENTER);

        loadConsumersTable();
        return panel;
    }

    private void addFormInput(JPanel p, GridBagConstraints gbc, String labelText, JComponent input) {
        gbc.gridy++;
        p.add(new JLabel(labelText), gbc);
        gbc.gridy++;
        p.add(input, gbc);
    }

    private void loadConsumersTable() {
        consumerModel.setRowCount(0);
        List<Consumer> list = dbHelper.getAllConsumers();
        for (Consumer c : list) {
            consumerModel.addRow(new Object[]{c.getConsumerId(), c.getName(), c.getMeterNo(), c.getAddress(), c.getPhone(), c.getEmail(), c.getPhase(), c.getConnectionType()});
        }
    }

    private void filterConsumers(String query) {
        if (query.isEmpty()) {
            loadConsumersTable();
            return;
        }
        consumerModel.setRowCount(0);
        List<Consumer> list = dbHelper.getAllConsumers();
        for (Consumer c : list) {
            if (c.getConsumerId().toLowerCase().contains(query.toLowerCase()) ||
                c.getName().toLowerCase().contains(query.toLowerCase()) ||
                c.getMeterNo().toLowerCase().contains(query.toLowerCase())) {
                consumerModel.addRow(new Object[]{c.getConsumerId(), c.getName(), c.getMeterNo(), c.getAddress(), c.getPhone(), c.getEmail(), c.getPhase(), c.getConnectionType()});
            }
        }
    }

    private void populateConsumerFields() {
        int row = consumerTable.getSelectedRow();
        if (row != -1) {
            txtCId.setText((String) consumerModel.getValueAt(row, 0));
            txtCId.setEditable(false);
            txtCName.setText((String) consumerModel.getValueAt(row, 1));
            txtCMeter.setText((String) consumerModel.getValueAt(row, 2));
            txtCAddress.setText((String) consumerModel.getValueAt(row, 3));
            txtCPhone.setText((String) consumerModel.getValueAt(row, 4));
            txtCEmail.setText((String) consumerModel.getValueAt(row, 5));
            cmbCPhase.setSelectedItem(consumerModel.getValueAt(row, 6));
            cmbCConnType.setSelectedItem(consumerModel.getValueAt(row, 7));
            txtCPassword.setText(""); // Keep password empty unless changing
            txtCPassword.setEnabled(false); // Do not support updating password from this general CRUD for safety
        }
    }

    private void clearConsumerForm() {
        txtCId.setText("");
        txtCId.setEditable(true);
        txtCName.setText("");
        txtCMeter.setText("");
        txtCAddress.setText("");
        txtCPhone.setText("");
        txtCEmail.setText("");
        cmbCPhase.setSelectedIndex(0);
        cmbCConnType.setSelectedIndex(0);
        txtCPassword.setText("");
        txtCPassword.setEnabled(true);
        consumerTable.clearSelection();
    }

    private void handleAddConsumer(ActionEvent e) {
        String id = txtCId.getText().trim();
        String name = txtCName.getText().trim();
        String meter = txtCMeter.getText().trim();
        String addr = txtCAddress.getText().trim();
        String phone = txtCPhone.getText().trim();
        String email = txtCEmail.getText().trim();
        String phase = (String) cmbCPhase.getSelectedItem();
        String type = (String) cmbCConnType.getSelectedItem();
        String pass = txtCPassword.getText().trim();

        if (id.isEmpty() || name.isEmpty() || meter.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "ID, Name, Meter No, and Password are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Consumer c = new Consumer(id, name, meter, addr, phone, email, phase, type);
        if (dbHelper.registerConsumer(c, pass)) {
            JOptionPane.showMessageDialog(this, "Consumer registered successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadConsumersTable();
            clearConsumerForm();
        } else {
            JOptionPane.showMessageDialog(this, "Consumer ID or Meter Number already exists.", "Registration Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdateConsumer(ActionEvent e) {
        String id = txtCId.getText().trim();
        String name = txtCName.getText().trim();
        String meter = txtCMeter.getText().trim();
        String addr = txtCAddress.getText().trim();
        String phone = txtCPhone.getText().trim();
        String email = txtCEmail.getText().trim();
        String phase = (String) cmbCPhase.getSelectedItem();
        String type = (String) cmbCConnType.getSelectedItem();

        if (id.isEmpty() || name.isEmpty() || meter.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a consumer to update and fill core details.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Consumer c = new Consumer(id, name, meter, addr, phone, email, phase, type);
        if (dbHelper.updateConsumer(c)) {
            JOptionPane.showMessageDialog(this, "Consumer updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadConsumersTable();
            clearConsumerForm();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to update consumer. Check meter uniqueness.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeleteConsumer(ActionEvent e) {
        String id = txtCId.getText().trim();
        if (id.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a consumer to delete.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete Consumer: " + id + "?\nAll associated bills will also be deleted.", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            if (dbHelper.deleteConsumer(id)) {
                JOptionPane.showMessageDialog(this, "Consumer deleted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadConsumersTable();
                clearConsumerForm();
            } else {
                JOptionPane.showMessageDialog(this, "Error deleting consumer.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ==========================================
    // 3. BILL GENERATION VIEW
    // ==========================================
    private JTextField txtGenCId, txtGenName, txtGenType, txtGenPrevReading, txtGenCurrReading;
    private JComboBox<String> cmbGenMonth;
    private JSpinner spinGenYear;

    private JPanel createBillGenPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        panel.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.gridx = 0;
        gbc.gridy = 0;

        JLabel lblTitle = new JLabel("Generate Electricity Bill");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        gbc.gridwidth = 3;
        panel.add(lblTitle, gbc);

        gbc.gridwidth = 1;
        gbc.gridy++;

        // Row 1: Consumer Lookup
        panel.add(new JLabel("Consumer ID:"), gbc);
        gbc.gridx = 1;
        txtGenCId = new JTextField();
        txtGenCId.putClientProperty("JTextField.placeholderText", "e.g., CON1001");
        panel.add(txtGenCId, gbc);

        gbc.gridx = 2;
        JButton btnSearch = new JButton("Search Consumer");
        btnSearch.setBackground(primaryColor);
        btnSearch.setForeground(Color.WHITE);
        btnSearch.addActionListener(this::handleSearchConsumerForBill);
        panel.add(btnSearch, gbc);

        // Row 2: Details Display
        gbc.gridx = 0;
        gbc.gridy++;
        panel.add(new JLabel("Consumer Name:"), gbc);
        gbc.gridx = 1;
        txtGenName = new JTextField();
        txtGenName.setEditable(false);
        panel.add(txtGenName, gbc);

        gbc.gridx = 2;
        txtGenType = new JTextField();
        txtGenType.setEditable(false);
        txtGenType.putClientProperty("JTextField.placeholderText", "Connection Type");
        panel.add(txtGenType, gbc);

        // Row 3: Month & Year
        gbc.gridx = 0;
        gbc.gridy++;
        panel.add(new JLabel("Billing Period:"), gbc);
        gbc.gridx = 1;
        cmbGenMonth = new JComboBox<>(new String[]{
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        });
        panel.add(cmbGenMonth, gbc);

        gbc.gridx = 2;
        spinGenYear = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2000, 2100, 1));
        JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinGenYear, "#");
        spinGenYear.setEditor(editor);
        panel.add(spinGenYear, gbc);

        // Row 4: Meter Readings
        gbc.gridx = 0;
        gbc.gridy++;
        panel.add(new JLabel("Prev Reading (kWh):"), gbc);
        gbc.gridx = 1;
        txtGenPrevReading = new JTextField();
        txtGenPrevReading.setEditable(false);
        panel.add(txtGenPrevReading, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        panel.add(new JLabel("Current Reading (kWh):"), gbc);
        gbc.gridx = 1;
        txtGenCurrReading = new JTextField();
        panel.add(txtGenCurrReading, gbc);

        // Action Row
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 3;
        gbc.insets = new Insets(20, 10, 10, 10);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        actions.setOpaque(false);

        JButton btnCalculate = new JButton("Calculate & Preview Bill");
        btnCalculate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCalculate.setBackground(new Color(155, 89, 182));
        btnCalculate.setForeground(Color.WHITE);
        btnCalculate.addActionListener(this::handlePreviewBill);

        JButton btnGenerate = new JButton("Generate & Save Bill");
        btnGenerate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnGenerate.setBackground(new Color(46, 204, 113));
        btnGenerate.setForeground(Color.WHITE);
        btnGenerate.addActionListener(this::handleGenerateBill);

        actions.add(btnCalculate);
        actions.add(btnGenerate);
        panel.add(actions, gbc);

        return panel;
    }

    private void handleSearchConsumerForBill(ActionEvent e) {
        String cid = txtGenCId.getText().trim();
        if (cid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a Consumer ID.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Consumer c = dbHelper.getConsumerById(cid);
        if (c != null) {
            txtGenName.setText(c.getName());
            txtGenType.setText(c.getConnectionType());
            double prevReading = dbHelper.getLatestReadingForConsumer(cid);
            txtGenPrevReading.setText(String.valueOf(prevReading));
            txtGenCurrReading.setText("");
        } else {
            JOptionPane.showMessageDialog(this, "Consumer not found.", "Error", JOptionPane.ERROR_MESSAGE);
            txtGenName.setText("");
            txtGenType.setText("");
            txtGenPrevReading.setText("");
            txtGenCurrReading.setText("");
        }
    }

    private Bill computePendingBill() {
        String cid = txtGenCId.getText().trim();
        String name = txtGenName.getText().trim();
        String type = txtGenType.getText().trim();
        String month = (String) cmbGenMonth.getSelectedItem();
        int year = (Integer) spinGenYear.getValue();

        if (cid.isEmpty() || name.isEmpty() || type.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fetch a consumer first.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        double prev, curr;
        try {
            prev = Double.parseDouble(txtGenPrevReading.getText().trim());
            curr = Double.parseDouble(txtGenCurrReading.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Current reading must be a valid number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        if (curr < prev) {
            JOptionPane.showMessageDialog(this, "Current reading cannot be less than previous reading.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        if (dbHelper.hasBillForPeriod(cid, month, year)) {
            JOptionPane.showMessageDialog(this, "A bill has already been generated for this consumer in " + month + " " + year + ".", "Duplicate Bill", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        Rates rates = dbHelper.getRates(type);
        if (rates == null) {
            JOptionPane.showMessageDialog(this, "Tariff rates for connection type '" + type + "' not found.", "Configuration Error", JOptionPane.ERROR_MESSAGE);
            return null;
        }

        return Bill.calculateBill(cid, month, year, prev, curr, rates);
    }

    private void handlePreviewBill(ActionEvent e) {
        Bill bill = computePendingBill();
        if (bill == null) return;

        Rates rates = dbHelper.getRates(txtGenType.getText().trim());
        showInvoicePreview(bill, dbHelper.getConsumerById(bill.getConsumerId()), rates);
    }

    private void handleGenerateBill(ActionEvent e) {
        Bill bill = computePendingBill();
        if (bill == null) return;

        if (dbHelper.addBill(bill)) {
            JOptionPane.showMessageDialog(this, "Electricity Bill generated and saved successfully!", "Bill Saved", JOptionPane.INFORMATION_MESSAGE);
            // Clear inputs
            txtGenCId.setText("");
            txtGenName.setText("");
            txtGenType.setText("");
            txtGenPrevReading.setText("");
            txtGenCurrReading.setText("");
            loadLedgerTable();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to save bill database logs.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==========================================
    // 4. BILLING LEDGER VIEW
    // ==========================================
    private DefaultTableModel ledgerModel;
    private JTable ledgerTable;
    private JComboBox<String> cmbLedgerStatus, cmbLedgerType;
    private JTextField txtLedgerSearch;

    private JPanel createLedgerPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setOpaque(false);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        filterPanel.setOpaque(false);

        filterPanel.add(new JLabel("Status:"));
        cmbLedgerStatus = new JComboBox<>(new String[]{"All", "Paid", "Unpaid"});
        cmbLedgerStatus.addActionListener(e -> filterLedger());
        filterPanel.add(cmbLedgerStatus);

        filterPanel.add(new JLabel("Connection Type:"));
        cmbLedgerType = new JComboBox<>(new String[]{"All", "Domestic", "Commercial"});
        cmbLedgerType.addActionListener(e -> filterLedger());
        filterPanel.add(cmbLedgerType);

        filterPanel.add(new JLabel("Search Consumer:"));
        txtLedgerSearch = new JTextField(15);
        txtLedgerSearch.addCaretListener(e -> filterLedger());
        filterPanel.add(txtLedgerSearch);

        panel.add(filterPanel, BorderLayout.NORTH);

        ledgerModel = new DefaultTableModel(new String[]{
                "Bill ID", "Consumer ID", "Period", "Units (kWh)", "Net Amt (₹)", "Tax (₹)", "Total (₹)", "Due Date", "Status"
        }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        ledgerTable = new JTable(ledgerModel);
        ledgerTable.setRowHeight(25);
        panel.add(new JScrollPane(ledgerTable), BorderLayout.CENTER);

        // Footer Actions
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        actions.setOpaque(false);

        JButton btnPayBill = new JButton("Mark as Paid");
        btnPayBill.setBackground(new Color(46, 204, 113));
        btnPayBill.setForeground(Color.WHITE);
        btnPayBill.addActionListener(this::handleMarkPaid);

        JButton btnPrintBill = new JButton("View & Print Invoice");
        btnPrintBill.setBackground(primaryColor);
        btnPrintBill.setForeground(Color.WHITE);
        btnPrintBill.addActionListener(this::handlePrintLedgerInvoice);

        JButton btnDelBill = new JButton("Delete Record");
        btnDelBill.setBackground(new Color(231, 76, 60));
        btnDelBill.setForeground(Color.WHITE);
        btnDelBill.addActionListener(this::handleDeleteBill);

        actions.add(btnPayBill);
        actions.add(btnPrintBill);
        actions.add(btnDelBill);
        panel.add(actions, BorderLayout.SOUTH);

        loadLedgerTable();
        return panel;
    }

    private void loadLedgerTable() {
        ledgerModel.setRowCount(0);
        List<Bill> list = dbHelper.getAllBills();
        for (Bill b : list) {
            ledgerModel.addRow(new Object[]{
                    b.getBillId(), b.getConsumerId(), b.getMonth() + " " + b.getYear(),
                    b.getUnitsConsumed(), String.format("%.2f", b.getNetAmount()),
                    String.format("%.2f", b.getTax()), String.format("%.2f", b.getTotalAmount()),
                    b.getDueDate(), b.getStatus()
            });
        }
    }

    private void filterLedger() {
        String status = (String) cmbLedgerStatus.getSelectedItem();
        String type = (String) cmbLedgerType.getSelectedItem();
        String search = txtLedgerSearch.getText().trim().toLowerCase();

        ledgerModel.setRowCount(0);
        List<Bill> list = dbHelper.getAllBills();
        for (Bill b : list) {
            // Apply Status Filter
            if (!"All".equalsIgnoreCase(status) && !b.getStatus().equalsIgnoreCase(status)) {
                continue;
            }

            // Apply Connection Type Filter
            Consumer c = dbHelper.getConsumerById(b.getConsumerId());
            if (c == null) continue;
            if (!"All".equalsIgnoreCase(type) && !c.getConnectionType().equalsIgnoreCase(type)) {
                continue;
            }

            // Apply Search Filter
            if (!search.isEmpty() && !b.getConsumerId().toLowerCase().contains(search) &&
                !c.getName().toLowerCase().contains(search)) {
                continue;
            }

            ledgerModel.addRow(new Object[]{
                    b.getBillId(), b.getConsumerId(), b.getMonth() + " " + b.getYear(),
                    b.getUnitsConsumed(), String.format("%.2f", b.getNetAmount()),
                    String.format("%.2f", b.getTax()), String.format("%.2f", b.getTotalAmount()),
                    b.getDueDate(), b.getStatus()
            });
        }
    }

    private void handleMarkPaid(ActionEvent e) {
        int row = ledgerTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a bill from the table.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int billId = (Integer) ledgerModel.getValueAt(row, 0);
        String status = (String) ledgerModel.getValueAt(row, 8);

        if ("Paid".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "This bill is already paid.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String txnId = "TXN" + (100000 + (int)(Math.random() * 900000));
        String payDate = LocalDate.now().toString();

        if (dbHelper.updateBillStatus(billId, "Paid", payDate, txnId)) {
            JOptionPane.showMessageDialog(this, "Bill marked as PAID!\nTransaction ID: " + txnId, "Payment Success", JOptionPane.INFORMATION_MESSAGE);
            loadLedgerTable();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to update payment status.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handlePrintLedgerInvoice(ActionEvent e) {
        int row = ledgerTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a bill from the table.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int billId = (Integer) ledgerModel.getValueAt(row, 0);
        List<Bill> list = dbHelper.getAllBills();
        Bill selected = null;
        for (Bill b : list) {
            if (b.getBillId() == billId) {
                selected = b;
                break;
            }
        }
        if (selected != null) {
            Consumer c = dbHelper.getConsumerById(selected.getConsumerId());
            Rates r = dbHelper.getRates(c.getConnectionType());
            showInvoicePreview(selected, c, r);
        }
    }

    private void handleDeleteBill(ActionEvent e) {
        int row = ledgerTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a bill from the table.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int billId = (Integer) ledgerModel.getValueAt(row, 0);
        int choice = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete bill record #" + billId + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            if (dbHelper.deleteBill(billId)) {
                JOptionPane.showMessageDialog(this, "Bill record deleted.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadLedgerTable();
            } else {
                JOptionPane.showMessageDialog(this, "Error deleting bill.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ==========================================
    // 5. TARIFF SETTINGS VIEW
    // ==========================================
    private JTextField txtD1, txtD2, txtD3, txtD4, txtDFixed, txtDTax;
    private JTextField txtC1, txtC2, txtC3, txtC4, txtCFixed, txtCTax;

    private JPanel createSettingsPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 20, 20));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setOpaque(false);

        // Domestic settings panel
        JPanel domPanel = new JPanel(new GridBagLayout());
        domPanel.setBorder(BorderFactory.createTitledBorder("Domestic Connection Rates"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.gridx = 0;
        gbc.gridy = 0;

        txtD1 = new JTextField(); addSettingsField(domPanel, gbc, "Slab 1 Rate (0-100 units) / kWh:", txtD1);
        txtD2 = new JTextField(); addSettingsField(domPanel, gbc, "Slab 2 Rate (101-200 units) / kWh:", txtD2);
        txtD3 = new JTextField(); addSettingsField(domPanel, gbc, "Slab 3 Rate (201-500 units) / kWh:", txtD3);
        txtD4 = new JTextField(); addSettingsField(domPanel, gbc, "Slab 4 Rate (Above 500 units) / kWh:", txtD4);
        txtDFixed = new JTextField(); addSettingsField(domPanel, gbc, "Fixed / Service Charge (₹):", txtDFixed);
        txtDTax = new JTextField(); addSettingsField(domPanel, gbc, "Tax Rate (%):", txtDTax);

        JButton btnSaveDom = new JButton("Save Domestic Tariff");
        btnSaveDom.setBackground(primaryColor);
        btnSaveDom.setForeground(Color.WHITE);
        btnSaveDom.addActionListener(e -> saveTariff("Domestic", txtD1, txtD2, txtD3, txtD4, txtDFixed, txtDTax));
        gbc.gridy++;
        gbc.insets = new Insets(15, 5, 5, 5);
        domPanel.add(btnSaveDom, gbc);

        // Commercial settings panel
        JPanel commPanel = new JPanel(new GridBagLayout());
        commPanel.setBorder(BorderFactory.createTitledBorder("Commercial Connection Rates"));
        GridBagConstraints gbcC = new GridBagConstraints();
        gbcC.fill = GridBagConstraints.HORIZONTAL;
        gbcC.insets = new Insets(5, 5, 5, 5);
        gbcC.gridx = 0;
        gbcC.gridy = 0;

        txtC1 = new JTextField(); addSettingsField(commPanel, gbcC, "Slab 1 Rate (0-100 units) / kWh:", txtC1);
        txtC2 = new JTextField(); addSettingsField(commPanel, gbcC, "Slab 2 Rate (101-200 units) / kWh:", txtC2);
        txtC3 = new JTextField(); addSettingsField(commPanel, gbcC, "Slab 3 Rate (201-500 units) / kWh:", txtC3);
        txtC4 = new JTextField(); addSettingsField(commPanel, gbcC, "Slab 4 Rate (Above 500 units) / kWh:", txtC4);
        txtCFixed = new JTextField(); addSettingsField(commPanel, gbcC, "Fixed / Service Charge (₹):", txtCFixed);
        txtCTax = new JTextField(); addSettingsField(commPanel, gbcC, "Tax Rate (%):", txtCTax);

        JButton btnSaveComm = new JButton("Save Commercial Tariff");
        btnSaveComm.setBackground(primaryColor);
        btnSaveComm.setForeground(Color.WHITE);
        btnSaveComm.addActionListener(e -> saveTariff("Commercial", txtC1, txtC2, txtC3, txtC4, txtCFixed, txtCTax));
        gbcC.gridy++;
        gbcC.insets = new Insets(15, 5, 5, 5);
        commPanel.add(btnSaveComm, gbcC);

        panel.add(domPanel);
        panel.add(commPanel);

        loadRatesInputs();
        return panel;
    }

    private void addSettingsField(JPanel p, GridBagConstraints gbc, String label, JTextField field) {
        gbc.gridy++;
        p.add(new JLabel(label), gbc);
        gbc.gridy++;
        p.add(field, gbc);
    }

    private void loadRatesInputs() {
        Rates dom = dbHelper.getRates("Domestic");
        if (dom != null) {
            txtD1.setText(String.valueOf(dom.getSlab1Rate()));
            txtD2.setText(String.valueOf(dom.getSlab2Rate()));
            txtD3.setText(String.valueOf(dom.getSlab3Rate()));
            txtD4.setText(String.valueOf(dom.getSlab4Rate()));
            txtDFixed.setText(String.valueOf(dom.getFixedCharge()));
            txtDTax.setText(String.valueOf(dom.getTaxPercent()));
        }

        Rates comm = dbHelper.getRates("Commercial");
        if (comm != null) {
            txtC1.setText(String.valueOf(comm.getSlab1Rate()));
            txtC2.setText(String.valueOf(comm.getSlab2Rate()));
            txtC3.setText(String.valueOf(comm.getSlab3Rate()));
            txtC4.setText(String.valueOf(comm.getSlab4Rate()));
            txtCFixed.setText(String.valueOf(comm.getFixedCharge()));
            txtCTax.setText(String.valueOf(comm.getTaxPercent()));
        }
    }

    private void saveTariff(String type, JTextField t1, JTextField t2, JTextField t3, JTextField t4, JTextField tf, JTextField tt) {
        try {
            double r1 = Double.parseDouble(t1.getText().trim());
            double r2 = Double.parseDouble(t2.getText().trim());
            double r3 = Double.parseDouble(t3.getText().trim());
            double r4 = Double.parseDouble(t4.getText().trim());
            double f = Double.parseDouble(tf.getText().trim());
            double t = Double.parseDouble(tt.getText().trim());

            Rates rates = new Rates(type, r1, r2, r3, r4, f, t);
            if (dbHelper.updateRates(rates)) {
                JOptionPane.showMessageDialog(this, type + " tariffs saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadRatesInputs();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update rates database logs.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Rates and charges must be valid numbers.", "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==========================================
    // GENERAL UTILITIES (INVOICE PREVIEW DIALOG)
    // ==========================================
    public static void showInvoicePreview(Bill bill, Consumer c, Rates rates) {
        JDialog dialog = new JDialog((Frame) null, "Invoice Preview - " + bill.getMonth() + " " + bill.getYear(), true);
        dialog.setSize(480, 600);
        dialog.setLocationRelativeTo(null);
        dialog.setLayout(new BorderLayout());

        JTextArea receiptText = new JTextArea();
        receiptText.setFont(new Font("Monospaced", Font.PLAIN, 12));
        receiptText.setEditable(false);
        receiptText.setMargin(new Insets(15, 15, 15, 15));

        // Format Slab Breakdown Text
        StringBuilder breakdown = new StringBuilder();
        double units = bill.getUnitsConsumed();
        double rem = units;

        if (rem > 100) {
            breakdown.append(String.format(" - Slab 1 (0-100 units):   100.0 @ ₹%.2f = ₹%.2f\n", rates.getSlab1Rate(), 100 * rates.getSlab1Rate()));
            rem -= 100;
        } else if (rem > 0) {
            breakdown.append(String.format(" - Slab 1 (0-100 units):   %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab1Rate(), rem * rates.getSlab1Rate()));
            rem = 0;
        }

        if (rem > 100) {
            breakdown.append(String.format(" - Slab 2 (101-200 units):  100.0 @ ₹%.2f = ₹%.2f\n", rates.getSlab2Rate(), 100 * rates.getSlab2Rate()));
            rem -= 100;
        } else if (rem > 0) {
            breakdown.append(String.format(" - Slab 2 (101-200 units):  %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab2Rate(), rem * rates.getSlab2Rate()));
            rem = 0;
        }

        if (rem > 300) {
            breakdown.append(String.format(" - Slab 3 (201-500 units):  300.0 @ ₹%.2f = ₹%.2f\n", rates.getSlab3Rate(), 300 * rates.getSlab3Rate()));
            rem -= 300;
        } else if (rem > 0) {
            breakdown.append(String.format(" - Slab 3 (201-500 units):  %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab3Rate(), rem * rates.getSlab3Rate()));
            rem = 0;
        }

        if (rem > 0) {
            breakdown.append(String.format(" - Slab 4 (Above 500 units): %.1f @ ₹%.2f = ₹%.2f\n", rem, rates.getSlab4Rate(), rem * rates.getSlab4Rate()));
        }

        String statusHeader = bill.getStatus().toUpperCase();
        if ("PAID".equalsIgnoreCase(statusHeader)) {
            statusHeader += " (Txn: " + bill.getTransactionId() + ")";
        }

        receiptText.setText(
                "================================================\n" +
                "               ELECTRABILL UTILITY              \n" +
                "================================================\n" +
                "Invoice ID:      #INV-" + (bill.getBillId() > 0 ? bill.getBillId() : "PENDING") + "\n" +
                "Consumer ID:     " + c.getConsumerId() + "\n" +
                "Name:            " + c.getName() + "\n" +
                "Meter Number:    " + c.getMeterNo() + "\n" +
                "Connection:      " + c.getConnectionType() + " (" + c.getPhase() + ")\n" +
                "------------------------------------------------\n" +
                "Billing Month:   " + bill.getMonth() + " " + bill.getYear() + "\n" +
                "Due Date:        " + bill.getDueDate() + "\n" +
                "------------------------------------------------\n" +
                "Previous Reading: " + bill.getPrevReading() + " kWh\n" +
                "Current Reading:  " + bill.getCurrReading() + " kWh\n" +
                "Units Consumed:   " + bill.getUnitsConsumed() + " kWh\n" +
                "------------------------------------------------\n" +
                "Slab Rate Breakdown:\n" + breakdown.toString() +
                "------------------------------------------------\n" +
                String.format("Energy Charge:   ₹%.2f\n", bill.getNetAmount()) +
                String.format("Tax (%s%%):       ₹%.2f\n", rates.getTaxPercent(), bill.getTax()) +
                String.format("Fixed Cost:      ₹%.2f\n", rates.getFixedCharge()) +
                "================================================\n" +
                String.format("TOTAL AMOUNT:    ₹%.2f\n", bill.getTotalAmount()) +
                "================================================\n" +
                "STATUS:          " + statusHeader + "\n" +
                ("PAID".equalsIgnoreCase(bill.getStatus()) ? "Payment Date:    " + bill.getPaymentDate() + "\n" : "") +
                "================================================\n" +
                "           Thank You for Saving Energy!         \n" +
                "================================================\n"
        );

        dialog.add(new JScrollPane(receiptText), BorderLayout.CENTER);

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnPrint = new JButton("🖨️ Export Invoice (Text)");
        btnPrint.addActionListener(ae -> {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Save Invoice File");
            fileChooser.setSelectedFile(new java.io.File("Invoice_" + c.getConsumerId() + "_" + bill.getMonth() + ".txt"));
            int userSelection = fileChooser.showSaveDialog(dialog);
            if (userSelection == JFileChooser.APPROVE_OPTION) {
                java.io.File fileToSave = fileChooser.getSelectedFile();
                try (java.io.FileWriter fw = new java.io.FileWriter(fileToSave)) {
                    fw.write(receiptText.getText());
                    JOptionPane.showMessageDialog(dialog, "Invoice saved successfully as text file.", "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Error exporting invoice: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        topBar.add(btnPrint);
        dialog.add(topBar, BorderLayout.NORTH);

        dialog.setVisible(true);
    }
}
