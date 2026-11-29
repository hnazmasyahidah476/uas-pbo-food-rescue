package com.foodrescue.model;

import java.time.LocalDateTime;

/** Produk segar: layak maksimal 24 jam sejak dicatat (BR-03). */
public class FreshProduce extends FoodItem {
    private static final int BATAS_JAM = 24;
    private LocalDateTime waktuDicatat;

    public FreshProduce(String nama, int jumlah, String satuan, LocalDateTime waktuDicatat) {
        super(nama, jumlah, satuan);
        this.waktuDicatat = waktuDicatat;
    }

    @Override
    public boolean isEligible(LocalDateTime sekarang) {
        return !sekarang.isAfter(waktuDicatat.plusHours(BATAS_JAM));
    }

    @Override
    public String getJenis() {
        return "SEGAR";
    }

    public LocalDateTime getWaktuDicatat() { return waktuDicatat; }
}
