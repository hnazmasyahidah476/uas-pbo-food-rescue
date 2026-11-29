package com.foodrescue.model;

import com.foodrescue.util.IdGenerator;
import java.time.LocalDateTime;

public class Recipient extends User {
    private int jumlahJiwa;
    private int tingkatUrgensi;   // 1 - 5
    private double jarakKm;
    private LocalDateTime tanggalDaftar;

    public Recipient(String id, String nama, String username, String password,
                     int jumlahJiwa, int tingkatUrgensi, double jarakKm) {
        super(id, nama, username, password);
        setJumlahJiwa(jumlahJiwa);
        setTingkatUrgensi(tingkatUrgensi);
        this.jarakKm = jarakKm;
        this.tanggalDaftar = LocalDateTime.now();
    }

    public DistributionRequest ajukanPermintaan(int jumlah) {
        return new DistributionRequest(IdGenerator.next("REQ"), this, jumlah);
    }

    public int getJumlahJiwa() { return jumlahJiwa; }
    public int getTingkatUrgensi() { return tingkatUrgensi; }
    public double getJarakKm() { return jarakKm; }
    public LocalDateTime getTanggalDaftar() { return tanggalDaftar; }

    public void setJumlahJiwa(int jumlahJiwa) {
        if (jumlahJiwa <= 0) {
            throw new IllegalArgumentException("Jumlah jiwa harus lebih dari 0");
        }
        this.jumlahJiwa = jumlahJiwa;
    }

    public void setTingkatUrgensi(int tingkatUrgensi) {
        if (tingkatUrgensi < 1 || tingkatUrgensi > 5) {
            throw new IllegalArgumentException("Urgensi harus 1 sampai 5");
        }
        this.tingkatUrgensi = tingkatUrgensi;
    }

    @Override
    public String getRole() {
        return "PENERIMA";
    }
}
