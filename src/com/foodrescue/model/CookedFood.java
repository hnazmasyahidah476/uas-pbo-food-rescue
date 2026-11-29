package com.foodrescue.model;

import java.time.LocalDateTime;

/** Makanan matang: layak maksimal 4 jam sejak dibuat (BR-01). */
public class CookedFood extends FoodItem {
    private static final int BATAS_JAM = 4;
    private LocalDateTime waktuDibuat;

    public CookedFood(String nama, int jumlah, String satuan, LocalDateTime waktuDibuat) {
        super(nama, jumlah, satuan);
        this.waktuDibuat = waktuDibuat;
    }

    @Override
    public boolean isEligible(LocalDateTime sekarang) {
        return !sekarang.isAfter(waktuDibuat.plusHours(BATAS_JAM));
    }

    @Override
    public String getJenis() {
        return "MATANG";
    }

    public LocalDateTime getWaktuDibuat() { return waktuDibuat; }
}
