package com.foodrescue.service;

import com.foodrescue.model.DistributionRequest;
import com.foodrescue.model.Recipient;

/** Strategi alternatif: hanya melihat tingkat urgensi penerima. */
public class UrgencyPriority implements PriorityStrategy {

    @Override
    public double hitungSkor(Recipient r, DistributionRequest req) {
        return r.getTingkatUrgensi() * 20.0;
    }
}
