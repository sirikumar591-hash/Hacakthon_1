package com.electricity.ui;

import com.electricity.database.DatabaseHelper;
import com.electricity.database.DatabaseHelper.UserSession;
import com.electricity.model.Consumer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class LoginFrame extends JFrame {
    private final DatabaseHelper dbHelper;

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JButton btnLogin;
    private JButton btnRegisterRedirect;

    public LoginFrame(DatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
        setTitle("Electricity Bill Generator - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(850, 500);
        setLocationRelativeTo(null);
        setResizable(false);

        // Main container split into Left (branding) and Right (login form)
        JPanel mainPanel = new JPanel(new GridLayout(1, 2));
        add(mainPanel);

        // Left Branding Panel
        JPanel leftPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(41, 128, 185), getWidth(), getHeight(), new Color(44, 62, 80));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        leftPanel.setLayout(new GridBagLayout());
        GridBagConstraints gbcLeft = new GridBagConstraints();
        gbcLeft.gridx = 0;
        gbcLeft.gridy = 0;
        gbcLeft.insets = new Insets(10, 20, 10, 20);
        gbcLeft.anchor = GridBagConstraints.CENTER;

        JLabel lblTitle = new JLabel("⚡ ElectraBill");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 36));
        lblTitle.setForeground(Color.WHITE);
        leftPanel.add(lblTitle, gbcLeft);

        gbcLeft.gridy++;
        JLabel lblSubtitle = new JLabel("Next-Gen Billing & Management System");
        lblSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        lblSubtitle.setForeground(new Color(236, 240, 241));
        leftPanel.add(lblSubtitle, gbcLeft);

        gbcLeft.gridy++;
        JLabel lblFeatures = new JLabel("<html><center>• Instant Slab Billing<br>• Custom Analytics & Trends<br>• Consumer Self-Service Portal<br>• Complete JDBC Database Logs</center></html>");
        lblFeatures.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblFeatures.setForeground(new Color(189, 195, 199));
        leftPanel.add(lblFeatures, gbcLeft);

        mainPanel.add(leftPanel);

        // Right Form Panel
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.gridx = 0;
        gbc.gridy = 0;

        JLabel lblHeader = new JLabel("Welcome Back");
        lblHeader.setFont(new Font("Segoe UI", Font.BOLD, 26));
        rightPanel.add(lblHeader, gbc);

        gbc.gridy++;
        JLabel lblSubHeader = new JLabel("Sign in to access your dashboard");
        lblSubHeader.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSubHeader.setForeground(Color.GRAY);
        rightPanel.add(lblSubHeader, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(20, 0, 5, 0);
        JLabel lblUser = new JLabel("Username / Consumer ID");
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 12));
        rightPanel.add(lblUser, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 10, 0);
        txtUsername = new JTextField();
        txtUsername.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtUsername.putClientProperty("JTextField.placeholderText", "Enter admin or consumer ID");
        rightPanel.add(txtUsername, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(5, 0, 5, 0);
        JLabel lblPass = new JLabel("Password");
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        rightPanel.add(lblPass, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 20, 0);
        txtPassword = new JPasswordField();
        txtPassword.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtPassword.putClientProperty("JTextField.placeholderText", "Enter your password");
        rightPanel.add(txtPassword, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(10, 0, 10, 0);
        btnLogin = new JButton("Login");
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnLogin.setBackground(new Color(41, 128, 185));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.addActionListener(this::handleLogin);
        rightPanel.add(btnLogin, gbc);

        // Separator
        gbc.gridy++;
        gbc.insets = new Insets(15, 0, 5, 0);
        JSeparator sep = new JSeparator(JSeparator.HORIZONTAL);
        rightPanel.add(sep, gbc);

        // Self-Registration Redirect
        gbc.gridy++;
        gbc.insets = new Insets(5, 0, 5, 0);
        btnRegisterRedirect = new JButton("Register New Connection");
        btnRegisterRedirect.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRegisterRedirect.putClientProperty("JButton.buttonType", "link");
        btnRegisterRedirect.addActionListener(e -> showRegisterDialog());
        rightPanel.add(btnRegisterRedirect, gbc);

        mainPanel.add(rightPanel);
        getRootPane().setDefaultButton(btnLogin);
    }

    private void handleLogin(ActionEvent e) {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both username and password.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        UserSession session = dbHelper.authenticate(username, password);
        if (session != null) {
            this.dispose();
            if ("ADMIN".equalsIgnoreCase(session.getRole())) {
                SwingUtilities.invokeLater(() -> {
                    AdminDashboardFrame adminFrame = new AdminDashboardFrame(dbHelper, session);
                    adminFrame.setVisible(true);
                });
            } else {
                SwingUtilities.invokeLater(() -> {
                    ConsumerDashboardFrame consumerFrame = new ConsumerDashboardFrame(dbHelper, session);
                    consumerFrame.setVisible(true);
                });
            }
        } else {
            JOptionPane.showMessageDialog(this, "Invalid credentials. Please try again.", "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showRegisterDialog() {
        JDialog registerDialog = new JDialog(this, "Consumer Self-Registration", true);
        registerDialog.setSize(500, 600);
        registerDialog.setLocationRelativeTo(this);
        registerDialog.setLayout(new BorderLayout());

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.weightx = 1.0;
        gbc.gridx = 0;
        gbc.gridy = 0;

        JLabel lblTitle = new JLabel("New Consumer Sign Up");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        formPanel.add(lblTitle, gbc);

        gbc.gridy++;
        formPanel.add(new JSeparator(), gbc);

        // Fields
        JTextField txtId = new JTextField();
        txtId.putClientProperty("JTextField.placeholderText", "e.g., CON" + (1000 + (int)(Math.random() * 9000)));
        addField(formPanel, gbc, "Consumer ID (Username):", txtId);

        JTextField txtName = new JTextField();
        addField(formPanel, gbc, "Full Name:", txtName);

        JTextField txtMeter = new JTextField();
        txtMeter.setText("MET" + (100000 + (int)(Math.random() * 900000)));
        addField(formPanel, gbc, "Meter Number:", txtMeter);

        JTextField txtAddress = new JTextField();
        addField(formPanel, gbc, "Billing Address:", txtAddress);

        JTextField txtPhone = new JTextField();
        addField(formPanel, gbc, "Phone Number:", txtPhone);

        JTextField txtEmail = new JTextField();
        addField(formPanel, gbc, "Email Address:", txtEmail);

        JComboBox<String> cmbPhase = new JComboBox<>(new String[]{"Single Phase", "Three Phase"});
        addField(formPanel, gbc, "Phase Type:", cmbPhase);

        JComboBox<String> cmbConnType = new JComboBox<>(new String[]{"Domestic", "Commercial"});
        addField(formPanel, gbc, "Connection Type:", cmbConnType);

        JPasswordField txtPass = new JPasswordField();
        addField(formPanel, gbc, "Account Password:", txtPass);

        // Buttons
        gbc.gridy++;
        gbc.insets = new Insets(20, 0, 5, 0);
        JButton btnRegister = new JButton("Register & Create Account");
        btnRegister.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnRegister.setBackground(new Color(46, 204, 113));
        btnRegister.setForeground(Color.WHITE);
        formPanel.add(btnRegister, gbc);

        btnRegister.addActionListener(ae -> {
            String id = txtId.getText().trim();
            String name = txtName.getText().trim();
            String meter = txtMeter.getText().trim();
            String addr = txtAddress.getText().trim();
            String phone = txtPhone.getText().trim();
            String email = txtEmail.getText().trim();
            String phase = (String) cmbPhase.getSelectedItem();
            String type = (String) cmbConnType.getSelectedItem();
            String pass = new String(txtPass.getPassword()).trim();

            if (id.isEmpty() || name.isEmpty() || meter.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(registerDialog, "ID, Name, Meter, and Password are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Consumer consumer = new Consumer(id, name, meter, addr, phone, email, phase, type);
            if (dbHelper.registerConsumer(consumer, pass)) {
                JOptionPane.showMessageDialog(registerDialog, "Registration successful!\nYou can now log in using Consumer ID: " + id, "Success", JOptionPane.INFORMATION_MESSAGE);
                registerDialog.dispose();
                txtUsername.setText(id);
                txtPassword.setText("");
            } else {
                JOptionPane.showMessageDialog(registerDialog, "Consumer ID or Meter Number already exists.", "Registration Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        registerDialog.add(new JScrollPane(formPanel), BorderLayout.CENTER);
        registerDialog.setVisible(true);
    }

    private void addField(JPanel panel, GridBagConstraints gbc, String label, JComponent field) {
        gbc.gridy++;
        panel.add(new JLabel(label), gbc);
        gbc.gridy++;
        panel.add(field, gbc);
    }
}
