package com.foodrescue.service;

import com.foodrescue.model.DistributionRequest;
import com.foodrescue.model.Recipient;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * BR-06: skor = 0,4 x urgensi + 0,3 x jumlah jiwa + 0,2 x lama menunggu + 0,1 x kedekatan.
 * Setiap komponen dinormalisasi ke skala 0 - 100.
 */
public class WeightedPriority implements PriorityStrategy {

    @Override
    public double hitungSkor(Recipient r, DistributionRequest req) {
        double urgensi = r.getTingkatUrgensi() * 20.0;                 // 1-5 -> 20-100
        double jiwa = Math.min(r.getJumlahJiwa(), 100);                // maks 100 jiwa
        long jam = Duration.between(req.getTanggalRequest(), LocalDateTime.now()).toHours();
        double menunggu = Math.min(Math.max(jam, 0), 24) / 24.0 * 100; // maks 24 jam
        double dekat = Math.max(0, 100 - r.getJarakKm() * 10);         // 10 km -> 0

        return 0.4 * urgensi + 0.3 * jiwa + 0.2 * menunggu + 0.1 * dekat;
    }
}
