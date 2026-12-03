package com.foodrescue.ui;

import com.foodrescue.model.Admin;
import com.foodrescue.model.User;
import com.foodrescue.repository.DataRepository;
import com.foodrescue.service.DistributionService;
import com.foodrescue.service.WeightedPriority;
import java.io.IOException;

/** Menyimpan service dan pengguna yang sedang login, dipakai semua layar. */
public class AppContext {
    private static final String FILE_DATA = "data/foodrescue.dat";
    private static final DataRepository repo = new DataRepository(FILE_DATA);
    private static DistributionService service;
    private static User userAktif;

    public static DistributionService getService() {
        if (service == null) {
            mulai();
        }
        return service;
    }

    private static void mulai() {
        service = new DistributionService(new WeightedPriority());
        try {
            service.muat(repo);
        } catch (IOException e) {
            System.out.println("Data lama tidak bisa dimuat, mulai dari kosong: " + e.getMessage());
            service = new DistributionService(new WeightedPriority());
        }
        // Pastikan selalu ada satu akun Admin
        boolean adaAdmin = false;
        for (User u : service.getDaftarUser()) {
            if (u instanceof Admin) {
                adaAdmin = true;
            }
        }
        if (!adaAdmin) {
            service.daftarkanUser(new Admin("USR-900", "Administrator", "admin", "admin123"));
            simpan();
        }
    }

    public static void simpan() {
        try {
            service.simpan(repo);
        } catch (IOException e) {
            System.out.println("Gagal menyimpan data: " + e.getMessage());
        }
    }

    public static User getUserAktif() { return userAktif; }
    public static void setUserAktif(User u) { userAktif = u; }
}
