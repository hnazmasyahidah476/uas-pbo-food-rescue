package foodrescue.storage;

import foodrescue.app.DemoData;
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
import foodrescue.model.Role;
import foodrescue.model.User;
import foodrescue.model.Volunteer;
import foodrescue.service.DistributionService;
import foodrescue.util.JsonUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementasi DataRepository dengan fallback In-Memory + persistensi permanen ke file JSON lokal
 * apabila MySQL JDBC belum terpasang/aktif.
 */
public class InMemoryDataRepository implements DataRepository {
    private final String statusMessage;
    private final Path snapshotPath;
    private DistributionService activeService;

    public InMemoryDataRepository() {
        this("Mode In-Memory (tanpa file snapshot)", null);
    }

    public InMemoryDataRepository(String statusMessage) {
        this(statusMessage, Path.of("data", "foodrescue_store.json"));
    }

    public InMemoryDataRepository(String statusMessage, Path snapshotPath) {
        this.statusMessage = statusMessage;
        this.snapshotPath = snapshotPath;
    }

    @Override
    public boolean isDatabaseConnected() {
        return false;
    }

    @Override
    public String getStorageMode() {
        return snapshotPath != null ? "Local JSON Persistence (Fallback)" : "In-Memory";
    }

    @Override
    public String getStatusMessage() {
        return statusMessage;
    }

    @Override
    public DistributionService loadOrSeed(LocalDateTime defaultNow) {
        if (snapshotPath != null && Files.isRegularFile(snapshotPath)) {
            try {
                DistributionService loaded = readSnapshot(snapshotPath);
                this.activeService = loaded;
                return loaded;
            } catch (Exception ignored) {
                // Jika file korup, jatuh kembali ke DemoData baru
            }
        }
        DistributionService seeded = DemoData.load(defaultNow);
        this.activeService = seeded;
        persistSnapshot();
        return seeded;
    }

    @Override public void saveUser(User user) { persistSnapshot(); }
    @Override public void saveDonation(Donation donation) { persistSnapshot(); }
    @Override public void updateFoodItem(FoodItem item) { persistSnapshot(); }
    @Override public void saveRequest(DistributionRequest request) { persistSnapshot(); }
    @Override public void updateRequest(DistributionRequest request) { persistSnapshot(); }
    @Override public void saveDistribution(Distribution dist) { persistSnapshot(); }
    @Override public void updateDistribution(Distribution dist) { persistSnapshot(); }
    @Override public void updateVolunteer(Volunteer volunteer) { persistSnapshot(); }
    @Override public void saveRejectedRecord(RejectedFoodRecord record) { persistSnapshot(); }

    @Override
    public void saveAppState(DistributionService service) {
        this.activeService = service;
        persistSnapshot();
    }

    @Override
    public DistributionService resetToDemo(LocalDateTime defaultNow) {
        DistributionService seeded = DemoData.load(defaultNow);
        this.activeService = seeded;
        persistSnapshot();
        return seeded;
    }

    private void persistSnapshot() {
        if (snapshotPath == null || activeService == null) {
            return;
        }
        try {
            if (snapshotPath.getParent() != null) {
                Files.createDirectories(snapshotPath.getParent());
            }
            String json = JsonUtil.prettyPrint(serializeService(activeService));
            Files.writeString(snapshotPath, json, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private static Map<String, Object> serializeService(DistributionService svc) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("now", svc.getNow().toString());
        root.put("strategy", svc.getPriorityStrategy().getCode());
        root.put("userSeq", svc.getUserSeq());
        root.put("donationSeq", svc.getDonationSeq());
        root.put("itemSeq", svc.getItemSeq());
        root.put("requestSeq", svc.getRequestSeq());
        root.put("distributionSeq", svc.getDistributionSeq());
        root.put("rejectedSeq", svc.getRejectedSeq());

        List<Map<String, Object>> usersList = new ArrayList<>();
        for (User u : svc.getUsers()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getUserId());
            m.put("role", u.getRole().name());
            m.put("name", u.getName());
            m.put("email", u.getEmail());
            m.put("passwordHash", u.getPasswordHash());
            m.put("phone", u.getPhone());
            m.put("address", u.getAddress());
            m.put("createdAt", u.getCreatedAt().toString());
            if (u instanceof Admin a) {
                m.put("department", a.getDepartment());
            } else if (u instanceof Donor d) {
                m.put("donorType", d.getDonorType().name());
                m.put("organizationName", d.getOrganizationName());
                m.put("distanceKm", d.getDistanceKm());
            } else if (u instanceof Recipient r) {
                m.put("recipientType", r.getRecipientType().name());
                m.put("beneficiaryCount", r.getBeneficiaryCount());
                m.put("distanceKm", r.getDistanceKm());
            } else if (u instanceof Volunteer v) {
                m.put("vehicleType", v.getVehicleType());
                m.put("maxCapacityPortions", v.getMaxCapacityPortions());
                m.put("available", v.isAvailable());
                m.put("completedDeliveries", v.getCompletedDeliveries());
            }
            usersList.add(m);
        }
        root.put("users", usersList);

        List<Map<String, Object>> donationsList = new ArrayList<>();
        for (Donation don : svc.getDonations()) {
            Map<String, Object> dm = new LinkedHashMap<>();
            dm.put("donationId", don.getDonationId());
            dm.put("donorId", don.getDonorId());
            dm.put("donorName", don.getDonorName());
            dm.put("donorType", don.getDonorType().name());
            dm.put("createdAt", don.getCreatedAt().toString());
            dm.put("notes", don.getNotes());
            List<Map<String, Object>> itemsList = new ArrayList<>();
            for (FoodItem fi : don.getItems()) {
                Map<String, Object> im = new LinkedHashMap<>();
                im.put("itemId", fi.getItemId());
                im.put("foodType", fi.getFoodType());
                im.put("name", fi.getName());
                im.put("initialQuantity", fi.getInitialQuantity());
                im.put("remainingQuantity", fi.getRemainingQuantity());
                im.put("unit", fi.getUnit());
                im.put("weightKgPerUnit", fi.getWeightKgPerUnit());
                im.put("createdAt", fi.getCreatedAt().toString());
                if (fi instanceof CookedFood cf) {
                    im.put("cookedAt", cf.getCookedAt().toString());
                    im.put("keptWarm", cf.isKeptWarm());
                } else if (fi instanceof PackagedFood pf) {
                    im.put("expiryDate", pf.getExpiryDate().toString());
                    im.put("sealed", pf.isSealed());
                    im.put("brand", pf.getBrand());
                } else if (fi instanceof FreshProduce fp) {
                    im.put("harvestedAt", fp.getHarvestedAt().toString());
                    im.put("refrigerated", fp.isRefrigerated());
                }
                itemsList.add(im);
            }
            dm.put("items", itemsList);
            donationsList.add(dm);
        }
        root.put("donations", donationsList);

        List<Map<String, Object>> reqList = new ArrayList<>();
        for (DistributionRequest r : svc.getRequests()) {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("requestId", r.getRequestId());
            rm.put("recipientId", r.getRecipientId());
            rm.put("recipientName", r.getRecipientName());
            rm.put("recipientType", r.getRecipientType().name());
            rm.put("preferredFoodType", r.getPreferredFoodType());
            rm.put("requestedQuantity", r.getRequestedQuantity());
            rm.put("fulfilledQuantity", r.getFulfilledQuantity());
            rm.put("urgencyLevel", r.getUrgencyLevel());
            rm.put("beneficiaryCount", r.getBeneficiaryCount());
            rm.put("distanceKm", r.getDistanceKm());
            rm.put("requestedAt", r.getRequestedAt().toString());
            rm.put("status", r.getStatus().name());
            rm.put("notes", r.getNotes());
            reqList.add(rm);
        }
        root.put("requests", reqList);

        List<Map<String, Object>> distList = new ArrayList<>();
        for (Distribution d : svc.getDistributions()) {
            Map<String, Object> dm = new LinkedHashMap<>();
            dm.put("distributionId", d.getDistributionId());
            dm.put("requestId", d.getRequestId());
            dm.put("recipientId", d.getRecipientId());
            dm.put("recipientName", d.getRecipientName());
            dm.put("donationId", d.getDonationId());
            dm.put("foodItemId", d.getFoodItemId());
            dm.put("foodItemName", d.getFoodItemName());
            dm.put("foodType", d.getFoodType());
            dm.put("donorName", d.getDonorName());
            dm.put("quantity", d.getQuantity());
            dm.put("totalWeightKg", d.getTotalWeightKg());
            dm.put("priorityScore", d.getPriorityScore());
            dm.put("strategyUsed", d.getStrategyUsed());
            dm.put("volunteerId", d.getVolunteerId());
            dm.put("volunteerName", d.getVolunteerName());
            dm.put("status", d.getStatus().name());
            dm.put("createdAt", d.getCreatedAt().toString());
            dm.put("assignedAt", d.getAssignedAt() == null ? null : d.getAssignedAt().toString());
            dm.put("deliveredAt", d.getDeliveredAt() == null ? null : d.getDeliveredAt().toString());
            dm.put("notes", d.getNotes());
            distList.add(dm);
        }
        root.put("distributions", distList);

        List<Map<String, Object>> rejList = new ArrayList<>();
        for (RejectedFoodRecord rr : svc.getRejectedRecords()) {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("recordId", rr.recordId());
            rm.put("itemName", rr.itemName());
            rm.put("foodType", rr.foodType());
            rm.put("donorName", rr.donorName());
            rm.put("quantity", rr.quantity());
            rm.put("reason", rr.reason());
            rm.put("rejectedAt", rr.rejectedAt().toString());
            rejList.add(rm);
        }
        root.put("rejectedRecords", rejList);
        return root;
    }

    @SuppressWarnings("unchecked")
    private static DistributionService readSnapshot(Path path) throws IOException {
        String raw = Files.readString(path, StandardCharsets.UTF_8);
        Map<String, Object> root = JsonUtil.parseObject(raw);
        LocalDateTime now = LocalDateTime.parse(JsonUtil.getString(root, "now"));
        DistributionService svc = new DistributionService(now);
        String strategy = JsonUtil.getString(root, "strategy");
        if (strategy != null) {
            svc.setPriorityStrategyByCode(strategy);
        }

        List<Object> users = (List<Object>) root.getOrDefault("users", List.of());
        for (Object obj : users) {
            Map<String, Object> m = (Map<String, Object>) obj;
            Role role = Role.valueOf(JsonUtil.getString(m, "role"));
            String id = JsonUtil.getString(m, "userId");
            String name = JsonUtil.getString(m, "name");
            String email = JsonUtil.getString(m, "email");
            String hash = JsonUtil.getString(m, "passwordHash");
            String phone = JsonUtil.getString(m, "phone");
            String addr = JsonUtil.getString(m, "address");
            LocalDateTime cat = LocalDateTime.parse(JsonUtil.getString(m, "createdAt"));
            User u = switch (role) {
                case ADMIN -> new Admin(id, name, email, hash, phone, addr, JsonUtil.getString(m, "department"), cat);
                case DONOR -> new Donor(id, name, email, hash, phone, addr,
                        DonorType.valueOf(JsonUtil.getString(m, "donorType")),
                        JsonUtil.getString(m, "organizationName"),
                        JsonUtil.getDouble(m, "distanceKm", 2.0), cat);
                case RECIPIENT -> new Recipient(id, name, email, hash, phone, addr,
                        RecipientType.valueOf(JsonUtil.getString(m, "recipientType")),
                        JsonUtil.getInt(m, "beneficiaryCount", 10),
                        JsonUtil.getDouble(m, "distanceKm", 2.0), cat);
                case VOLUNTEER -> new Volunteer(id, name, email, hash, phone, addr,
                        JsonUtil.getString(m, "vehicleType"),
                        JsonUtil.getInt(m, "maxCapacityPortions", 50),
                        JsonUtil.getBoolean(m, "available", true),
                        JsonUtil.getInt(m, "completedDeliveries", 0), cat);
            };
            svc.addLoadedUser(u);
        }

        List<Object> donations = (List<Object>) root.getOrDefault("donations", List.of());
        for (Object obj : donations) {
            Map<String, Object> dm = (Map<String, Object>) obj;
            String donId = JsonUtil.getString(dm, "donationId");
            String donorId = JsonUtil.getString(dm, "donorId");
            String donorName = JsonUtil.getString(dm, "donorName");
            Donation don = new Donation(
                    donId, donorId, donorName,
                    DonorType.valueOf(JsonUtil.getString(dm, "donorType")),
                    LocalDateTime.parse(JsonUtil.getString(dm, "createdAt")),
                    JsonUtil.getString(dm, "notes")
            );
            List<Object> items = (List<Object>) dm.getOrDefault("items", List.of());
            for (Object iobj : items) {
                Map<String, Object> im = (Map<String, Object>) iobj;
                String itemId = JsonUtil.getString(im, "itemId");
                String foodType = JsonUtil.getString(im, "foodType");
                String name = JsonUtil.getString(im, "name");
                int initQ = JsonUtil.getInt(im, "initialQuantity", 1);
                int remQ = JsonUtil.getInt(im, "remainingQuantity", 0);
                String unit = JsonUtil.getString(im, "unit");
                double weight = JsonUtil.getDouble(im, "weightKgPerUnit", 0.5);
                LocalDateTime cat = LocalDateTime.parse(JsonUtil.getString(im, "createdAt"));
                FoodItem item = switch (foodType) {
                    case "CookedFood" -> new CookedFood(itemId, donId, donorId, donorName, name,
                            initQ, remQ, unit, weight,
                            LocalDateTime.parse(JsonUtil.getString(im, "cookedAt")),
                            JsonUtil.getBoolean(im, "keptWarm", true), cat);
                    case "PackagedFood" -> new PackagedFood(itemId, donId, donorId, donorName, name,
                            initQ, remQ, unit, weight,
                            LocalDate.parse(JsonUtil.getString(im, "expiryDate")),
                            JsonUtil.getBoolean(im, "sealed", true),
                            JsonUtil.getString(im, "brand"), cat);
                    case "FreshProduce" -> new FreshProduce(itemId, donId, donorId, donorName, name,
                            initQ, remQ, unit, weight,
                            LocalDateTime.parse(JsonUtil.getString(im, "harvestedAt")),
                            JsonUtil.getBoolean(im, "refrigerated", true), cat);
                    default -> throw new IllegalStateException("Tipe FoodItem tidak dikenal: " + foodType);
                };
                don.addItem(item);
            }
            svc.addLoadedDonation(don);
        }

        List<Object> reqs = (List<Object>) root.getOrDefault("requests", List.of());
        for (Object obj : reqs) {
            Map<String, Object> rm = (Map<String, Object>) obj;
            svc.addLoadedRequest(new DistributionRequest(
                    JsonUtil.getString(rm, "requestId"),
                    JsonUtil.getString(rm, "recipientId"),
                    JsonUtil.getString(rm, "recipientName"),
                    RecipientType.valueOf(JsonUtil.getString(rm, "recipientType")),
                    JsonUtil.getString(rm, "preferredFoodType"),
                    JsonUtil.getInt(rm, "requestedQuantity", 1),
                    JsonUtil.getInt(rm, "fulfilledQuantity", 0),
                    JsonUtil.getInt(rm, "urgencyLevel", 5),
                    JsonUtil.getInt(rm, "beneficiaryCount", 10),
                    JsonUtil.getDouble(rm, "distanceKm", 2.0),
                    LocalDateTime.parse(JsonUtil.getString(rm, "requestedAt")),
                    RequestStatus.valueOf(JsonUtil.getString(rm, "status")),
                    JsonUtil.getString(rm, "notes")
            ));
        }

        List<Object> dists = (List<Object>) root.getOrDefault("distributions", List.of());
        for (Object obj : dists) {
            Map<String, Object> dm = (Map<String, Object>) obj;
            String assignedStr = JsonUtil.getString(dm, "assignedAt");
            String deliveredStr = JsonUtil.getString(dm, "deliveredAt");
            svc.addLoadedDistribution(new Distribution(
                    JsonUtil.getString(dm, "distributionId"),
                    JsonUtil.getString(dm, "requestId"),
                    JsonUtil.getString(dm, "recipientId"),
                    JsonUtil.getString(dm, "recipientName"),
                    JsonUtil.getString(dm, "donationId"),
                    JsonUtil.getString(dm, "foodItemId"),
                    JsonUtil.getString(dm, "foodItemName"),
                    JsonUtil.getString(dm, "foodType"),
                    JsonUtil.getString(dm, "donorName"),
                    JsonUtil.getInt(dm, "quantity", 1),
                    JsonUtil.getDouble(dm, "totalWeightKg", 0.5),
                    JsonUtil.getDouble(dm, "priorityScore", 0.0),
                    JsonUtil.getString(dm, "strategyUsed"),
                    JsonUtil.getString(dm, "volunteerId"),
                    JsonUtil.getString(dm, "volunteerName"),
                    DistributionStatus.valueOf(JsonUtil.getString(dm, "status")),
                    LocalDateTime.parse(JsonUtil.getString(dm, "createdAt")),
                    assignedStr == null ? null : LocalDateTime.parse(assignedStr),
                    deliveredStr == null ? null : LocalDateTime.parse(deliveredStr),
                    JsonUtil.getString(dm, "notes")
            ));
        }

        List<Object> rejs = (List<Object>) root.getOrDefault("rejectedRecords", List.of());
        for (Object obj : rejs) {
            Map<String, Object> rm = (Map<String, Object>) obj;
            svc.addLoadedRejectedRecord(new RejectedFoodRecord(
                    JsonUtil.getString(rm, "recordId"),
                    JsonUtil.getString(rm, "itemName"),
                    JsonUtil.getString(rm, "foodType"),
                    JsonUtil.getString(rm, "donorName"),
                    JsonUtil.getInt(rm, "quantity", 1),
                    JsonUtil.getString(rm, "reason"),
                    LocalDateTime.parse(JsonUtil.getString(rm, "rejectedAt"))
            ));
        }

        svc.setSequences(
                JsonUtil.getInt(root, "userSeq", 11),
                JsonUtil.getInt(root, "donationSeq", 5),
                JsonUtil.getInt(root, "itemSeq", 10),
                JsonUtil.getInt(root, "requestSeq", 6),
                JsonUtil.getInt(root, "distributionSeq", 3),
                JsonUtil.getInt(root, "rejectedSeq", 2)
        );
        return svc;
    }
}
