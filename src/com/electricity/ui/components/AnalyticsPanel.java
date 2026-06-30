package com.electricity.ui.components;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.Map;
import java.util.LinkedHashMap;

public class AnalyticsPanel extends JPanel {
    private double totalRevenue = 0;
    private double totalPending = 0;
    private int totalConsumers = 0;
    private double totalUnits = 0;

    private Map<String, Double> monthlyConsumption = new LinkedHashMap<>();

    public AnalyticsPanel() {
        setLayout(new BorderLayout(15, 15));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        setOpaque(false);
    }

    public void setData(double totalRevenue, double totalPending, int totalConsumers, double totalUnits, Map<String, Double> monthlyConsumption) {
        this.totalRevenue = totalRevenue;
        this.totalPending = totalPending;
        this.totalConsumers = totalConsumers;
        this.totalUnits = totalUnits;
        this.monthlyConsumption = monthlyConsumption;

        removeAll();

        // Top Cards Panel (Stats)
        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        cardsPanel.setOpaque(false);
        cardsPanel.add(new StatCard("Total Consumers", String.valueOf(totalConsumers), new Color(41, 128, 185), new Color(52, 152, 219)));
        cardsPanel.add(new StatCard("Energy Generated (kWh)", String.format("%.1f", totalUnits), new Color(39, 174, 96), new Color(46, 204, 113)));
        cardsPanel.add(new StatCard("Revenue Collected", String.format("₹%.2f", totalRevenue), new Color(142, 68, 173), new Color(155, 89, 182)));
        cardsPanel.add(new StatCard("Outstanding Bills", String.format("₹%.2f", totalPending), new Color(192, 57, 43), new Color(231, 76, 60)));

        add(cardsPanel, BorderLayout.NORTH);

        // Charts Panel (Split left and right)
        JPanel chartsContainer = new JPanel(new GridLayout(1, 2, 20, 0));
        chartsContainer.setOpaque(false);

        chartsContainer.add(new BarChartPanel("Monthly Consumption (kWh)", monthlyConsumption));
        chartsContainer.add(new PieChartPanel("Revenue vs Outstanding", totalRevenue, totalPending));

        add(chartsContainer, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    // Custom Stat Card
    private static class StatCard extends JPanel {
        private final String title;
        private final String value;
        private final Color startColor;
        private final Color endColor;

        public StatCard(String title, String value, Color startColor, Color endColor) {
            this.title = title;
            this.value = value;
            this.startColor = startColor;
            this.endColor = endColor;
            setPreferredSize(new Dimension(200, 110));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Draw rounded gradient background
            GradientPaint gp = new GradientPaint(0, 0, startColor, getWidth(), getHeight(), endColor);
            g2.setPaint(gp);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));

            // Text
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
            g2.drawString(title, 15, 30);

            g2.setFont(new Font("Segoe UI", Font.BOLD, 24));
            g2.drawString(value, 15, 70);

            g2.dispose();
        }
    }

    // Custom Bar Chart Panel
    private static class BarChartPanel extends JPanel {
        private final String title;
        private final Map<String, Double> data;

        public BarChartPanel(String title, Map<String, Double> data) {
            this.title = title;
            this.data = data;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Background Card
            g2.setColor(getBackground().brighter());
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 16, 16));
            g2.setColor(new Color(255, 255, 255, 20));
            g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 16, 16));

            // Title
            g2.setColor(getForeground());
            g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
            g2.drawString(title, 20, 30);

            if (data == null || data.isEmpty()) {
                g2.setFont(new Font("Segoe UI", Font.ITALIC, 14));
                g2.drawString("No consumption data available yet.", w / 2 - 100, h / 2);
                g2.dispose();
                return;
            }

            // Find Max Value
            double max = 0;
            for (double val : data.values()) {
                if (val > max) max = val;
            }
            if (max == 0) max = 1;

            int leftPadding = 50;
            int rightPadding = 20;
            int topPadding = 60;
            int bottomPadding = 40;

            int chartWidth = w - leftPadding - rightPadding;
            int chartHeight = h - topPadding - bottomPadding;

            // Draw Y-axis gridlines
            g2.setColor(new Color(255, 255, 255, 30));
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            for (int i = 0; i <= 4; i++) {
                int y = topPadding + chartHeight - (i * chartHeight / 4);
                g2.drawLine(leftPadding, y, w - rightPadding, y);
                g2.setColor(getForeground());
                g2.drawString(String.format("%.0f", i * max / 4), 10, y + 4);
                g2.setColor(new Color(255, 255, 255, 30));
            }

            // Draw Bars
            int numBars = data.size();
            int barWidth = Math.min(45, (chartWidth / numBars) - 15);
            int gap = (chartWidth - (barWidth * numBars)) / (numBars + 1);

            int x = leftPadding + gap;
            int i = 0;
            for (Map.Entry<String, Double> entry : data.entrySet()) {
                double val = entry.getValue();
                int barHeight = (int) ((val / max) * chartHeight);
                int y = topPadding + chartHeight - barHeight;

                // Gradient for Bar
                GradientPaint gp = new GradientPaint(x, y, new Color(52, 152, 219), x + barWidth, y + barHeight, new Color(41, 128, 185));
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Double(x, y, barWidth, barHeight, 8, 8));

                // Draw value on top of bar
                g2.setColor(getForeground());
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g2.drawString(String.format("%.0f", val), x + (barWidth / 2) - 10, y - 5);

                // Label below bar
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                g2.drawString(entry.getKey(), x + (barWidth / 2) - 15, topPadding + chartHeight + 18);

                x += barWidth + gap;
                i++;
            }

            g2.dispose();
        }
    }

    // Custom Pie Chart Panel
    private static class PieChartPanel extends JPanel {
        private final String title;
        private final double val1; // Paid
        private final double val2; // Pending

        public PieChartPanel(String title, double val1, double val2) {
            this.title = title;
            this.val1 = val1;
            this.val2 = val2;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Background Card
            g2.setColor(getBackground().brighter());
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 16, 16));
            g2.setColor(new Color(255, 255, 255, 20));
            g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 16, 16));

            // Title
            g2.setColor(getForeground());
            g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
            g2.drawString(title, 20, 30);

            double total = val1 + val2;
            if (total == 0) {
                g2.setFont(new Font("Segoe UI", Font.ITALIC, 14));
                g2.drawString("No financial data available.", w / 2 - 80, h / 2);
                g2.dispose();
                return;
            }

            double paidAngle = (val1 / total) * 360.0;
            double pendingAngle = (val2 / total) * 360.0;

            int size = Math.min(w, h) - 100;
            int cx = 30 + (w - size) / 3;
            int cy = (h - size) / 2 + 10;

            // Draw Paid Slice (Greenish)
            g2.setColor(new Color(46, 204, 113));
            g2.fill(new Arc2D.Double(cx, cy, size, size, 90, paidAngle, Arc2D.PIE));

            // Draw Pending Slice (Reddish)
            g2.setColor(new Color(231, 76, 60));
            g2.fill(new Arc2D.Double(cx, cy, size, size, 90 + paidAngle, pendingAngle, Arc2D.PIE));

            // Inner circle for donut chart appearance
            int innerSize = size / 2;
            int icx = cx + (size - innerSize) / 2;
            int icy = cy + (size - innerSize) / 2;
            g2.setColor(getBackground().brighter());
            g2.fill(new Ellipse2D.Double(icx, icy, innerSize, innerSize));

            // Draw Legends
            int lx = cx + size + 35;
            int ly = cy + (size / 2) - 20;

            g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            // Paid Legend
            g2.setColor(new Color(46, 204, 113));
            g2.fillRect(lx, ly, 15, 15);
            g2.setColor(getForeground());
            g2.drawString(String.format("Paid: %.1f%%", (val1 / total) * 100), lx + 25, ly + 12);

            // Pending Legend
            g2.setColor(new Color(231, 76, 60));
            g2.fillRect(lx, ly + 25, 15, 15);
            g2.setColor(getForeground());
            g2.drawString(String.format("Pending: %.1f%%", (val2 / total) * 100), lx + 25, ly + 37);

            g2.dispose();
        }
    }
}
