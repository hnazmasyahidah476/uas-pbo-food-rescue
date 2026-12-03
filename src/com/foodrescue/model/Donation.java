package com.foodrescue.model;

import com.foodrescue.exception.InsufficientStockException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Satu kali donasi. Berisi banyak FoodItem (Composition) dan dimiliki satu Donor (Association). */
public class Donation implements java.io.Serializable {
    private String id;
    private Donor donor;
    private LocalDateTime tanggalDonasi;
    private DonationStatus status;
    private int jumlahTersalurkan;
    private List<FoodItem> items;

    public Donation(String id, Donor donor) {
        this.id = id;
        this.donor = donor;
        this.tanggalDonasi = LocalDateTime.now();
        this.status = DonationStatus.TERSEDIA;
        this.jumlahTersalurkan = 0;
        this.items = new ArrayList<>();
    }

    public void tambahItem(FoodItem item) {
        items.add(item);
    }

    public int getTotalJumlah() {
        int total = 0;
        for (FoodItem item : items) {
            total += item.getJumlah();
        }
        return total;
    }

    public int getSisaStok() {
        return getTotalJumlah() - jumlahTersalurkan;
    }

    /** BR-05: penyaluran tidak boleh melebihi stok. */
    public void kurangiStok(int jumlah) throws InsufficientStockException {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0");
        }
        if (jumlah > getSisaStok()) {
            throw new InsufficientStockException(
                    "Stok kurang. Diminta " + jumlah + ", tersedia " + getSisaStok(),
                    getSisaStok());
        }
        jumlahTersalurkan += jumlah;
        if (getSisaStok() == 0) {
            status = DonationStatus.HABIS;
        }
    }

    public String getId() { return id; }
    public Donor getDonor() { return donor; }
    public LocalDateTime getTanggalDonasi() { return tanggalDonasi; }
    public DonationStatus getStatus() { return status; }
    public int getJumlahTersalurkan() { return jumlahTersalurkan; }

    /** Mengembalikan salinan agar list asli tidak bisa diubah dari luar (Encapsulation). */
    public List<FoodItem> getItems() {
        return new ArrayList<>(items);
    }

    @Override
    public String toString() {
        return id + " oleh " + donor.getNamaUsaha() + " | sisa " + getSisaStok()
                + " | " + status;
    }
}
