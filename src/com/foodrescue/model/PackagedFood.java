package com.foodrescue.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Makanan kemasan: layak jika belum lewat tanggal kedaluwarsa (BR-02). */
public class PackagedFood extends FoodItem {
    private LocalDate tanggalKedaluwarsa;

    public PackagedFood(String nama, int jumlah, String satuan, LocalDate tanggalKedaluwarsa) {
        super(nama, jumlah, satuan);
        this.tanggalKedaluwarsa = tanggalKedaluwarsa;
    }

    @Override
    public boolean isEligible(LocalDateTime sekarang) {
        return !sekarang.toLocalDate().isAfter(tanggalKedaluwarsa);
    }

    @Override
    public String getJenis() {
        return "KEMASAN";
    }

    public LocalDate getTanggalKedaluwarsa() { return tanggalKedaluwarsa; }
}
