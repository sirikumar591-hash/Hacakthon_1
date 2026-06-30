package com.electricity.ui;

import com.electricity.database.DatabaseHelper;
import com.electricity.database.DatabaseHelper.UserSession;
import com.electricity.model.Consumer;
import com.electricity.model.Bill;
import com.electricity.model.Rates;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.util.List;

public class ConsumerDashboardFrame extends JFrame {
    private final DatabaseHelper dbHelper;
    private final UserSession session;
    private final Consumer consumer;

    // UI Panels
    private JPanel sidebarPanel;
    private JPanel mainContentPanel;
    private CardLayout cardLayout;

    // Design Colors
    private final Color primaryColor = new Color(39, 174, 96); // Greenish theme for consumer
    private final Color secondaryColor = new Color(44, 62, 80);
    private final Color bgColor = new Color(245, 247, 250);

    // Sidebar navigation buttons
    private JButton btnProfile, btnBills, btnComplaints, btnLogout;
    private JButton activeBtn;

    public ConsumerDashboardFrame(DatabaseHelper dbHelper, UserSession session) {
        this.dbHelper = dbHelper;
        this.session = session;
        this.consumer = dbHelper.getConsumerById(session.getConsumerId());

        setTitle("ElectraBill - Consumer Portal (ID: " + session.getConsumerId() + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(950, 600));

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
        mainContentPanel.add(createProfilePanel(), "PROFILE");
        mainContentPanel.add(createBillsPanel(), "BILLS");
        mainContentPanel.add(createComplaintsPanel(), "COMPLAINTS");

        layoutPanel.add(mainContentPanel, BorderLayout.CENTER);

        // Show Profile first
        switchView("PROFILE", btnProfile);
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
        JLabel lblUser = new JLabel("Hello, " + (consumer != null ? consumer.getName() : session.getUsername()));
        lblUser.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblUser.setForeground(new Color(189, 195, 199));
        lblUser.setHorizontalAlignment(SwingConstants.CENTER);
        sidebarPanel.add(lblUser, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(30, 0, 5, 0);

        // Navigation Buttons
        btnProfile = createSidebarBtn("Connection Profile", "PROFILE");
        sidebarPanel.add(btnProfile, gbc);

        gbc.gridy++;
        btnBills = createSidebarBtn("My Billing Logs", "BILLS");
        sidebarPanel.add(btnBills, gbc);

        gbc.gridy++;
        btnComplaints = createSidebarBtn("Help & Complaints", "COMPLAINTS");
        sidebarPanel.add(btnComplaints, gbc);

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

        // Refresh bills if needed
        if ("BILLS".equals(cardName)) {
            loadConsumerBills();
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
    // 1. PROFILE VIEW
    // ==========================================
    private JPanel createProfilePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        panel.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 15, 8, 15);
        gbc.gridx = 0;
        gbc.gridy = 0;

        JLabel lblTitle = new JLabel("Electrical Connection Details");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        gbc.gridwidth = 2;
        panel.add(lblTitle, gbc);

        gbc.gridwidth = 1;
        gbc.gridy++;
        panel.add(new JSeparator(), gbc);

        if (consumer == null) {
            gbc.gridy++;
            panel.add(new JLabel("Profile not loaded. Error reading connection details."), gbc);
            return panel;
        }

        // Details Grid
        addProfileRow(panel, gbc, "Consumer Account ID:", consumer.getConsumerId());
        addProfileRow(panel, gbc, "Full Customer Name:", consumer.getName());
        addProfileRow(panel, gbc, "Registered Meter ID:", consumer.getMeterNo());
        addProfileRow(panel, gbc, "Installed Phase Code:", consumer.getPhase());
        addProfileRow(panel, gbc, "Connection Tariff Category:", consumer.getConnectionType());
        addProfileRow(panel, gbc, "Physical Billing Address:", consumer.getAddress());
        addProfileRow(panel, gbc, "Registered Phone:", consumer.getPhone());
        addProfileRow(panel, gbc, "Registered Email:", consumer.getEmail());

        // Quick Stats Panel
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 15, 5, 15);
        JPanel statsPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        statsPanel.setOpaque(false);

        List<Bill> list = dbHelper.getBillsForConsumer(consumer.getConsumerId());
        int totalBills = list.size();
        double latestReading = dbHelper.getLatestReadingForConsumer(consumer.getConsumerId());

        statsPanel.add(new StatWidget("Bills Recorded", String.valueOf(totalBills), new Color(52, 73, 94)));
        statsPanel.add(new StatWidget("Latest Meter Reading", latestReading + " kWh", new Color(41, 128, 185)));

        panel.add(statsPanel, gbc);

        return panel;
    }

    private void addProfileRow(JPanel p, GridBagConstraints gbc, String label, String value) {
        gbc.gridy++;
        gbc.gridx = 0;
        JLabel lblL = new JLabel(label);
        lblL.setFont(new Font("Segoe UI", Font.BOLD, 13));
        p.add(lblL, gbc);

        gbc.gridx = 1;
        JLabel lblV = new JLabel(value == null || value.isEmpty() ? "Not Provided" : value);
        lblV.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        p.add(lblV, gbc);
    }

    private static class StatWidget extends JPanel {
        public StatWidget(String title, String val, Color color) {
            setLayout(new GridLayout(2, 1, 5, 5));
            setBackground(color);
            setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));
            setPreferredSize(new Dimension(180, 80));

            JLabel lblT = new JLabel(title);
            lblT.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblT.setForeground(new Color(236, 240, 241));
            add(lblT);

            JLabel lblV = new JLabel(val);
            lblV.setFont(new Font("Segoe UI", Font.BOLD, 20));
            lblV.setForeground(Color.WHITE);
            add(lblV);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();
        }
    }

    // ==========================================
    // 2. MY BILLS HISTORY VIEW
    // ==========================================
    private DefaultTableModel billsModel;
    private JTable billsTable;

    private JPanel createBillsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setOpaque(false);

        JLabel lblTitle = new JLabel("Your Generated Bills");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        panel.add(lblTitle, BorderLayout.NORTH);

        billsModel = new DefaultTableModel(new String[]{
                "Bill ID", "Period", "Units (kWh)", "Energy Net (₹)", "Govt Duty (₹)", "Total (₹)", "Due Date", "Status"
        }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        billsTable = new JTable(billsModel);
        billsTable.setRowHeight(25);
        panel.add(new JScrollPane(billsTable), BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        actionPanel.setOpaque(false);

        JButton btnPay = new JButton("💳 Pay Outstanding Bill");
        btnPay.setBackground(primaryColor);
        btnPay.setForeground(Color.WHITE);
        btnPay.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnPay.addActionListener(this::handlePayBill);

        JButton btnView = new JButton("📄 View & Download Invoice");
        btnView.setBackground(secondaryColor);
        btnView.setForeground(Color.WHITE);
        btnView.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnView.addActionListener(this::handleViewInvoice);

        actionPanel.add(btnPay);
        actionPanel.add(btnView);
        panel.add(actionPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void loadConsumerBills() {
        billsModel.setRowCount(0);
        if (consumer == null) return;
        List<Bill> list = dbHelper.getBillsForConsumer(consumer.getConsumerId());
        for (Bill b : list) {
            billsModel.addRow(new Object[]{
                    b.getBillId(), b.getMonth() + " " + b.getYear(),
                    b.getUnitsConsumed(), String.format("%.2f", b.getNetAmount()),
                    String.format("%.2f", b.getTax()), String.format("%.2f", b.getTotalAmount()),
                    b.getDueDate(), b.getStatus()
            });
        }
    }

    private void handleViewInvoice(ActionEvent e) {
        int row = billsTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a bill from the history table.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int billId = (Integer) billsModel.getValueAt(row, 0);
        List<Bill> list = dbHelper.getBillsForConsumer(consumer.getConsumerId());
        Bill selected = null;
        for (Bill b : list) {
            if (b.getBillId() == billId) {
                selected = b;
                break;
            }
        }
        if (selected != null) {
            Rates rates = dbHelper.getRates(consumer.getConnectionType());
            AdminDashboardFrame.showInvoicePreview(selected, consumer, rates);
        }
    }

    private void handlePayBill(ActionEvent e) {
        int row = billsTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an unpaid bill to complete payment.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int billId = (Integer) billsModel.getValueAt(row, 0);
        String status = (String) billsModel.getValueAt(row, 7);
        double totalAmt = Double.parseDouble(((String) billsModel.getValueAt(row, 5)));

        if ("Paid".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "This bill has already been settled.", "Settled Bill", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Launch payment dialog
        showPaymentGatewayDialog(billId, totalAmt);
    }

    private void showPaymentGatewayDialog(int billId, double amount) {
        JDialog payDialog = new JDialog(this, "ElectraBill Pay - Secure Checkout", true);
        payDialog.setSize(400, 450);
        payDialog.setLocationRelativeTo(this);
        payDialog.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 20, 8, 20);
        gbc.gridx = 0;
        gbc.gridy = 0;

        JLabel lblTitle = new JLabel("Checkout Payment");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        payDialog.add(lblTitle, gbc);

        gbc.gridy++;
        JLabel lblBill = new JLabel(String.format("Payment for Bill Record #%d", billId));
        lblBill.setForeground(Color.GRAY);
        payDialog.add(lblBill, gbc);

        gbc.gridy++;
        JLabel lblAmt = new JLabel(String.format("Payable Amount: ₹%.2f", amount));
        lblAmt.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblAmt.setForeground(primaryColor);
        payDialog.add(lblAmt, gbc);

        gbc.gridy++;
        payDialog.add(new JSeparator(), gbc);

        // Dummy Details
        gbc.gridy++;
        payDialog.add(new JLabel("Enter Card Number:"), gbc);
        gbc.gridy++;
        JTextField txtCard = new JTextField();
        txtCard.putClientProperty("JTextField.placeholderText", "4111 2222 3333 4444");
        payDialog.add(txtCard, gbc);

        gbc.gridy++;
        JPanel cardGrid = new JPanel(new GridLayout(1, 2, 10, 0));
        cardGrid.setOpaque(false);
        JPanel p1 = new JPanel(new BorderLayout()); p1.setOpaque(false);
        p1.add(new JLabel("Expiry Date:"), BorderLayout.NORTH);
        JTextField txtExpiry = new JTextField(); txtExpiry.putClientProperty("JTextField.placeholderText", "MM/YY");
        p1.add(txtExpiry, BorderLayout.CENTER);
        cardGrid.add(p1);

        JPanel p2 = new JPanel(new BorderLayout()); p2.setOpaque(false);
        p2.add(new JLabel("CVV/CVN Code:"), BorderLayout.NORTH);
        JPasswordField txtCvv = new JPasswordField(); txtCvv.putClientProperty("JTextField.placeholderText", "•••");
        p2.add(txtCvv, BorderLayout.CENTER);
        cardGrid.add(p2);

        payDialog.add(cardGrid, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(20, 20, 8, 20);
        JButton btnPaySecure = new JButton("Confirm Payment");
        btnPaySecure.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnPaySecure.setBackground(primaryColor);
        btnPaySecure.setForeground(Color.WHITE);
        payDialog.add(btnPaySecure, gbc);

        btnPaySecure.addActionListener(ae -> {
            String cNo = txtCard.getText().trim();
            if (cNo.isEmpty() || txtExpiry.getText().trim().isEmpty() || new String(txtCvv.getPassword()).isEmpty()) {
                JOptionPane.showMessageDialog(payDialog, "Please enter complete card details.", "Checkout Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String txnId = "TXN" + (100000 + (int)(Math.random() * 900000));
            String date = LocalDate.now().toString();

            if (dbHelper.updateBillStatus(billId, "Paid", date, txnId)) {
                JOptionPane.showMessageDialog(payDialog, "Payment settled successfully!\nTransaction Ref ID: " + txnId, "Success", JOptionPane.INFORMATION_MESSAGE);
                payDialog.dispose();
                loadConsumerBills();
            } else {
                JOptionPane.showMessageDialog(payDialog, "Database transaction failed. Try again.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        payDialog.setVisible(true);
    }

    // ==========================================
    // 3. COMPLAINTS VIEW
    // ==========================================
    private JPanel createComplaintsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        panel.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.weightx = 1.0;
        gbc.gridx = 0;
        gbc.gridy = 0;

        JLabel lblTitle = new JLabel("Raise Support Ticket / Complaint");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        panel.add(lblTitle, gbc);

        gbc.gridy++;
        panel.add(new JSeparator(), gbc);

        gbc.gridy++;
        panel.add(new JLabel("Complaint Category:"), gbc);
        gbc.gridy++;
        JComboBox<String> cmbCat = new JComboBox<>(new String[]{
                "Billing Discrepancy", "Incorrect Meter Reading", "Defective Meter/Hardware", "Power Fluctuations / Outages", "Other Issues"
        });
        panel.add(cmbCat, gbc);

        gbc.gridy++;
        panel.add(new JLabel("Brief Description / Explanation:"), gbc);
        gbc.gridy++;
        JTextArea txtDesc = new JTextArea(8, 30);
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        panel.add(new JScrollPane(txtDesc), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(15, 0, 5, 0);
        JButton btnSubmit = new JButton("Submit Complaint Ticket");
        btnSubmit.setBackground(new Color(192, 57, 43));
        btnSubmit.setForeground(Color.WHITE);
        btnSubmit.setFont(new Font("Segoe UI", Font.BOLD, 13));
        panel.add(btnSubmit, gbc);

        btnSubmit.addActionListener(e -> {
            String desc = txtDesc.getText().trim();
            if (desc.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please write a description before submitting.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String ticketId = "CMP" + (1000 + (int)(Math.random() * 9000));
            JOptionPane.showMessageDialog(this,
                    "Support ticket logged successfully!\n" +
                    "Ticket ID: #" + ticketId + "\n" +
                    "Our maintenance team will inspect your issue.",
                    "Ticket Registered", JOptionPane.INFORMATION_MESSAGE);
            txtDesc.setText("");
        });

        return panel;
    }
}
