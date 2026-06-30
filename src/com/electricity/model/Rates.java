package com.electricity.model;

public class Rates {
    private String connectionType;
    private double slab1Rate;
    private double slab2Rate;
    private double slab3Rate;
    private double slab4Rate;
    private double fixedCharge;
    private double taxPercent;

    public Rates(String connectionType, double slab1Rate, double slab2Rate, double slab3Rate, double slab4Rate, double fixedCharge, double taxPercent) {
        this.connectionType = connectionType;
        this.slab1Rate = slab1Rate;
        this.slab2Rate = slab2Rate;
        this.slab3Rate = slab3Rate;
        this.slab4Rate = slab4Rate;
        this.fixedCharge = fixedCharge;
        this.taxPercent = taxPercent;
    }

    // Getters and Setters
    public String getConnectionType() { return connectionType; }
    public void setConnectionType(String connectionType) { this.connectionType = connectionType; }

    public double getSlab1Rate() { return slab1Rate; }
    public void setSlab1Rate(double slab1Rate) { this.slab1Rate = slab1Rate; }

    public double getSlab2Rate() { return slab2Rate; }
    public void setSlab2Rate(double slab2Rate) { this.slab2Rate = slab2Rate; }

    public double getSlab3Rate() { return slab3Rate; }
    public void setSlab3Rate(double slab3Rate) { this.slab3Rate = slab3Rate; }

    public double getSlab4Rate() { return slab4Rate; }
    public void setSlab4Rate(double slab4Rate) { this.slab4Rate = slab4Rate; }

    public double getFixedCharge() { return fixedCharge; }
    public void setFixedCharge(double fixedCharge) { this.fixedCharge = fixedCharge; }

    public double getTaxPercent() { return taxPercent; }
    public void setTaxPercent(double taxPercent) { this.taxPercent = taxPercent; }
}
