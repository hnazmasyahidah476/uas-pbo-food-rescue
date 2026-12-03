package com.foodrescue.model;

import java.time.LocalDateTime;

public class DistributionRequest implements java.io.Serializable {
    public static final String MENUNGGU = "MENUNGGU";
    public static final String DIPENUHI = "DIPENUHI";

    private String id;
    private Recipient recipient;
    private LocalDateTime tanggalRequest;
    private int jumlahDiminta;
    private String status;

    public DistributionRequest(String id, Recipient recipient, int jumlahDiminta) {
        if (jumlahDiminta <= 0) {
            throw new IllegalArgumentException("Jumlah diminta harus lebih dari 0");
        }
        this.id = id;
        this.recipient = recipient;
        this.jumlahDiminta = jumlahDiminta;
        this.tanggalRequest = LocalDateTime.now();
        this.status = MENUNGGU;
    }

    public String getId() { return id; }
    public Recipient getRecipient() { return recipient; }
    public LocalDateTime getTanggalRequest() { return tanggalRequest; }
    public int getJumlahDiminta() { return jumlahDiminta; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return id + " | " + recipient.getNama() + " | minta " + jumlahDiminta
                + " | " + status;
    }
}
