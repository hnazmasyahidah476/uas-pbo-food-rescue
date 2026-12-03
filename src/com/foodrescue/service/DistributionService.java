package com.foodrescue.service;

import com.foodrescue.exception.ExpiredFoodException;
import com.foodrescue.exception.InsufficientStockException;
import com.foodrescue.exception.InvalidStatusException;
import com.foodrescue.model.Distribution;
import com.foodrescue.model.DistributionRequest;
import com.foodrescue.model.DistributionStatus;
import com.foodrescue.model.Donation;
import com.foodrescue.model.DonationStatus;
import com.foodrescue.model.FoodItem;
import com.foodrescue.model.User;
import com.foodrescue.model.Volunteer;
import com.foodrescue.repository.DataRepository;
import com.foodrescue.repository.DataStore;
import com.foodrescue.util.IdGenerator;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** Logika bisnis utama. Memakai PriorityStrategy (Aggregation). */
public class DistributionService {
    private PriorityStrategy strategy;
    private DataStore store;

    public DistributionService(PriorityStrategy strategy) {
        this.strategy = strategy;
        this.store = new DataStore();
    }

    public void setStrategy(PriorityStrategy strategy) {
        this.strategy = strategy;
    }

    // ===== PENGGUNA =====
    public void daftarkanUser(User u) {
        for (User x : store.getUsers()) {
            if (x.getUsername().equalsIgnoreCase(u.getUsername())) {
                throw new IllegalArgumentException("Username '" + u.getUsername() + "' sudah dipakai");
            }
        }
        store.getUsers().add(u);
    }

    /** Mengembalikan User jika login benar, null jika salah. */
    public User login(String username, String password) {
        for (User u : store.getUsers()) {
            if (u.login(username, password)) {
                return u;
            }
        }
        return null;
    }

    // ===== DONASI (BR-01 s.d. BR-04) =====
    public void catatDonasi(Donation d) throws ExpiredFoodException {
        if (d.getItems().isEmpty()) {
            throw new IllegalArgumentException("Donasi harus berisi minimal satu makanan");
        }
        LocalDateTime sekarang = LocalDateTime.now();
        for (FoodItem item : d.getItems()) {
            item.validasi(sekarang);   // polymorphism: aturan beda tiap jenis
        }
        store.getDonations().add(d);
    }

    // ===== PERMINTAAN =====
    public void ajukanPermintaan(DistributionRequest r) {
        store.getRequests().add(r);
    }

    public double hitungSkor(DistributionRequest req) {
        return strategy.hitungSkor(req.getRecipient(), req);
    }

    /** Permintaan berstatus MENUNGGU, diurutkan dari skor tertinggi (BR-07). */
    public List<DistributionRequest> urutkanPermintaan() {
        List<DistributionRequest> daftar = new ArrayList<>();
        for (DistributionRequest r : store.getRequests()) {
            if (DistributionRequest.MENUNGGU.equals(r.getStatus())) {
                daftar.add(r);
            }
        }
        Map<DistributionRequest, Double> skor = new HashMap<>();
        for (DistributionRequest r : daftar) {
            skor.put(r, hitungSkor(r));
        }
        daftar.sort(Comparator.comparing((DistributionRequest r) -> skor.get(r)).reversed());
        return daftar;
    }

    // ===== PENCOCOKAN (BR-05, BR-06, BR-07) =====
    public List<Distribution> cocokkan(Donation d) {
        List<Distribution> hasil = new ArrayList<>();
        if (d.getStatus() == DonationStatus.HABIS) {
            return hasil;
        }

        Map<DistributionRequest, Double> skor = new HashMap<>();
        PriorityQueue<DistributionRequest> antrean = new PriorityQueue<>(
                (a, b) -> Double.compare(skor.get(b), skor.get(a)));
        for (DistributionRequest r : store.getRequests()) {
            if (DistributionRequest.MENUNGGU.equals(r.getStatus())) {
                skor.put(r, hitungSkor(r));
                antrean.add(r);
            }
        }

        while (!antrean.isEmpty() && d.getSisaStok() > 0) {
            DistributionRequest req = antrean.poll();
            int jumlah = salurkan(d, req.getJumlahDiminta());

            Distribution dist = new Distribution(IdGenerator.next("DIS"), d, req, jumlah);
            req.setStatus(DistributionRequest.DIPENUHI);
            store.getDistributions().add(dist);
            hasil.add(dist);
        }
        return hasil;
    }

    /** Jika stok kurang, salurkan sebagian sesuai sisa stok (keputusan kelompok). */
    private int salurkan(Donation d, int diminta) {
        try {
            d.kurangiStok(diminta);
            return diminta;
        } catch (InsufficientStockException e) {
            int sisa = e.getSisaStok();
            try {
                d.kurangiStok(sisa);
            } catch (InsufficientStockException ex) {
                throw new IllegalStateException(ex);
            }
            return sisa;
        }
    }

    // ===== RELAWAN & STATUS =====
    public void tugaskanRelawan(Distribution dist, Volunteer v) throws InvalidStatusException {
        dist.tugaskan(v);
    }

    public void perbaruiStatus(Distribution dist, DistributionStatus baru)
            throws InvalidStatusException {
        dist.updateStatus(baru);
    }

    public List<Distribution> getDistribusiRelawan(Volunteer v) {
        List<Distribution> hasil = new ArrayList<>();
        for (Distribution dist : store.getDistributions()) {
            if (dist.getVolunteer() == v) {
                hasil.add(dist);
            }
        }
        return hasil;
    }

    // ===== LAPORAN (FR-09) =====
    public int hitungTotalTerselamatkan() {
        int total = 0;
        for (Distribution dist : store.getDistributions()) {
            if (dist.getStatus() == DistributionStatus.SELESAI) {
                total += dist.getJumlahDisalurkan();
            }
        }
        return total;
    }

    // ===== PENYIMPANAN =====
    public void simpan(DataRepository repo) throws IOException {
        repo.simpan(store);
    }

    public void muat(DataRepository repo) throws IOException {
        store = repo.muat();
        int d = 0, r = 0, s = 0, u = 0;
        for (Donation x : store.getDonations()) d = Math.max(d, angka(x.getId()));
        for (DistributionRequest x : store.getRequests()) r = Math.max(r, angka(x.getId()));
        for (Distribution x : store.getDistributions()) s = Math.max(s, angka(x.getId()));
        for (User x : store.getUsers()) u = Math.max(u, angka(x.getId()));
        IdGenerator.set("USR", u);
        IdGenerator.set("DON", d);
        IdGenerator.set("REQ", r);
        IdGenerator.set("DIS", s);
    }

    private int angka(String id) {
        try {
            return Integer.parseInt(id.substring(id.lastIndexOf('-') + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ===== GETTER (salinan, Encapsulation) =====
    public List<User> getDaftarUser() { return new ArrayList<>(store.getUsers()); }
    public List<Donation> getDaftarDonasi() { return new ArrayList<>(store.getDonations()); }
    public List<DistributionRequest> getDaftarPermintaan() { return new ArrayList<>(store.getRequests()); }
    public List<Distribution> getDaftarDistribusi() { return new ArrayList<>(store.getDistributions()); }
}
