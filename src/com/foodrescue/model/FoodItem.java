package com.foodrescue.model;

import com.foodrescue.exception.ExpiredFoodException;
import java.time.LocalDateTime;

/** Abstract class jenis makanan. isEligible() di-override tiap turunan (Polymorphism). */
public abstract class FoodItem implements java.io.Serializable {
    private String nama;
    private int jumlah;
    private String satuan;

    public FoodItem(String nama, int jumlah, String satuan) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama makanan tidak boleh kosong");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0");
        }
        this.nama = nama;
        this.jumlah = jumlah;
        this.satuan = satuan;
    }

    public abstract boolean isEligible(LocalDateTime sekarang);

    public abstract String getJenis();

    /** Melempar ExpiredFoodException jika makanan tidak layak (BR-04). */
    public void validasi(LocalDateTime sekarang) throws ExpiredFoodException {
        if (!isEligible(sekarang)) {
            throw new ExpiredFoodException(
                    nama + " (" + getJenis() + ") tidak layak dikonsumsi, donasi ditolak");
        }
    }

    public String getNama() { return nama; }
    public int getJumlah() { return jumlah; }
    public String getSatuan() { return satuan; }

    @Override
    public String toString() {
        return nama + " [" + getJenis() + "] " + jumlah + " " + satuan;
    }
}
