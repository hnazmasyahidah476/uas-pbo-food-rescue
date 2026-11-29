package com.foodrescue.model;

import com.foodrescue.util.IdGenerator;

public class Donor extends User {
    private String namaUsaha;
    private String alamat;

    public Donor(String id, String nama, String username, String password,
                 String namaUsaha, String alamat) {
        super(id, nama, username, password);
        this.namaUsaha = namaUsaha;
        this.alamat = alamat;
    }

    public Donation buatDonasi() {
        return new Donation(IdGenerator.next("DON"), this);
    }

    public String getNamaUsaha() { return namaUsaha; }
    public String getAlamat() { return alamat; }

    @Override
    public String getRole() {
        return "DONOR";
    }
}
