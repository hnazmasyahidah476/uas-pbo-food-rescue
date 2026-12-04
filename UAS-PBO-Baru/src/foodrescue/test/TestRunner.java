package foodrescue.test;

import foodrescue.app.DemoData;
import foodrescue.exception.ExpiredFoodException;
import foodrescue.exception.InsufficientStockException;
import foodrescue.exception.UnauthorizedException;
import foodrescue.model.CookedFood;
import foodrescue.model.Distribution;
import foodrescue.model.DistributionStatus;
import foodrescue.model.Donation;
import foodrescue.model.FoodItem;
import foodrescue.model.FreshProduce;
import foodrescue.model.PackagedFood;
import foodrescue.model.RescueStats;
import foodrescue.model.Role;
import foodrescue.model.User;
import foodrescue.model.Volunteer;
import foodrescue.service.DistributionService;
import foodrescue.strategy.UrgencyPriority;
import foodrescue.strategy.WeightedPriority;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pengujian otomatis domain OOP tanpa library eksternal.
 * Jalankan: java -cp out foodrescue.test.TestRunner
 */
public class TestRunner {
    private static final LocalDateTime NOW = DemoData.DEFAULT_NOW;

    @FunctionalInterface
    private interface Scenario {
        void run() throws Exception;
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void eq(Object expected, Object actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " | diharapkan=" + expected + ", aktual=" + actual);
        }
    }

    private static <T extends Throwable> void throwsEx(Class<T> type, Scenario s) {
        try {
            s.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) return;
            throw new AssertionError("Exception salah: diharapkan " + type.getSimpleName()
                    + ", aktual " + t.getClass().getSimpleName() + " (" + t.getMessage() + ")");
        }
        throw new AssertionError("Diharapkan " + type.getSimpleName() + " tetapi tidak ada exception");
    }

    public static void main(String[] args) {
        Map<String, Scenario> tests = new LinkedHashMap<>();

        tests.put("T01 Polimorfisme FoodItem.isEligible(): CookedFood <= 4 jam", () -> {
            CookedFood fresh = new CookedFood("I1", "D1", "U1", "Resto", "Nasi Box", 10, "porsi", 0.4,
                    NOW.minusHours(3), true, NOW);
            CookedFood boundary = new CookedFood("I2", "D1", "U1", "Resto", "Nasi Box 4j", 10, "porsi", 0.4,
                    NOW.minusHours(4), true, NOW);
            CookedFood expired = new CookedFood("I3", "D1", "U1", "Resto", "Nasi Basi", 10, "porsi", 0.4,
                    NOW.minusHours(4).minusMinutes(1), true, NOW);
            check(fresh.isEligible(NOW), "3 jam harus layak");
            check(boundary.isEligible(NOW), "tepat 4 jam masih layak");
            check(!expired.isEligible(NOW), "> 4 jam harus tidak layak");
        });

        tests.put("T02 Polimorfisme FoodItem.isEligible(): PackagedFood cek expiry & segel", () -> {
            PackagedFood ok = new PackagedFood("P1", "D1", "U1", "Mart", "Susu UHT", 10, "kotak", 0.25,
                    NOW.toLocalDate(), true, "Brand", NOW);
            PackagedFood unsealed = new PackagedFood("P2", "D1", "U1", "Mart", "Susu Terbuka", 10, "kotak", 0.25,
                    NOW.toLocalDate().plusDays(5), false, "Brand", NOW);
            PackagedFood expired = new PackagedFood("P3", "D1", "U1", "Mart", "Susu Expired", 10, "kotak", 0.25,
                    NOW.toLocalDate().minusDays(1), true, "Brand", NOW);
            check(ok.isEligible(NOW), "expiry hari ini + segel utuh harus layak");
            check(!unsealed.isEligible(NOW), "segel rusak harus ditolak");
            check(!expired.isEligible(NOW), "lewat tanggal kedaluwarsa harus ditolak");
        });

        tests.put("T03 Polimorfisme FoodItem.isEligible(): FreshProduce <= 24 jam", () -> {
            FreshProduce ok = new FreshProduce("F1", "D1", "U1", "Mart", "Bayam", 10, "ikat", 0.3,
                    NOW.minusHours(24), true, NOW);
            FreshProduce expired = new FreshProduce("F2", "D1", "U1", "Mart", "Bayam Layu", 10, "ikat", 0.3,
                    NOW.minusHours(25), true, NOW);
            check(ok.isEligible(NOW), "24 jam harus layak");
            check(!expired.isEligible(NOW), "> 24 jam harus ditolak");
        });

        tests.put("T04 Inheritance User & Registrasi + Autentikasi RBAC", () -> {
            DistributionService svc = DemoData.load(NOW);
            User reg = svc.registerUser(Role.DONOR, "Hotel Melati", "hotel@melati.id", "rahasia",
                    "0811", "Jl. Merdeka", null, "Hotel Melati", null, 0, 1.5, null, 0);
            eq(Role.DONOR, reg.getRole(), "Role harus DONOR");
            User auth = svc.authenticate("hotel@melati.id", "rahasia");
            eq(reg.getUserId(), auth.getUserId(), "User login harus cocok");
            throwsEx(UnauthorizedException.class, () -> svc.authenticate("hotel@melati.id", "salah"));
        });

        tests.put("T05 Keamanan RBAC: Donor & Penerima ditolak menjalankan aksi Admin", () -> {
            DistributionService svc = DemoData.load(NOW);
            User donor = svc.authenticate("donor1@foodrescue.id", "1234");
            User recipient = svc.authenticate("penerima1@foodrescue.id", "1234");
            throwsEx(UnauthorizedException.class, () -> svc.matchAndDistribute(donor));
            throwsEx(UnauthorizedException.class, () -> svc.recordDonation(recipient, null, List.of(), "x"));
        });

        tests.put("T06 Composition Donation + Auto-Reject ExpiredFoodException", () -> {
            DistributionService svc = DemoData.load(NOW);
            User donor = svc.authenticate("donor1@foodrescue.id", "1234");
            int rejBefore = svc.getRejectedRecords().size();
            throwsEx(ExpiredFoodException.class, () -> svc.recordDonation(donor, null, List.of(
                    new DistributionService.FoodItemDraft("CookedFood", "Rendang 5 Jam", 10, "porsi", 0.4,
                            NOW.minusHours(5), true, null, false, null, null, false)
            ), "Uji expired"));
            eq(rejBefore + 1, svc.getRejectedRecords().size(), "Penolakan harus dicatat ke rejectedRecords");

            Donation ok = svc.recordDonation(donor, null, List.of(
                    new DistributionService.FoodItemDraft("CookedFood", "Soto Hangat", 12, "porsi", 0.4,
                            NOW.minusHours(1), true, null, false, null, null, false),
                    new DistributionService.FoodItemDraft("FreshProduce", "Jeruk Segar", 15, "kg", 1.0,
                            null, false, null, false, null, NOW.minusHours(3), true)
            ), "Batch ganda");
            eq(2, ok.getItems().size(), "Donation composition harus menyimpan 2 FoodItem");
        });

        tests.put("T07 PriorityStrategy: WeightedPriority (0.4/0.3/0.2/0.1) & UrgencyPriority", () -> {
            DistributionService svc = DemoData.load(NOW);
            svc.setPriorityStrategy(new WeightedPriority());
            var weightedList = svc.prioritizedRequests();
            check(weightedList.size() >= 3, "Harus ada >= 3 permintaan open");
            check(weightedList.get(0).score() >= weightedList.get(1).score(), "PriorityQueue harus urut menurun");

            svc.setPriorityStrategy(new UrgencyPriority());
            var urgencyList = svc.prioritizedRequests();
            check(urgencyList.get(0).request().getUrgencyLevel() >= urgencyList.get(1).request().getUrgencyLevel(),
                    "UrgencyPriority harus menempatkan urgensi tertinggi di depan");
        });

        tests.put("T08 Pencocokan donasi < 2 detik & tidak melebihi stok (InsufficientStockException)", () -> {
            DistributionService svc = DemoData.load(NOW);
            User admin = svc.authenticate("admin@foodrescue.id", "1234");
            User recipient = svc.authenticate("penerima3@foodrescue.id", "1234");

            var req = svc.submitRequest(recipient, null, "PackagedFood", 500, 9, "Butuh banyak");
            FoodItem packaged = svc.findFoodItemById("FOD-006");
            int avail = packaged.getRemainingQuantity();
            throwsEx(InsufficientStockException.class, () -> svc.manualDistribute(admin, req.getRequestId(), "FOD-006", avail + 1));

            var result = svc.matchAndDistribute(admin);
            check(!result.createdDistributions().isEmpty(), "Auto-match harus menghasilkan distribusi");
            check(result.durationMs() < 2000L, "Durasi pencocokan wajib < 2000 ms (aktual: " + result.durationMs() + " ms)");
            for (FoodItem fi : svc.getAllFoodItems()) {
                check(fi.getRemainingQuantity() >= 0, "Stok tidak boleh negatif");
            }
        });

        tests.put("T09 Penugasan Relawan & Siklus Status Distribusi -> Statistik Terselamatkan", () -> {
            DistributionService svc = DemoData.load(NOW);
            User admin = svc.authenticate("admin@foodrescue.id", "1234");
            var res = svc.matchAndDistribute(admin);
            Distribution dist = res.createdDistributions().get(0);
            Volunteer vol = svc.getVolunteers().stream().filter(Volunteer::isAvailable).findFirst().orElseThrow();
            int beforeCompleted = vol.getCompletedDeliveries();

            svc.assignVolunteer(admin, dist.getDistributionId(), vol.getUserId());
            eq(DistributionStatus.ASSIGNED, dist.getStatus(), "Status harus ASSIGNED");
            check(!vol.isAvailable(), "Relawan sedang bertugas harus unavailable");

            svc.updateDistributionStatus(vol, dist.getDistributionId(), DistributionStatus.IN_TRANSIT);
            eq(DistributionStatus.IN_TRANSIT, dist.getStatus(), "Status harus IN_TRANSIT");

            svc.updateDistributionStatus(vol, dist.getDistributionId(), DistributionStatus.DELIVERED);
            eq(DistributionStatus.DELIVERED, dist.getStatus(), "Status harus DELIVERED");
            check(vol.isAvailable(), "Relawan harus tersedia kembali setelah DELIVERED");
            eq(beforeCompleted + 1, vol.getCompletedDeliveries(), "Jumlah pengantaran selesai bertambah");

            RescueStats stats = svc.getRescueStats();
            check(stats.rescuedPortions() > 0 && stats.rescuedWeightKg() > 0, "Statistik terselamatkan harus > 0");
        });

        tests.put("T10 Simulasi waktu: CookedFood lewat 4 jam otomatis tidak layak", () -> {
            DistributionService svc = DemoData.load(NOW);
            FoodItem rendang = svc.findFoodItemById("FOD-003"); // dimasak 1 jam lalu -> sisa 3 jam
            check(rendang.isEligible(svc.getNow()), "Awalnya layak");
            svc.advanceHours(4); // sekarang 5 jam sejak dimasak
            check(!rendang.isEligible(svc.getNow()), "Setelah +4 jam harus tidak layak");
        });

        int passed = 0;
        int failed = 0;
        System.out.println("HASIL PENGUJIAN UNIT OOP SMART FOOD RESCUE");
        System.out.println("-".repeat(95));
        for (Map.Entry<String, Scenario> entry : tests.entrySet()) {
            try {
                entry.getValue().run();
                System.out.printf("[LULUS] %s%n", entry.getKey());
                passed++;
            } catch (Throwable t) {
                System.out.printf("[GAGAL] %s -> %s%n", entry.getKey(), t.getMessage());
                failed++;
            }
        }
        System.out.println("-".repeat(95));
        System.out.printf("Total: %d skenario | Lulus: %d | Gagal: %d%n", passed + failed, passed, failed);
        if (failed > 0) System.exit(1);
    }
}
