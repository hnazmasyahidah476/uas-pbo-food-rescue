package foodrescue.app;

import foodrescue.model.Distribution;
import foodrescue.model.FoodItem;
import foodrescue.model.RejectedFoodRecord;
import foodrescue.model.RescueStats;
import foodrescue.service.DistributionService;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Utilitas cetak laporan terminal untuk mode CLI & Demo.
 */
public final class ReportPrinter {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ReportPrinter() { }

    public static void printDashboard(DistributionService svc) {
        RescueStats s = svc.getRescueStats();
        System.out.println("==========================================================================");
        System.out.println(" SMART FOOD RESCUE & DISTRIBUTION  |  Waktu Sistem: " + svc.getNow().format(FMT));
        System.out.println(" Strategi Prioritas: " + svc.getPriorityStrategy().getName()
                + " (" + svc.getPriorityStrategy().getFormulaDescription() + ")");
        System.out.println("==========================================================================");
        System.out.printf(" Donasi: %d  | Item Layak: %d  | Item Ditolak: %d  | Stok Tersedia: %d porsi%n",
                s.totalDonations(), s.eligibleItemsCount(), s.rejectedSubmissionsCount(), s.availablePortions());
        System.out.printf(" Terselamatkan: %d porsi (%.2f kg) | Penerima Terbantu: %d | Match: %d ms%n",
                s.rescuedPortions(), s.rescuedWeightKg(), s.uniqueRecipientsHelped(), s.lastMatchingDurationMs());
        System.out.printf(" Permintaan Open: %d | Distribusi Pending: %d | In-Transit: %d | Delivered: %d%n",
                s.openRequestsCount(), s.pendingDistributions(), s.inProgressDistributions(), s.deliveredDistributions());
    }

    public static void printFoodItems(DistributionService svc) {
        System.out.println("\n--- DAFTAR ITEM DONASI MAKANAN ---");
        System.out.printf("%-8s %-30s %-14s %5s %-8s %-24s%n",
                "ID", "Nama Makanan", "Kategori", "Sisa", "Layak", "Umur Simpan");
        for (FoodItem item : svc.getAllFoodItems()) {
            boolean ok = item.isEligible(svc.getNow());
            System.out.printf("%-8s %-30s %-14s %5d %-8s %-24s%n",
                    item.getItemId(),
                    truncate(item.getName(), 29),
                    item.getFoodType(),
                    item.getRemainingQuantity(),
                    ok ? "LAYAK" : "EXPIRED",
                    item.getRemainingShelfLifeLabel(svc.getNow()));
        }
    }

    public static void printPriorityQueue(DistributionService svc) {
        System.out.println("\n--- ANTREAN PRIORITAS PENERIMA (" + svc.getPriorityStrategy().getName() + ") ---");
        List<DistributionService.PrioritizedRequest> queue = svc.prioritizedRequests();
        if (queue.isEmpty()) {
            System.out.println(" (Tidak ada permintaan terbuka)");
            return;
        }
        System.out.printf("%-8s %-28s %-12s %5s %6s %6s %8s%n",
                "Req ID", "Penerima", "Preferensi", "Butuh", "Urg", "Jiwa", "Skor");
        for (DistributionService.PrioritizedRequest pr : queue) {
            var r = pr.request();
            System.out.printf("%-8s %-28s %-12s %5d %6d %6d %8.2f%n",
                    r.getRequestId(),
                    truncate(r.getRecipientName(), 27),
                    r.getPreferredFoodType(),
                    r.getRemainingNeeded(),
                    r.getUrgencyLevel(),
                    r.getBeneficiaryCount(),
                    pr.score());
        }
    }

    public static void printDistributions(DistributionService svc) {
        System.out.println("\n--- DAFTAR PENYALURAN & KURIR ---");
        for (Distribution d : svc.getDistributions()) {
            System.out.printf("%-8s | %-22s -> %-24s | %3d (%5.1f kg) | %-11s | Kurir: %s%n",
                    d.getDistributionId(),
                    truncate(d.getFoodItemName(), 21),
                    truncate(d.getRecipientName(), 23),
                    d.getQuantity(),
                    d.getTotalWeightKg(),
                    d.getStatus().name(),
                    d.getVolunteerName() == null ? "-" : d.getVolunteerName());
        }
    }

    public static void printRejectedLogs(DistributionService svc) {
        System.out.println("\n--- RIWAYAT PENOLAKAN OTOMATIS (ExpiredFoodException) ---");
        for (RejectedFoodRecord r : svc.getRejectedRecords()) {
            System.out.printf("%-8s | %-24s | %-12s | %s%n",
                    r.recordId(), truncate(r.itemName(), 23), r.foodType(), r.reason());
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
