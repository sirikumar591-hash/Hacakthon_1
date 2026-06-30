package com.electricity.model;

public class Consumer {
    private String consumerId;
    private String name;
    private String meterNo;
    private String address;
    private String phone;
    private String email;
    private String phase;
    private String connectionType;

    public Consumer(String consumerId, String name, String meterNo, String address, String phone, String email, String phase, String connectionType) {
        this.consumerId = consumerId;
        this.name = name;
        this.meterNo = meterNo;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.phase = phase;
        this.connectionType = connectionType;
    }

    // Getters and Setters
    public String getConsumerId() { return consumerId; }
    public void setConsumerId(String consumerId) { this.consumerId = consumerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getMeterNo() { return meterNo; }
    public void setMeterNo(String meterNo) { this.meterNo = meterNo; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

    public String getConnectionType() { return connectionType; }
    public void setConnectionType(String connectionType) { this.connectionType = connectionType; }
}
