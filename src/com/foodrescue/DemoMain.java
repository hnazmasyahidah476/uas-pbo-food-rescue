package com.foodrescue;

import com.foodrescue.exception.ExpiredFoodException;
import com.foodrescue.exception.InvalidStatusException;
import com.foodrescue.model.*;
import com.foodrescue.repository.DataRepository;
import com.foodrescue.service.DistributionService;
import com.foodrescue.service.WeightedPriority;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Demo konsol alur lengkap: donasi - permintaan - pencocokan - pengantaran - simpan/muat. */
public class DemoMain {
    public static void main(String[] args) {
        DistributionService svc = new DistributionService(new WeightedPriority());
        DataRepository repo = new DataRepository("data/foodrescue.dat");
        LocalDateTime sekarang = LocalDateTime.now();

        // 1. Pengguna
        Donor donor = new Donor("USR-002", "Budi", "budi", "123", "Resto Sedap", "Jl. Mawar 1");
        Recipient panti = new Recipient("USR-003", "Panti Al-Ikhlas", "panti", "123", 40, 5, 2.5);
        Recipient komunitas = new Recipient("USR-004", "Komunitas Peduli", "komunitas", "123", 15, 3, 1.0);
        Recipient individu = new Recipient("USR-006", "Pak Ujang", "ujang", "123", 3, 2, 8.0);
        Volunteer relawan = new Volunteer("USR-005", "Sari", "sari", "123", "Motor");
        svc.daftarkanUser(donor);
        svc.daftarkanUser(panti);
        svc.daftarkanUser(komunitas);
        svc.daftarkanUser(individu);
        svc.daftarkanUser(relawan);
        System.out.println("Login panti/123 : " + svc.login("panti", "123"));
        System.out.println("Login panti/salah : " + svc.login("panti", "salah"));

        // 2. Donasi layak
        System.out.println("\n== CATAT DONASI ==");
        Donation donasi = donor.buatDonasi();
        donasi.tambahItem(new CookedFood("Nasi Box", 50, "porsi", sekarang.minusHours(1)));
        donasi.tambahItem(new PackagedFood("Roti", 30, "pcs", LocalDate.now().plusDays(3)));
        try {
            svc.catatDonasi(donasi);
            System.out.println("Donasi diterima: " + donasi);
        } catch (ExpiredFoodException e) {
            System.out.println("DITOLAK: " + e.getMessage());
        }

        // 3. Donasi tidak layak
        Donation basi = donor.buatDonasi();
        basi.tambahItem(new CookedFood("Ayam Goreng", 20, "porsi", sekarang.minusHours(6)));
        try {
            svc.catatDonasi(basi);
        } catch (ExpiredFoodException e) {
            System.out.println("DITOLAK: " + e.getMessage());
        }

        // 4. Permintaan
        svc.ajukanPermintaan(panti.ajukanPermintaan(40));
        svc.ajukanPermintaan(komunitas.ajukanPermintaan(30));
        svc.ajukanPermintaan(individu.ajukanPermintaan(20));

        System.out.println("\n== PERINGKAT PRIORITAS ==");
        int no = 1;
        for (DistributionRequest r : svc.urutkanPermintaan()) {
            System.out.printf("%d. %s | skor %.1f | minta %d%n",
                    no++, r.getRecipient().getNama(), svc.hitungSkor(r), r.getJumlahDiminta());
        }

        // 5. Pencocokan
        System.out.println("\n== PENCOCOKAN (stok " + donasi.getSisaStok() + ") ==");
        List<Distribution> hasil = svc.cocokkan(donasi);
        for (Distribution dist : hasil) {
            System.out.println(dist);
        }
        System.out.println("Status donasi: " + donasi);

        // 6. Pengantaran
        System.out.println("\n== PENGANTARAN ==");
        Distribution pertama = hasil.get(0);
        try {
            svc.tugaskanRelawan(pertama, relawan);
            svc.perbaruiStatus(pertama, DistributionStatus.DIAMBIL);
            svc.perbaruiStatus(pertama, DistributionStatus.DALAM_PERJALANAN);
            svc.perbaruiStatus(pertama, DistributionStatus.SELESAI);
            System.out.println(pertama);
        } catch (InvalidStatusException e) {
            System.out.println("ERROR: " + e.getMessage());
        }
        System.out.println("Total makanan terselamatkan: " + svc.hitungTotalTerselamatkan());

        // 7. Simpan dan muat ulang
        System.out.println("\n== SIMPAN & MUAT ==");
        try {
            svc.simpan(repo);
            DistributionService baru = new DistributionService(new WeightedPriority());
            baru.muat(repo);
            System.out.println("Data dimuat: " + baru.getDaftarUser().size() + " pengguna, "
                    + baru.getDaftarDonasi().size() + " donasi, "
                    + baru.getDaftarPermintaan().size() + " permintaan, "
                    + baru.getDaftarDistribusi().size() + " distribusi");
            System.out.println("Total terselamatkan (setelah dimuat): "
                    + baru.hitungTotalTerselamatkan());
        } catch (IOException e) {
            System.out.println("Gagal menyimpan/memuat: " + e.getMessage());
        }
    }
}
