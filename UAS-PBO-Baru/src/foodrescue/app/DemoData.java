package foodrescue.app;

import foodrescue.model.Admin;
import foodrescue.model.CookedFood;
import foodrescue.model.Distribution;
import foodrescue.model.DistributionRequest;
import foodrescue.model.DistributionStatus;
import foodrescue.model.Donation;
import foodrescue.model.Donor;
import foodrescue.model.DonorType;
import foodrescue.model.FreshProduce;
import foodrescue.model.PackagedFood;
import foodrescue.model.Recipient;
import foodrescue.model.RecipientType;
import foodrescue.model.RejectedFoodRecord;
import foodrescue.model.RequestStatus;
import foodrescue.model.Volunteer;
import foodrescue.service.DistributionService;
import foodrescue.util.PasswordUtil;

import java.time.LocalDateTime;

/**
 * Seed data realistis untuk demonstrasi, CLI, dan pengujian Web API.
 */
public final class DemoData {
    public static final LocalDateTime DEFAULT_NOW = LocalDateTime.of(2026, 12, 4, 14, 0);

    private DemoData() { }

    public static DistributionService load() {
        return load(DEFAULT_NOW);
    }

    public static DistributionService load(LocalDateTime now) {
        DistributionService svc = new DistributionService(now);
        String pass = PasswordUtil.hash("1234");

        // 1. Aktor (Admin, Donor, Recipient, Volunteer)
        Admin admin = new Admin("USR-001", "Raka Pratama", "admin@foodrescue.id", pass,
                "0811-1000-001", "Pusat Komando Rescue, Jakarta", "Operasional Rescue", now.minusDays(10));

        Donor d1 = new Donor("USR-002", "Chef Dimas", "donor1@foodrescue.id", pass,
                "0812-2000-001", "Jl. Kemang Raya No. 18", DonorType.RESTAURANT,
                "Bistro Nusantara", 2.4, now.minusDays(8));
        Donor d2 = new Donor("USR-003", "Sari Wijaya", "donor2@foodrescue.id", pass,
                "0812-2000-002", "Jl. Sudirman Kav. 45", DonorType.HOTEL,
                "Grand Horizon Hotel", 3.8, now.minusDays(7));
        Donor d3 = new Donor("USR-004", "Andi Gunawan", "donor3@foodrescue.id", pass,
                "0812-2000-003", "Jl. Senopati No. 12", DonorType.SUPERMARKET,
                "FreshMart Organik", 1.9, now.minusDays(6));

        Recipient r1 = new Recipient("USR-005", "Panti Asuhan Harapan Bunda", "penerima1@foodrescue.id", pass,
                "0813-3000-001", "Jl. Tebet Timur No. 7", RecipientType.ORPHANAGE,
                65, 2.2, now.minusDays(5));
        Recipient r2 = new Recipient("USR-006", "Komunitas Berbagi Senja", "penerima2@foodrescue.id", pass,
                "0813-3000-002", "Jl. Manggarai Selatan No. 21", RecipientType.COMMUNITY,
                45, 4.5, now.minusDays(4));
        Recipient r3 = new Recipient("USR-007", "Ibu Siti Rahmawati", "penerima3@foodrescue.id", pass,
                "0813-3000-003", "Gang Melati RT 04/02", RecipientType.INDIVIDUAL,
                6, 1.2, now.minusDays(3));

        Volunteer v1 = new Volunteer("USR-008", "Budi Santoso", "kurir1@foodrescue.id", pass,
                "0815-4000-001", "Posko Tebet", "Motor Box", 60, true, 12, now.minusDays(9));
        Volunteer v2 = new Volunteer("USR-009", "Dina Kartika", "kurir2@foodrescue.id", pass,
                "0815-4000-002", "Posko Sudirman", "Mobil Blind Van", 120, true, 18, now.minusDays(9));
        Volunteer v3 = new Volunteer("USR-010", "Arif Hidayat", "kurir3@foodrescue.id", pass,
                "0815-4000-003", "Posko Kemang", "Motor Pendingin", 45, false, 9, now.minusDays(9));

        svc.addLoadedUser(admin);
        svc.addLoadedUser(d1);
        svc.addLoadedUser(d2);
        svc.addLoadedUser(d3);
        svc.addLoadedUser(r1);
        svc.addLoadedUser(r2);
        svc.addLoadedUser(r3);
        svc.addLoadedUser(v1);
        svc.addLoadedUser(v2);
        svc.addLoadedUser(v3);

        // 2. Donasi Riwayat (sudah tersalurkan & sedang dikirim untuk statistik awal)
        Donation don0 = new Donation("DON-001", d1.getUserId(), d1.getOrganizationName(), d1.getDonorType(),
                now.minusHours(3), "Batch sarapan pagi terselamatkan");
        CookedFood f0 = new CookedFood("FOD-001", "DON-001", d1.getUserId(), d1.getOrganizationName(),
                "Nasi Box Ayam Bakar", 20, 0, "porsi", 0.45, now.minusHours(3), true, now.minusHours(3));
        PackagedFood f0b = new PackagedFood("FOD-002", "DON-001", d3.getUserId(), d3.getOrganizationName(),
                "Paket Susu UHT & Biskuit", 15, 0, "paket", 0.50, now.toLocalDate().plusDays(14), true,
                "NutriPack", now.minusHours(2));
        don0.addItem(f0);
        don0.addItem(f0b);
        svc.addLoadedDonation(don0);

        // 3. Donasi Aktif (Composite: Donation memiliki banyak FoodItem)
        Donation don1 = new Donation("DON-002", d1.getUserId(), d1.getOrganizationName(), d1.getDonorType(),
                now.minusMinutes(45), "Surplus makan siang restoran");
        don1.addItem(new CookedFood("FOD-003", "DON-002", d1.getUserId(), d1.getOrganizationName(),
                "Nasi Box Rendang & Sayur", 40, 40, "porsi", 0.45, now.minusHours(1), true, now.minusMinutes(45)));
        don1.addItem(new CookedFood("FOD-004", "DON-002", d1.getUserId(), d1.getOrganizationName(),
                "Ayam Panggang Madu Siap Saji", 25, 25, "porsi", 0.35, now.minusHours(3).minusMinutes(20), true, now.minusMinutes(45)));
        svc.addLoadedDonation(don1);

        Donation don2 = new Donation("DON-003", d2.getUserId(), d2.getOrganizationName(), d2.getDonorType(),
                now.minusHours(1), "Surplus banquet & pastry hotel");
        don2.addItem(new CookedFood("FOD-005", "DON-003", d2.getUserId(), d2.getOrganizationName(),
                "Buffet Pasta & Sup Krim", 30, 30, "porsi", 0.40, now.minusHours(2), true, now.minusHours(1)));
        don2.addItem(new PackagedFood("FOD-006", "DON-003", d2.getUserId(), d2.getOrganizationName(),
                "Roti Gandum & Susu Kemasan", 50, 50, "paket", 0.50, now.toLocalDate().plusDays(10), true,
                "Horizon Bakery", now.minusHours(1)));
        svc.addLoadedDonation(don2);

        Donation don3 = new Donation("DON-004", d3.getUserId(), d3.getOrganizationName(), d3.getDonorType(),
                now.minusHours(2), "Produk segar harian supermarket");
        don3.addItem(new FreshProduce("FOD-007", "DON-004", d3.getUserId(), d3.getOrganizationName(),
                "Paket Sayur Bayam & Wortel", 35, 35, "paket", 1.00, now.minusHours(6), true, now.minusHours(2)));
        don3.addItem(new FreshProduce("FOD-008", "DON-004", d3.getUserId(), d3.getOrganizationName(),
                "Buah Pisang & Apel Segar", 28, 28, "paket", 0.80, now.minusHours(20), false, now.minusHours(2)));
        don3.addItem(new PackagedFood("FOD-009", "DON-004", d3.getUserId(), d3.getOrganizationName(),
                "Beras & Sereal Gizi", 45, 45, "paket", 1.00, now.toLocalDate().plusDays(45), true,
                "FreshMart", now.minusHours(2)));
        svc.addLoadedDonation(don3);

        // 4. Permintaan Bantuan (1 sudah terpenuhi sebagai riwayat + 4 OPEN untuk PriorityQueue)
        svc.addLoadedRequest(new DistributionRequest(
                "REQ-001", r1.getUserId(), r1.getName(), r1.getRecipientType(),
                "CookedFood", 20, 20, 8, r1.getBeneficiaryCount(), r1.getDistanceKm(),
                now.minusHours(4), RequestStatus.FULFILLED, "Makan pagi anak panti"));

        svc.addLoadedRequest(new DistributionRequest(
                "REQ-002", r1.getUserId(), r1.getName(), r1.getRecipientType(),
                "ANY", 40, 0, 9, r1.getBeneficiaryCount(), r1.getDistanceKm(),
                now.minusHours(5), RequestStatus.OPEN, "Kebutuhan makan malam 65 anak panti"));

        svc.addLoadedRequest(new DistributionRequest(
                "REQ-003", r2.getUserId(), r2.getName(), r2.getRecipientType(),
                "CookedFood", 30, 0, 7, r2.getBeneficiaryCount(), r2.getDistanceKm(),
                now.minusHours(8), RequestStatus.OPEN, "Dapur umum warga terdampak"));

        svc.addLoadedRequest(new DistributionRequest(
                "REQ-004", r3.getUserId(), r3.getName(), r3.getRecipientType(),
                "FreshProduce", 12, 0, 8, r3.getBeneficiaryCount(), r3.getDistanceKm(),
                now.minusHours(2), RequestStatus.OPEN, "Kebutuhan sayur & buah keluarga"));

        svc.addLoadedRequest(new DistributionRequest(
                "REQ-005", r1.getUserId(), r1.getName(), r1.getRecipientType(),
                "PackagedFood", 30, 0, 6, r1.getBeneficiaryCount(), r1.getDistanceKm(),
                now.minusHours(1), RequestStatus.OPEN, "Stok sarapan kering minggu ini"));

        // 5. Distribusi Awal (1 DELIVERED, 1 IN_TRANSIT dengan kurir3)
        svc.addLoadedDistribution(new Distribution(
                "DST-001", "REQ-001", r1.getUserId(), r1.getName(),
                "DON-001", "FOD-001", "Nasi Box Ayam Bakar", "CookedFood", d1.getOrganizationName(),
                20, 9.0, 74.5, "WeightedPriority",
                v1.getUserId(), v1.getName(), DistributionStatus.DELIVERED,
                now.minusHours(3), now.minusHours(2).minusMinutes(45), now.minusHours(2),
                "Diterima pengurus panti dalam kondisi hangat"));

        svc.addLoadedDistribution(new Distribution(
                "DST-002", "REQ-001", r2.getUserId(), r2.getName(),
                "DON-001", "FOD-002", "Paket Susu UHT & Biskuit", "PackagedFood", d3.getOrganizationName(),
                15, 7.5, 62.3, "WeightedPriority",
                v3.getUserId(), v3.getName(), DistributionStatus.IN_TRANSIT,
                now.minusHours(1), now.minusMinutes(45), null,
                "Kurir sedang menuju lokasi komunitas"));

        // 6. Log penolakan otomatis awal (demonstrasi ExpiredFoodException audit trail)
        svc.addLoadedRejectedRecord(new RejectedFoodRecord(
                "REJ-001", "Soto Ayam Sisa Malam", "CookedFood", d1.getOrganizationName(),
                18, "Sudah melewati batas 4 jam makanan matang (6 jam 15 menit sejak dimasak)",
                now.minusHours(2)));

        svc.setSequences(11, 5, 10, 6, 3, 2);
        return svc;
    }
}
