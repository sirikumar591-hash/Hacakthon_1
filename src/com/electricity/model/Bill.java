package com.electricity.model;

public class Bill {
    private int billId;
    private String consumerId;
    private String month;
    private int year;
    private double prevReading;
    private double currReading;
    private double unitsConsumed;
    private double netAmount;
    private double tax;
    private double totalAmount;
    private String dueDate;
    private String status; // "Paid" or "Unpaid"
    private String paymentDate;
    private String transactionId;

    public Bill() {}

    public Bill(int billId, String consumerId, String month, int year, double prevReading, double currReading,
                double unitsConsumed, double netAmount, double tax, double totalAmount, String dueDate,
                String status, String paymentDate, String transactionId) {
        this.billId = billId;
        this.consumerId = consumerId;
        this.month = month;
        this.year = year;
        this.prevReading = prevReading;
        this.currReading = currReading;
        this.unitsConsumed = unitsConsumed;
        this.netAmount = netAmount;
        this.tax = tax;
        this.totalAmount = totalAmount;
        this.dueDate = dueDate;
        this.status = status;
        this.paymentDate = paymentDate;
        this.transactionId = transactionId;
    }

    public static Bill calculateBill(String consumerId, String month, int year, double prevReading, double currReading, Rates rates) {
        double units = currReading - prevReading;
        if (units < 0) units = 0;

        double netAmount = 0;
        double remaining = units;

        // Slab 1: 0 - 100 units
        if (remaining > 100) {
            netAmount += 100 * rates.getSlab1Rate();
            remaining -= 100;
        } else {
            netAmount += remaining * rates.getSlab1Rate();
            remaining = 0;
        }

        // Slab 2: 101 - 200 units (next 100 units)
        if (remaining > 100) {
            netAmount += 100 * rates.getSlab2Rate();
            remaining -= 100;
        } else {
            netAmount += remaining * rates.getSlab2Rate();
            remaining = 0;
        }

        // Slab 3: 201 - 500 units (next 300 units)
        if (remaining > 300) {
            netAmount += 300 * rates.getSlab3Rate();
            remaining -= 300;
        } else {
            netAmount += remaining * rates.getSlab3Rate();
            remaining = 0;
        }

        // Slab 4: > 500 units
        if (remaining > 0) {
            netAmount += remaining * rates.getSlab4Rate();
        }

        double tax = netAmount * (rates.getTaxPercent() / 100.0);
        double totalAmount = netAmount + tax + rates.getFixedCharge();

        Bill bill = new Bill();
        bill.setConsumerId(consumerId);
        bill.setMonth(month);
        bill.setYear(year);
        bill.setPrevReading(prevReading);
        bill.setCurrReading(currReading);
        bill.setUnitsConsumed(units);
        bill.setNetAmount(netAmount);
        bill.setTax(tax);
        bill.setTotalAmount(totalAmount);
        bill.setStatus("Unpaid");
        
        // Due Date calculation (simulated or set to 15 days later elsewhere)
        java.time.LocalDate localDueDate = java.time.LocalDate.now().plusDays(15);
        bill.setDueDate(localDueDate.toString());

        return bill;
    }

    // Getters and Setters
    public int getBillId() { return billId; }
    public void setBillId(int billId) { this.billId = billId; }

    public String getConsumerId() { return consumerId; }
    public void setConsumerId(String consumerId) { this.consumerId = consumerId; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public double getPrevReading() { return prevReading; }
    public void setPrevReading(double prevReading) { this.prevReading = prevReading; }

    public double getCurrReading() { return currReading; }
    public void setCurrReading(double currReading) { this.currReading = currReading; }

    public double getUnitsConsumed() { return unitsConsumed; }
    public void setUnitsConsumed(double unitsConsumed) { this.unitsConsumed = unitsConsumed; }

    public double getNetAmount() { return netAmount; }
    public void setNetAmount(double netAmount) { this.netAmount = netAmount; }

    public double getTax() { return tax; }
    public void setTax(double tax) { this.tax = tax; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentDate() { return paymentDate; }
    public void setPaymentDate(String paymentDate) { this.paymentDate = paymentDate; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
}
