package com.foodrescue.model;

public class Volunteer extends User {
    private String kendaraan;
    private boolean tersedia;

    public Volunteer(String id, String nama, String username, String password,
                     String kendaraan) {
        super(id, nama, username, password);
        this.kendaraan = kendaraan;
        this.tersedia = true;
    }

    public String getKendaraan() { return kendaraan; }
    public boolean isTersedia() { return tersedia; }
    public void setTersedia(boolean status) { this.tersedia = status; }

    @Override
    public String getRole() {
        return "RELAWAN";
    }
}
