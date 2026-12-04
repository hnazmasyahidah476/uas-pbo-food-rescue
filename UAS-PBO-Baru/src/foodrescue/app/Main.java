package foodrescue.app;

import foodrescue.exception.FoodRescueException;
import foodrescue.exception.InvalidDataException;
import foodrescue.model.Distribution;
import foodrescue.model.DistributionStatus;
import foodrescue.model.Donor;
import foodrescue.model.Recipient;
import foodrescue.model.User;
import foodrescue.model.Volunteer;
import foodrescue.service.DistributionService;
import foodrescue.strategy.UrgencyPriority;
import foodrescue.strategy.WeightedPriority;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

/**
 * Entry point console untuk Smart Food Rescue & Distribution System.
 * Jalankan:
 *   java -cp out foodrescue.app.Main demo   (simulasi otomatis)
 *   java -cp out foodrescue.app.Main        (menu interaktif)
 *   java -cp out foodrescue.app.Main web    (menjalankan web server)
 */
public class Main {
    private static final BufferedReader IN = new BufferedReader(new InputStreamReader(System.in));

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && "web".equalsIgnoreCase(args[0])) {
            foodrescue.web.FoodRescueWebApp.main(new String[0]);
            return;
        }
        DistributionService svc = DemoData.load();
        if (args.length > 0 && "demo".equalsIgnoreCase(args[0])) {
            runDemo(svc);
            return;
        }
        runMenu(svc);
    }

    private static void runDemo(DistributionService svc) {
        System.out.println("##### SIMULASI SMART FOOD RESCUE & DISTRIBUTION SYSTEM #####");
        ReportPrinter.printDashboard(svc);
        ReportPrinter.printFoodItems(svc);
        ReportPrinter.printPriorityQueue(svc);
        ReportPrinter.printRejectedLogs(svc);

        try {
            User admin = svc.authenticate("admin@foodrescue.id", "1234");
            User donor = svc.authenticate("donor1@foodrescue.id", "1234");
            User recipient = svc.authenticate("penerima2@foodrescue.id", "1234");

            System.out.println("\n>>> Uji Validasi Otomatis: Donor mengirim makanan matang 6 jam lalu (harus ditolak)");
            try {
                svc.recordDonation(donor, null, List.of(
                        new DistributionService.FoodItemDraft(
                                "CookedFood", "Gulai Kambing Sisa Pagi", 15, "porsi", 0.4,
                                svc.getNow().minusHours(6), true, null, false, null, null, false)
                ), "Uji penolakan otomatis");
            } catch (FoodRescueException e) {
                System.out.println("[DITOLAK OTOMATIS] " + e.getMessage());
            }

            System.out.println("\n>>> Uji Pencocokan Prioritas (WeightedPriority + PriorityQueue)");
            DistributionService.MatchingResult res = svc.matchAndDistribute(admin);
            System.out.println("Terbentuk " + res.createdDistributions().size()
                    + " penyaluran dalam " + res.durationMs() + " ms (< 2000 ms)!");

            System.out.println("\n>>> Uji InsufficientStockException (mencoba menyalurkan melebihi stok)");
            try {
                var openReq = svc.submitRequest(recipient, null, "PackagedFood", 999, 8, "Uji batas stok");
                svc.manualDistribute(admin, openReq.getRequestId(), "FOD-006", 999);
            } catch (FoodRescueException e) {
                System.out.println("[DITOLAK] " + e.getMessage());
            }

            System.out.println("\n>>> Uji Penugasan Relawan & Status Pengantaran");
            if (!res.createdDistributions().isEmpty()) {
                Distribution first = res.createdDistributions().get(0);
                Volunteer kurir = svc.getVolunteers().stream().filter(Volunteer::isAvailable).findFirst().orElseThrow();
                svc.assignVolunteer(admin, first.getDistributionId(), kurir.getUserId());
                svc.updateDistributionStatus(kurir, first.getDistributionId(), DistributionStatus.IN_TRANSIT);
                svc.updateDistributionStatus(kurir, first.getDistributionId(), DistributionStatus.DELIVERED);
                System.out.println("Distribusi " + first.getDistributionId() + " selesai diantar oleh " + kurir.getName());
            }

            System.out.println("\n>>> Ganti Strategi Prioritas -> UrgencyPriority");
            svc.setPriorityStrategy(new UrgencyPriority());
            ReportPrinter.printPriorityQueue(svc);
            svc.setPriorityStrategy(new WeightedPriority());

            ReportPrinter.printDistributions(svc);
            ReportPrinter.printDashboard(svc);
        } catch (FoodRescueException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private static void runMenu(DistributionService svc) throws IOException {
        User current = null;
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("========== SMART FOOD RESCUE [" + svc.getNow() + "] ==========");
            System.out.println("User aktif: " + (current == null ? "(Belum login)" : current.getName() + " [" + current.getRoleLabel() + "]"));
            System.out.println(" 1. Login demo (admin/donor1/penerima1/kurir1)");
            System.out.println(" 2. Dashboard & statistik terselamatkan");
            System.out.println(" 3. Daftar makanan & status kelayakan");
            System.out.println(" 4. Antrean prioritas penerima (PriorityQueue)");
            System.out.println(" 5. Catat donasi makanan matang (Donor/Admin)");
            System.out.println(" 6. Ajukan permintaan bantuan (Penerima/Admin)");
            System.out.println(" 7. Jalankan Auto-Match prioritas (Admin)");
            System.out.println(" 8. Daftar distribusi & riwayat penolakan");
            System.out.println(" 9. Ganti strategi prioritas (Weighted / Urgency)");
            System.out.println("10. Majukan waktu simulasi (+2 jam)");
            System.out.println(" 0. Keluar");
            try {
                int choice = readInt("Pilih menu");
                switch (choice) {
                    case 1 -> {
                        String email = readText("Email (contoh admin@foodrescue.id)");
                        String pwd = readText("Password (default 1234)");
                        current = svc.authenticate(email, pwd);
                        System.out.println("Login berhasil sebagai " + current.getName() + " (" + current.getRoleLabel() + ")");
                    }
                    case 2 -> ReportPrinter.printDashboard(svc);
                    case 3 -> ReportPrinter.printFoodItems(svc);
                    case 4 -> ReportPrinter.printPriorityQueue(svc);
                    case 5 -> {
                        String name = readText("Nama makanan matang");
                        int qty = readInt("Jumlah porsi");
                        int hoursAgo = readInt("Dimasak berapa jam lalu (0-10)");
                        Donor targetDonor = svc.getDonors().get(0);
                        var don = svc.recordDonation(current, targetDonor.getUserId(), List.of(
                                new DistributionService.FoodItemDraft(
                                        "CookedFood", name, qty, "porsi", 0.4,
                                        svc.getNow().minusHours(hoursAgo), true, null, false, null, null, false)
                        ), "Input via CLI");
                        System.out.println("Donasi tercatat: " + don.getDonationId());
                    }
                    case 6 -> {
                        int qty = readInt("Jumlah porsi dibutuhkan");
                        int urg = readInt("Urgensi (1-10)");
                        Recipient targetRec = svc.getRecipients().get(0);
                        var req = svc.submitRequest(current, targetRec.getUserId(), "ANY", qty, urg, "Permintaan CLI");
                        System.out.println("Permintaan tercatat: " + req.getRequestId());
                    }
                    case 7 -> {
                        var res = svc.matchAndDistribute(current);
                        System.out.println("Pencocokan selesai: " + res.createdDistributions().size()
                                + " penyaluran dibuat dalam " + res.durationMs() + " ms");
                    }
                    case 8 -> {
                        ReportPrinter.printDistributions(svc);
                        ReportPrinter.printRejectedLogs(svc);
                    }
                    case 9 -> {
                        System.out.println("1. WeightedPriority  2. UrgencyPriority");
                        int s = readInt("Pilih");
                        svc.setPriorityStrategy(s == 2 ? new UrgencyPriority() : new WeightedPriority());
                        System.out.println("Strategi aktif: " + svc.getPriorityStrategy().getName());
                    }
                    case 10 -> {
                        svc.advanceHours(2);
                        System.out.println("Waktu sistem dimajukan +2 jam -> " + svc.getNow());
                    }
                    case 0 -> running = false;
                    default -> System.out.println("Menu tidak dikenal.");
                }
            } catch (FoodRescueException e) {
                System.out.println("[DITOLAK] " + e.getMessage());
            } catch (InvalidDataException | IllegalArgumentException e) {
                System.out.println("[DATA TIDAK VALID] " + e.getMessage());
            }
        }
    }

    private static String readText(String label) throws IOException {
        System.out.print(label + ": ");
        String line = IN.readLine();
        return line == null ? "" : line.trim();
    }

    private static int readInt(String label) throws IOException {
        System.out.print(label + ": ");
        String line = IN.readLine();
        try {
            return Integer.parseInt(line == null ? "" : line.trim());
        } catch (NumberFormatException e) {
            throw new InvalidDataException("Masukkan angka bulat yang valid");
        }
    }
}
