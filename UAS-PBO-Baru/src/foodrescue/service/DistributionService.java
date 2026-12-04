package foodrescue.service;

import foodrescue.exception.EntityNotFoundException;
import foodrescue.exception.ExpiredFoodException;
import foodrescue.exception.FoodRescueException;
import foodrescue.exception.InsufficientStockException;
import foodrescue.exception.InvalidDataException;
import foodrescue.exception.UnauthorizedException;
import foodrescue.model.Admin;
import foodrescue.model.CookedFood;
import foodrescue.model.Distribution;
import foodrescue.model.DistributionRequest;
import foodrescue.model.DistributionStatus;
import foodrescue.model.Donation;
import foodrescue.model.Donor;
import foodrescue.model.DonorType;
import foodrescue.model.FoodItem;
import foodrescue.model.FreshProduce;
import foodrescue.model.PackagedFood;
import foodrescue.model.Recipient;
import foodrescue.model.RecipientType;
import foodrescue.model.RejectedFoodRecord;
import foodrescue.model.RequestStatus;
import foodrescue.model.RescueStats;
import foodrescue.model.Role;
import foodrescue.model.User;
import foodrescue.model.Volunteer;
import foodrescue.strategy.PriorityStrategy;
import foodrescue.strategy.UrgencyPriority;
import foodrescue.strategy.WeightedPriority;
import foodrescue.util.PasswordUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Facade layanan bisnis inti untuk Smart Food Rescue & Distribution System.
 * Menggunakan HashMap (lookup cepat O(1)), ArrayList (daftar transaksi/log),
 * dan PriorityQueue (antrean prioritas penyaluran berbasis PriorityStrategy).
 */
public class DistributionService {

    public record FoodItemDraft(
            String foodType,
            String name,
            int quantity,
            String unit,
            double weightKgPerUnit,
            LocalDateTime cookedAt,
            boolean keptWarm,
            LocalDate expiryDate,
            boolean sealed,
            String brand,
            LocalDateTime harvestedAt,
            boolean refrigerated
    ) { }

    public record PrioritizedRequest(
            DistributionRequest request,
            double score,
            PriorityStrategy.ScoreBreakdown breakdown
    ) { }

    public record MatchingResult(
            List<Distribution> createdDistributions,
            long durationMs,
            String strategyName
    ) { }

    private LocalDateTime now;
    private PriorityStrategy priorityStrategy;

    // Collections sesuai rancangan PBO: HashMap, ArrayList, PriorityQueue
    private final HashMap<String, User> usersById = new HashMap<>();
    private final HashMap<String, User> usersByEmail = new HashMap<>();
    private final HashMap<String, Donation> donationsById = new HashMap<>();
    private final HashMap<String, FoodItem> foodItemsById = new HashMap<>();

    private final ArrayList<User> users = new ArrayList<>();
    private final ArrayList<Donation> donations = new ArrayList<>();
    private final ArrayList<DistributionRequest> requests = new ArrayList<>();
    private final ArrayList<Distribution> distributions = new ArrayList<>();
    private final ArrayList<RejectedFoodRecord> rejectedRecords = new ArrayList<>();

    private int userSeq = 1;
    private int donationSeq = 1;
    private int itemSeq = 1;
    private int requestSeq = 1;
    private int distributionSeq = 1;
    private int rejectedSeq = 1;
    private long lastMatchingDurationMs = 1L;

    public DistributionService(LocalDateTime initialNow) {
        this(initialNow, new WeightedPriority());
    }

    public DistributionService(LocalDateTime initialNow, PriorityStrategy priorityStrategy) {
        this.now = initialNow == null ? LocalDateTime.now() : initialNow;
        this.priorityStrategy = priorityStrategy == null ? new WeightedPriority() : priorityStrategy;
    }

    // ------------------------------------------------------------------
    // Clock & Strategy
    // ------------------------------------------------------------------
    public LocalDateTime getNow() { return now; }
    public void setNow(LocalDateTime now) {
        if (now == null) throw new InvalidDataException("Waktu sistem tidak boleh null");
        this.now = now;
    }

    public void advanceHours(long hours) {
        if (hours <= 0) throw new InvalidDataException("Penambahan jam harus > 0");
        this.now = this.now.plusHours(hours);
    }

    public void advanceDays(long days) {
        if (days <= 0) throw new InvalidDataException("Penambahan hari harus > 0");
        this.now = this.now.plusDays(days);
    }

    public PriorityStrategy getPriorityStrategy() { return priorityStrategy; }

    public void setPriorityStrategy(PriorityStrategy strategy) {
        if (strategy == null) throw new InvalidDataException("Strategi prioritas tidak boleh null");
        this.priorityStrategy = strategy;
    }

    public void setPriorityStrategyByCode(String code) {
        if (code == null || code.isBlank()) throw new InvalidDataException("Kode strategi wajib diisi");
        switch (code.trim().toUpperCase(Locale.ROOT)) {
            case "WEIGHTED" -> this.priorityStrategy = new WeightedPriority();
            case "URGENCY" -> this.priorityStrategy = new UrgencyPriority();
            default -> throw new InvalidDataException("Strategi prioritas tidak dikenal: " + code);
        }
    }

    // ------------------------------------------------------------------
    // Seed / Load helpers (untuk Repository)
    // ------------------------------------------------------------------
    public void addLoadedUser(User user) {
        users.add(user);
        usersById.put(user.getUserId(), user);
        usersByEmail.put(user.getEmail(), user);
    }

    public void addLoadedDonation(Donation donation) {
        donations.add(donation);
        donationsById.put(donation.getDonationId(), donation);
        for (FoodItem item : donation.getItems()) {
            foodItemsById.put(item.getItemId(), item);
        }
    }

    public void addLoadedRequest(DistributionRequest req) {
        requests.add(req);
    }

    public void addLoadedDistribution(Distribution dist) {
        distributions.add(dist);
    }

    public void addLoadedRejectedRecord(RejectedFoodRecord rec) {
        rejectedRecords.add(rec);
    }

    public void setSequences(int userSeq, int donationSeq, int itemSeq, int requestSeq,
                             int distributionSeq, int rejectedSeq) {
        this.userSeq = Math.max(1, userSeq);
        this.donationSeq = Math.max(1, donationSeq);
        this.itemSeq = Math.max(1, itemSeq);
        this.requestSeq = Math.max(1, requestSeq);
        this.distributionSeq = Math.max(1, distributionSeq);
        this.rejectedSeq = Math.max(1, rejectedSeq);
    }

    // ------------------------------------------------------------------
    // 1. Registrasi & Login Pengguna + Keamanan RBAC
    // ------------------------------------------------------------------
    public User registerUser(Role role, String name, String email, String plainPassword,
                             String phone, String address,
                             DonorType donorType, String organizationName,
                             RecipientType recipientType, int beneficiaryCount,
                             double distanceKm, String vehicleType, int maxCapacityPortions) {
        if (role == null) throw new InvalidDataException("Peran pengguna wajib dipilih");
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new InvalidDataException("Format email tidak valid");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (usersByEmail.containsKey(normalizedEmail)) {
            throw new InvalidDataException("Email '" + normalizedEmail + "' sudah terdaftar");
        }
        if (plainPassword == null || plainPassword.length() < 4) {
            throw new InvalidDataException("Password minimal 4 karakter");
        }

        String id = String.format("USR-%03d", userSeq++);
        String hash = PasswordUtil.hash(plainPassword);
        User user = switch (role) {
            case ADMIN -> new Admin(id, name, normalizedEmail, hash, phone, address, "Operasional Rescue", now);
            case DONOR -> new Donor(id, name, normalizedEmail, hash, phone, address,
                    donorType == null ? DonorType.RESTAURANT : donorType,
                    organizationName, distanceKm, now);
            case RECIPIENT -> new Recipient(id, name, normalizedEmail, hash, phone, address,
                    recipientType == null ? RecipientType.COMMUNITY : recipientType,
                    beneficiaryCount <= 0 ? 10 : beneficiaryCount, distanceKm, now);
            case VOLUNTEER -> new Volunteer(id, name, normalizedEmail, hash, phone, address,
                    vehicleType, maxCapacityPortions <= 0 ? 60 : maxCapacityPortions, true, 0, now);
        };
        addLoadedUser(user);
        return user;
    }

    public User authenticate(String email, String plainPassword) throws UnauthorizedException {
        if (email == null || email.isBlank() || plainPassword == null || plainPassword.isBlank()) {
            throw new UnauthorizedException("Email dan password wajib diisi");
        }
        User user = usersByEmail.get(email.trim().toLowerCase(Locale.ROOT));
        if (user == null || !PasswordUtil.matches(plainPassword, user.getPasswordHash())) {
            throw new UnauthorizedException("Email atau password salah");
        }
        return user;
    }

    public void requireRole(User actor, Role... allowed) throws UnauthorizedException {
        if (actor == null) {
            throw new UnauthorizedException("Silakan login terlebih dahulu");
        }
        for (Role r : allowed) {
            if (actor.getRole() == r) {
                return;
            }
        }
        throw new UnauthorizedException("Akses ditolak untuk peran " + actor.getRoleLabel());
    }

    public User findUserById(String userId) throws EntityNotFoundException {
        User u = usersById.get(userId);
        if (u == null) throw new EntityNotFoundException("User", userId);
        return u;
    }

    public User findUserByEmail(String email) {
        if (email == null) return null;
        return usersByEmail.get(email.trim().toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------
    // 2 & 3. Pencatatan Donasi Makanan & Validasi Kelayakan Otomatis
    // ------------------------------------------------------------------
    public Donation recordDonation(User actor, String donorIdOverride, List<FoodItemDraft> drafts, String notes)
            throws FoodRescueException {
        requireRole(actor, Role.DONOR, Role.ADMIN);
        if (drafts == null || drafts.isEmpty()) {
            throw new InvalidDataException("Minimal 1 item makanan harus dicatat dalam donasi");
        }

        Donor donor;
        if (actor instanceof Donor d) {
            donor = d;
        } else {
            if (donorIdOverride == null || donorIdOverride.isBlank()) {
                throw new InvalidDataException("Admin harus memilih Donor pemilik donasi");
            }
            User target = findUserById(donorIdOverride.trim());
            if (!(target instanceof Donor d)) {
                throw new InvalidDataException("User '" + donorIdOverride + "' bukan Donor");
            }
            donor = d;
        }

        String donationId = String.format("DON-%03d", donationSeq++);
        Donation donation = new Donation(donationId, donor.getUserId(), donor.getOrganizationName(),
                donor.getDonorType(), now, notes);

        int tempItemSeq = itemSeq;
        List<FoodItem> validatedItems = new ArrayList<>();
        for (FoodItemDraft draft : drafts) {
            String itemId = String.format("FOD-%03d", tempItemSeq++);
            FoodItem item = buildFoodItem(itemId, donationId, donor, draft);
            if (!item.isEligible(now)) {
                String reason = item.getIneligibilityReason(now);
                RejectedFoodRecord rejected = new RejectedFoodRecord(
                        String.format("REJ-%03d", rejectedSeq++),
                        item.getName(),
                        item.getFoodType(),
                        donor.getOrganizationName(),
                        item.getInitialQuantity(),
                        reason,
                        now
                );
                rejectedRecords.add(0, rejected);
                throw new ExpiredFoodException(item.getName(), item.getFoodType(), reason);
            }
            validatedItems.add(item);
        }

        itemSeq = tempItemSeq;
        for (FoodItem item : validatedItems) {
            donation.addItem(item);
            foodItemsById.put(item.getItemId(), item);
        }
        donations.add(0, donation);
        donationsById.put(donationId, donation);
        return donation;
    }

    private FoodItem buildFoodItem(String itemId, String donationId, Donor donor, FoodItemDraft d) {
        if (d == null || d.foodType() == null || d.foodType().isBlank()) {
            throw new InvalidDataException("Kategori FoodItem wajib dipilih");
        }
        return switch (d.foodType().trim()) {
            case "CookedFood" -> new CookedFood(
                    itemId, donationId, donor.getUserId(), donor.getOrganizationName(),
                    d.name(), d.quantity(), d.unit(), d.weightKgPerUnit(),
                    d.cookedAt() != null ? d.cookedAt() : now, d.keptWarm(), now);
            case "PackagedFood" -> new PackagedFood(
                    itemId, donationId, donor.getUserId(), donor.getOrganizationName(),
                    d.name(), d.quantity(), d.unit(), d.weightKgPerUnit(),
                    d.expiryDate(), d.sealed(), d.brand(), now);
            case "FreshProduce" -> new FreshProduce(
                    itemId, donationId, donor.getUserId(), donor.getOrganizationName(),
                    d.name(), d.quantity(), d.unit(), d.weightKgPerUnit(),
                    d.harvestedAt() != null ? d.harvestedAt() : now, d.refrigerated(), now);
            default -> throw new InvalidDataException("Tipe FoodItem tidak dikenal: " + d.foodType());
        };
    }

    // ------------------------------------------------------------------
    // 4. Pengajuan Permintaan Bantuan Penerima
    // ------------------------------------------------------------------
    public DistributionRequest submitRequest(User actor, String recipientIdOverride,
                                             String preferredFoodType, int requestedQuantity,
                                             int urgencyLevel, String notes)
            throws FoodRescueException {
        requireRole(actor, Role.RECIPIENT, Role.ADMIN);
        Recipient recipient;
        if (actor instanceof Recipient r) {
            recipient = r;
        } else {
            if (recipientIdOverride == null || recipientIdOverride.isBlank()) {
                throw new InvalidDataException("Admin harus memilih Penerima");
            }
            User target = findUserById(recipientIdOverride.trim());
            if (!(target instanceof Recipient r)) {
                throw new InvalidDataException("User '" + recipientIdOverride + "' bukan Penerima");
            }
            recipient = r;
        }

        String reqId = String.format("REQ-%03d", requestSeq++);
        DistributionRequest req = new DistributionRequest(
                reqId,
                recipient.getUserId(),
                recipient.getName(),
                recipient.getRecipientType(),
                preferredFoodType == null || preferredFoodType.isBlank() ? "ANY" : preferredFoodType,
                requestedQuantity,
                urgencyLevel,
                recipient.getBeneficiaryCount(),
                recipient.getDistanceKm(),
                now,
                notes
        );
        requests.add(0, req);
        return req;
    }

    // ------------------------------------------------------------------
    // 5. Perhitungan Skor Prioritas Penerima (PriorityQueue)
    // ------------------------------------------------------------------
    public PriorityQueue<DistributionRequest> buildPriorityQueue() {
        Comparator<DistributionRequest> cmp = (a, b) -> {
            double scoreA = priorityStrategy.calculateScore(a, now);
            double scoreB = priorityStrategy.calculateScore(b, now);
            int scoreCmp = Double.compare(scoreB, scoreA); // descending
            if (scoreCmp != 0) return scoreCmp;
            int timeCmp = a.getRequestedAt().compareTo(b.getRequestedAt());
            if (timeCmp != 0) return timeCmp;
            return a.getRequestId().compareTo(b.getRequestId());
        };
        PriorityQueue<DistributionRequest> pq = new PriorityQueue<>(cmp);
        for (DistributionRequest r : requests) {
            if (r.isOpen()) {
                pq.offer(r);
            }
        }
        return pq;
    }

    public List<PrioritizedRequest> prioritizedRequests() {
        PriorityQueue<DistributionRequest> pq = buildPriorityQueue();
        List<PrioritizedRequest> out = new ArrayList<>();
        while (!pq.isEmpty()) {
            DistributionRequest r = pq.poll();
            PriorityStrategy.ScoreBreakdown breakdown = priorityStrategy.explainScore(r, now);
            out.add(new PrioritizedRequest(r, breakdown.totalScore(), breakdown));
        }
        return out;
    }

    // ------------------------------------------------------------------
    // 6. Pencocokan Donasi dengan Penerima (< 2 detik)
    // ------------------------------------------------------------------
    public MatchingResult matchAndDistribute(User actor) throws FoodRescueException {
        requireRole(actor, Role.ADMIN);
        long startNs = System.nanoTime();

        PriorityQueue<DistributionRequest> pq = buildPriorityQueue();
        List<FoodItem> pool = getDistributableFoodItemsSorted();
        List<Distribution> created = new ArrayList<>();

        while (!pq.isEmpty()) {
            DistributionRequest req = pq.poll();
            int needed = req.getRemainingNeeded();
            if (needed <= 0) continue;

            for (FoodItem item : pool) {
                if (needed <= 0) break;
                if (!item.isDistributable(now)) continue;
                if (!matchesPreference(req.getPreferredFoodType(), item)) continue;

                int alloc = Math.min(needed, item.getRemainingQuantity());
                if (alloc <= 0) continue;

                item.reduceStock(alloc);
                req.recordFulfillment(alloc);
                needed -= alloc;

                double score = priorityStrategy.calculateScore(req, now);
                Distribution dist = new Distribution(
                        String.format("DST-%03d", distributionSeq++),
                        req.getRequestId(),
                        req.getRecipientId(),
                        req.getRecipientName(),
                        item.getDonationId(),
                        item.getItemId(),
                        item.getName(),
                        item.getFoodType(),
                        item.getDonorName(),
                        alloc,
                        round2(alloc * item.getWeightKgPerUnit()),
                        score,
                        priorityStrategy.getName(),
                        now,
                        "Auto-match prioritas (" + priorityStrategy.getName() + ")"
                );
                distributions.add(0, dist);
                created.add(dist);
            }
        }

        long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
        this.lastMatchingDurationMs = elapsedMs;
        return new MatchingResult(created, elapsedMs, priorityStrategy.getName());
    }

    public Distribution manualDistribute(User actor, String requestId, String foodItemId, int quantity)
            throws FoodRescueException {
        requireRole(actor, Role.ADMIN);
        DistributionRequest req = findRequestById(requestId);
        FoodItem item = findFoodItemById(foodItemId);

        if (!req.isOpen()) {
            throw new InvalidDataException("Permintaan " + requestId + " sudah terpenuhi/dibatalkan");
        }
        if (!item.isEligible(now)) {
            String reason = item.getIneligibilityReason(now);
            rejectedRecords.add(0, new RejectedFoodRecord(
                    String.format("REJ-%03d", rejectedSeq++),
                    item.getName(), item.getFoodType(), item.getDonorName(),
                    item.getRemainingQuantity(), reason, now));
            throw new ExpiredFoodException(item.getName(), item.getFoodType(), reason);
        }
        if (quantity <= 0) {
            throw new InvalidDataException("Jumlah penyaluran harus > 0");
        }
        if (quantity > item.getRemainingQuantity()) {
            throw new InsufficientStockException(item.getItemId(), quantity, item.getRemainingQuantity());
        }
        if (quantity > req.getRemainingNeeded()) {
            throw new InvalidDataException("Jumlah melebihi sisa kebutuhan permintaan (" + req.getRemainingNeeded() + ")");
        }

        item.reduceStock(quantity);
        req.recordFulfillment(quantity);
        double score = priorityStrategy.calculateScore(req, now);
        Distribution dist = new Distribution(
                String.format("DST-%03d", distributionSeq++),
                req.getRequestId(),
                req.getRecipientId(),
                req.getRecipientName(),
                item.getDonationId(),
                item.getItemId(),
                item.getName(),
                item.getFoodType(),
                item.getDonorName(),
                quantity,
                round2(quantity * item.getWeightKgPerUnit()),
                score,
                priorityStrategy.getName(),
                now,
                "Penyaluran langsung oleh Admin"
        );
        distributions.add(0, dist);
        return dist;
    }

    private boolean matchesPreference(String preferred, FoodItem item) {
        if (preferred == null || preferred.isBlank() || "ANY".equalsIgnoreCase(preferred)) {
            return true;
        }
        return preferred.equalsIgnoreCase(item.getFoodType());
    }

    private List<FoodItem> getDistributableFoodItemsSorted() {
        List<FoodItem> list = new ArrayList<>();
        for (FoodItem item : foodItemsById.values()) {
            if (item.isDistributable(now)) {
                list.add(item);
            }
        }
        // Prioritaskan item dengan sisa umur simpan paling singkat agar terselamatkan lebih dulu
        list.sort(Comparator.comparingLong((FoodItem f) -> f.getRemainingMinutes(now))
                .thenComparing(FoodItem::getItemId));
        return list;
    }

    // ------------------------------------------------------------------
    // 7 & 8. Penugasan Relawan & Pemantauan Status Distribusi
    // ------------------------------------------------------------------
    public Distribution assignVolunteer(User actor, String distributionId, String volunteerId)
            throws FoodRescueException {
        requireRole(actor, Role.ADMIN);
        Distribution dist = findDistributionById(distributionId);
        User target = findUserById(volunteerId);
        if (!(target instanceof Volunteer vol)) {
            throw new InvalidDataException("User '" + volunteerId + "' bukan Relawan/Kurir");
        }
        if (!vol.isAvailable()) {
            throw new InvalidDataException("Relawan " + vol.getName() + " sedang bertugas mengantar pesanan lain");
        }
        if (dist.getVolunteerId() != null && !dist.getVolunteerId().equals(vol.getUserId())) {
            User prev = usersById.get(dist.getVolunteerId());
            if (prev instanceof Volunteer prevVol) {
                prevVol.setAvailable(true);
            }
        }
        dist.assignVolunteer(vol, now);
        vol.setAvailable(false);
        return dist;
    }

    public Distribution updateDistributionStatus(User actor, String distributionId, DistributionStatus nextStatus)
            throws FoodRescueException {
        requireRole(actor, Role.ADMIN, Role.VOLUNTEER);
        Distribution dist = findDistributionById(distributionId);
        if (actor.getRole() == Role.VOLUNTEER) {
            if (dist.getVolunteerId() == null || !dist.getVolunteerId().equals(actor.getUserId())) {
                throw new UnauthorizedException("Kurir hanya dapat memperbarui tugas pengantaran miliknya sendiri");
            }
        }
        if (nextStatus == DistributionStatus.IN_TRANSIT && dist.getVolunteerId() == null) {
            throw new InvalidDataException("Relawan pengantar harus ditugaskan sebelum status IN_TRANSIT");
        }
        dist.updateStatus(nextStatus, now);
        if ((nextStatus == DistributionStatus.DELIVERED || nextStatus == DistributionStatus.CANCELLED)
                && dist.getVolunteerId() != null) {
            User u = usersById.get(dist.getVolunteerId());
            if (u instanceof Volunteer vol) {
                vol.setAvailable(true);
                if (nextStatus == DistributionStatus.DELIVERED) {
                    vol.incrementCompletedDeliveries();
                }
            }
        }
        return dist;
    }

    // ------------------------------------------------------------------
    // 9. Laporan Riwayat & Statistik Makanan Terselamatkan
    // ------------------------------------------------------------------
    public RescueStats getRescueStats() {
        int eligible = 0;
        int ineligible = 0;
        int availablePortions = 0;
        for (FoodItem item : foodItemsById.values()) {
            if (item.isEligible(now)) {
                eligible++;
                availablePortions += item.getRemainingQuantity();
            } else {
                ineligible++;
            }
        }

        int rescuedPortions = 0;
        double rescuedKg = 0.0;
        int pendingDist = 0;
        int inProgressDist = 0;
        int deliveredDist = 0;
        Set<String> helpedRecipients = new HashSet<>();

        for (Distribution d : distributions) {
            if (d.getStatus() != DistributionStatus.CANCELLED) {
                rescuedPortions += d.getQuantity();
                rescuedKg += d.getTotalWeightKg();
                helpedRecipients.add(d.getRecipientId());
            }
            switch (d.getStatus()) {
                case PENDING -> pendingDist++;
                case ASSIGNED, IN_TRANSIT -> inProgressDist++;
                case DELIVERED -> deliveredDist++;
                case CANCELLED -> { }
            }
        }

        int openReq = 0;
        int fulfilledReq = 0;
        for (DistributionRequest r : requests) {
            if (r.isOpen()) openReq++;
            else if (r.getStatus() == RequestStatus.FULFILLED) fulfilledReq++;
        }

        int availableVolunteers = 0;
        for (User u : users) {
            if (u instanceof Volunteer v && v.isAvailable()) {
                availableVolunteers++;
            }
        }

        return new RescueStats(
                donations.size(),
                foodItemsById.size(),
                eligible,
                ineligible,
                rejectedRecords.size(),
                availablePortions,
                rescuedPortions,
                round2(rescuedKg),
                openReq,
                fulfilledReq,
                distributions.size(),
                pendingDist,
                inProgressDist,
                deliveredDist,
                helpedRecipients.size(),
                availableVolunteers,
                lastMatchingDurationMs
        );
    }

    // ------------------------------------------------------------------
    // Lookup & Collections Accessors
    // ------------------------------------------------------------------
    public FoodItem findFoodItemById(String itemId) throws EntityNotFoundException {
        FoodItem item = foodItemsById.get(itemId);
        if (item == null) throw new EntityNotFoundException("FoodItem", itemId);
        return item;
    }

    public DistributionRequest findRequestById(String requestId) throws EntityNotFoundException {
        for (DistributionRequest r : requests) {
            if (r.getRequestId().equals(requestId)) return r;
        }
        throw new EntityNotFoundException("DistributionRequest", requestId);
    }

    public Distribution findDistributionById(String distributionId) throws EntityNotFoundException {
        for (Distribution d : distributions) {
            if (d.getDistributionId().equals(distributionId)) return d;
        }
        throw new EntityNotFoundException("Distribution", distributionId);
    }

    public List<User> getUsers() { return List.copyOf(users); }
    public List<Donor> getDonors() {
        List<Donor> out = new ArrayList<>();
        for (User u : users) if (u instanceof Donor d) out.add(d);
        return out;
    }
    public List<Recipient> getRecipients() {
        List<Recipient> out = new ArrayList<>();
        for (User u : users) if (u instanceof Recipient r) out.add(r);
        return out;
    }
    public List<Volunteer> getVolunteers() {
        List<Volunteer> out = new ArrayList<>();
        for (User u : users) if (u instanceof Volunteer v) out.add(v);
        return out;
    }
    public List<Donation> getDonations() { return List.copyOf(donations); }
    public List<FoodItem> getAllFoodItems() {
        List<FoodItem> list = new ArrayList<>(foodItemsById.values());
        list.sort(Comparator.comparing(FoodItem::getItemId));
        return list;
    }
    public List<DistributionRequest> getRequests() { return List.copyOf(requests); }
    public List<Distribution> getDistributions() { return List.copyOf(distributions); }
    public List<RejectedFoodRecord> getRejectedRecords() { return List.copyOf(rejectedRecords); }

    public int getUserSeq() { return userSeq; }
    public int getDonationSeq() { return donationSeq; }
    public int getItemSeq() { return itemSeq; }
    public int getRequestSeq() { return requestSeq; }
    public int getDistributionSeq() { return distributionSeq; }
    public int getRejectedSeq() { return rejectedSeq; }
    public long getLastMatchingDurationMs() { return lastMatchingDurationMs; }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
