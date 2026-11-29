package com.foodrescue;

import com.foodrescue.exception.*;
import com.foodrescue.model.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Uji coba konsol untuk lapisan model. */
public class Main {
    public static void main(String[] args) {
        Donor donor = new Donor("USR-002", "Budi", "budi", "123",
                "Resto Sedap", "Jl. Mawar 1");
        Recipient penerima = new Recipient("USR-003", "Panti Al-Ikhlas", "panti", "123",
                40, 5, 2.5);
        Volunteer relawan = new Volunteer("USR-005", "Sari", "sari", "123", "Motor");

        // 1. Polymorphism: isEligible() beda tiap jenis makanan
        LocalDateTime sekarang = LocalDateTime.now();
        FoodItem[] daftar = {
            new CookedFood("Nasi Box", 50, "porsi", sekarang.minusHours(2)),
            new CookedFood("Ayam Goreng", 20, "porsi", sekarang.minusHours(6)),
            new PackagedFood("Roti", 30, "pcs", LocalDate.now().plusDays(3)),
            new FreshProduce("Sayur Bayam", 10, "kg", sekarang.minusHours(30))
        };

        Donation donasi = donor.buatDonasi();
        for (FoodItem f : daftar) {
            try {
                f.validasi(sekarang);
                donasi.tambahItem(f);
                System.out.println("DITERIMA : " + f);
            } catch (ExpiredFoodException e) {
                System.out.println("DITOLAK  : " + e.getMessage());
            }
        }
        System.out.println(donasi);

        // 2. Penyaluran + exception stok
        DistributionRequest req = penerima.ajukanPermintaan(200);
        try {
            donasi.kurangiStok(req.getJumlahDiminta());
        } catch (InsufficientStockException e) {
            System.out.println("PERINGATAN: " + e.getMessage());
        }

        // 3. Status pengantaran
        Distribution dist = new Distribution("DIS-001", donasi, req, 30);
        try {
            dist.tugaskan(relawan);
            dist.updateStatus(DistributionStatus.SELESAI);   // salah urutan
        } catch (InvalidStatusException e) {
            System.out.println("DITOLAK  : " + e.getMessage());
        }
        try {
            dist.updateStatus(DistributionStatus.DIAMBIL);
            dist.updateStatus(DistributionStatus.DALAM_PERJALANAN);
            dist.updateStatus(DistributionStatus.SELESAI);
            System.out.println(dist + " | relawan tersedia: " + relawan.isTersedia());
        } catch (InvalidStatusException e) {
            System.out.println("ERROR: " + e.getMessage());
        }
    }
}
