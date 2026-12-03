package com.foodrescue.service;

import com.foodrescue.model.DistributionRequest;
import com.foodrescue.model.Recipient;

/** Kontrak perhitungan skor prioritas (Abstraction + Strategy Pattern). */
public interface PriorityStrategy {
    double hitungSkor(Recipient r, DistributionRequest req);
}
