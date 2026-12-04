package foodrescue.web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import foodrescue.app.DemoData;
import foodrescue.exception.EntityNotFoundException;
import foodrescue.exception.ExpiredFoodException;
import foodrescue.exception.FoodRescueException;
import foodrescue.exception.InsufficientStockException;
import foodrescue.exception.InvalidDataException;
import foodrescue.exception.UnauthorizedException;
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
import foodrescue.model.RescueStats;
import foodrescue.model.Role;
import foodrescue.model.User;
import foodrescue.model.Volunteer;
import foodrescue.service.DistributionService;
import foodrescue.storage.DataRepository;
import foodrescue.storage.DataRepositoryFactory;
import foodrescue.util.JsonUtil;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Embedded Java HTTP Web Server (pure JDK HttpServer) untuk Smart Food Rescue & Distribution System.
 */
public class FoodRescueWebServer {
    private static final DateTimeFormatter ID_DATETIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"));

    private final LocalDateTime initialNow;
    private final Object lock = new Object();
    private final HttpServer server;
    private final ExecutorService executor;
    private final DataRepository repository;
    private DistributionService service;
    private final HashMap<String, String> sessions = new HashMap<>();

    public FoodRescueWebServer(int port) throws IOException {
        this(port, DemoData.DEFAULT_NOW);
    }

    public FoodRescueWebServer(int port, LocalDateTime startNow) throws IOException {
        this(port, startNow, DataRepositoryFactory.createDefault());
    }

    public FoodRescueWebServer(int port, LocalDateTime startNow, DataRepository repository) throws IOException {
        this.initialNow = startNow;
        this.repository = repository;
        this.service = repository.loadOrSeed(startNow);
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        this.executor = Executors.newFixedThreadPool(4);
        this.server.setExecutor(this.executor);
        registerRoutes();
    }

    public DataRepository getRepository() { return repository; }
    public void start() { server.start(); }
    public void stop() {
        server.stop(0);
        executor.shutdownNow();
    }
    public int getPort() { return server.getAddress().getPort(); }

    private void registerRoutes() {
        server.createContext("/", this::handleIndex);
        server.createContext("/api/state", ex -> handleApi(ex, "GET", (actor, body) -> buildStateMap(actor)));
        server.createContext("/api/auth/login", ex -> handleApi(ex, "POST", (actor, body) -> handleLogin(body)));
        server.createContext("/api/auth/register", ex -> handleApi(ex, "POST", (actor, body) -> handleRegister(body)));
        server.createContext("/api/auth/logout", ex -> handleApi(ex, "POST", (actor, body) -> handleLogout(ex)));
        server.createContext("/api/donations", ex -> handleApi(ex, "POST", this::handleRecordDonation));
        server.createContext("/api/requests", ex -> handleApi(ex, "POST", this::handleSubmitRequest));
        server.createContext("/api/strategy", ex -> handleApi(ex, "POST", this::handleStrategy));
        server.createContext("/api/match", ex -> handleApi(ex, "POST", this::handleMatch));
        server.createContext("/api/distribute-manual", ex -> handleApi(ex, "POST", this::handleManualDistribute));
        server.createContext("/api/assign-volunteer", ex -> handleApi(ex, "POST", this::handleAssignVolunteer));
        server.createContext("/api/distributions/status", ex -> handleApi(ex, "POST", this::handleUpdateStatus));
        server.createContext("/api/advance-time", ex -> handleApi(ex, "POST", this::handleAdvanceTime));
        server.createContext("/api/demo-exception", ex -> handleApi(ex, "POST", this::handleDemoException));
        server.createContext("/api/reset", ex -> handleApi(ex, "POST", this::handleReset));
        server.createContext("/api/export", this::handleExport);
    }

    @FunctionalInterface
    private interface ApiAction {
        Object execute(User actor, Map<String, Object> body) throws FoodRescueException;
    }

    private void handleIndex(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, Map.of("exception", "MethodNotAllowed", "message", "Gunakan metode GET"));
            return;
        }
        String path = ex.getRequestURI().getPath();
        if (!"/".equals(path) && !"/index.html".equals(path)) {
            sendText(ex, 404, "text/plain; charset=utf-8", "404 Not Found");
            return;
        }
        byte[] html = loadIndexHtml();
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", "text/html; charset=utf-8");
        h.set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, html.length);
        ex.getResponseBody().write(html);
        ex.close();
    }

    private byte[] loadIndexHtml() throws IOException {
        Path[] candidates = {
                Path.of("web", "index.html"),
                Path.of("SmartFoodRescue", "web", "index.html")
        };
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return Files.readAllBytes(p);
            }
        }
        try (InputStream is = FoodRescueWebServer.class.getResourceAsStream("/web/index.html")) {
            if (is != null) {
                return is.readAllBytes();
            }
        }
        throw new IOException("File web/index.html tidak ditemukan.");
    }

    private void handleApi(HttpExchange ex, String expectedMethod, ApiAction action) throws IOException {
        try {
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.getResponseHeaders().set("Allow", expectedMethod + ", OPTIONS");
                ex.sendResponseHeaders(204, -1);
                ex.close();
                return;
            }
            if (!expectedMethod.equalsIgnoreCase(ex.getRequestMethod())) {
                sendJson(ex, 405, Map.of("exception", "MethodNotAllowed",
                        "message", "Metode tidak diizinkan. Gunakan " + expectedMethod));
                return;
            }
            String rawBody = readRequestBody(ex);
            Map<String, Object> body = "POST".equalsIgnoreCase(expectedMethod)
                    ? JsonUtil.parseObject(rawBody)
                    : Map.of();

            Object result;
            synchronized (lock) {
                User actor = resolveActor(ex);
                result = action.execute(actor, body);
            }
            sendJson(ex, 200, result);
        } catch (UnauthorizedException e) {
            int code = e.getMessage() != null && e.getMessage().toLowerCase(Locale.ROOT).contains("login") ? 401 : 403;
            sendJson(ex, code, Map.of("exception", e.getClass().getSimpleName(), "message", e.getMessage()));
        } catch (ExpiredFoodException | InsufficientStockException e) {
            sendJson(ex, 409, Map.of("exception", e.getClass().getSimpleName(), "message", e.getMessage()));
        } catch (EntityNotFoundException e) {
            sendJson(ex, 404, Map.of("exception", e.getClass().getSimpleName(), "message", e.getMessage()));
        } catch (InvalidDataException | IllegalArgumentException e) {
            sendJson(ex, 400, Map.of("exception", e.getClass().getSimpleName(), "message", e.getMessage()));
        } catch (FoodRescueException e) {
            sendJson(ex, 400, Map.of("exception", e.getClass().getSimpleName(), "message", e.getMessage()));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("exception", e.getClass().getSimpleName(),
                    "message", e.getMessage() != null ? e.getMessage() : "Kesalahan internal server"));
        }
    }

    private User resolveActor(HttpExchange ex) {
        String token = ex.getRequestHeaders().getFirst("X-Auth-Token");
        if (token == null || token.isBlank()) {
            String auth = ex.getRequestHeaders().getFirst("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                token = auth.substring(7).trim();
            }
        }
        if (token == null || token.isBlank()) return null;
        String userId = sessions.get(token.trim());
        if (userId == null) return null;
        try {
            return service.findUserById(userId);
        } catch (EntityNotFoundException e) {
            return null;
        }
    }

    private Object handleLogin(Map<String, Object> body) throws UnauthorizedException {
        String email = JsonUtil.getString(body, "email");
        String password = JsonUtil.getString(body, "password");
        User user = service.authenticate(email, password);
        String token = UUID.randomUUID().toString();
        sessions.put(token, user.getUserId());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("token", token);
        out.put("user", userToMap(user));
        out.put("state", buildStateMap(user));
        return out;
    }

    private Object handleRegister(Map<String, Object> body) {
        String roleStr = JsonUtil.getString(body, "role");
        Role role = roleStr == null || roleStr.isBlank()
                ? Role.RECIPIENT
                : Role.valueOf(roleStr.trim().toUpperCase(Locale.ROOT));

        String name = JsonUtil.getString(body, "name");
        String email = JsonUtil.getString(body, "email");
        String password = JsonUtil.getString(body, "password");
        String phone = JsonUtil.getString(body, "phone");
        String address = JsonUtil.getString(body, "address");
        String donorTypeStr = JsonUtil.getString(body, "donorType");
        DonorType donorType = donorTypeStr == null || donorTypeStr.isBlank()
                ? DonorType.RESTAURANT : DonorType.valueOf(donorTypeStr.trim().toUpperCase(Locale.ROOT));
        String orgName = JsonUtil.getString(body, "organizationName");
        String recTypeStr = JsonUtil.getString(body, "recipientType");
        RecipientType recType = recTypeStr == null || recTypeStr.isBlank()
                ? RecipientType.COMMUNITY : RecipientType.valueOf(recTypeStr.trim().toUpperCase(Locale.ROOT));
        int beneficiaryCount = JsonUtil.getInt(body, "beneficiaryCount", 15);
        double distanceKm = JsonUtil.getDouble(body, "distanceKm", 2.5);
        String vehicleType = JsonUtil.getString(body, "vehicleType");
        int maxCap = JsonUtil.getInt(body, "maxCapacityPortions", 60);

        User created = service.registerUser(role, name, email, password, phone, address,
                donorType, orgName, recType, beneficiaryCount, distanceKm, vehicleType, maxCap);
        repository.saveUser(created);
        repository.saveAppState(service);

        String token = UUID.randomUUID().toString();
        sessions.put(token, created.getUserId());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("token", token);
        out.put("user", userToMap(created));
        out.put("state", buildStateMap(created));
        return out;
    }

    private Object handleLogout(HttpExchange ex) {
        String token = ex.getRequestHeaders().getFirst("X-Auth-Token");
        if (token != null) sessions.remove(token.trim());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("message", "Logout berhasil");
        out.put("state", buildStateMap(null));
        return out;
    }

    @SuppressWarnings("unchecked")
    private Object handleRecordDonation(User actor, Map<String, Object> body) throws FoodRescueException {
        String donorIdOverride = JsonUtil.getString(body, "donorId");
        String notes = JsonUtil.getString(body, "notes");
        List<DistributionService.FoodItemDraft> drafts = new ArrayList<>();

        Object rawItems = body.get("items");
        if (rawItems instanceof List<?> list && !list.isEmpty()) {
            for (Object obj : list) {
                if (obj instanceof Map<?, ?> m) {
                    drafts.add(parseFoodDraft((Map<String, Object>) m));
                }
            }
        } else {
            drafts.add(parseFoodDraft(body));
        }

        try {
            Donation donation = service.recordDonation(actor, donorIdOverride, drafts, notes);
            repository.saveDonation(donation);
            repository.saveAppState(service);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("donation", donationToMap(donation));
            out.put("state", buildStateMap(actor));
            return out;
        } catch (ExpiredFoodException e) {
            if (!service.getRejectedRecords().isEmpty()) {
                repository.saveRejectedRecord(service.getRejectedRecords().get(0));
            }
            repository.saveAppState(service);
            throw e;
        }
    }

    private DistributionService.FoodItemDraft parseFoodDraft(Map<String, Object> m) {
        String foodType = JsonUtil.getString(m, "foodType");
        String name = JsonUtil.getString(m, "name");
        int quantity = JsonUtil.getInt(m, "quantity", 0);
        String unit = JsonUtil.getString(m, "unit");
        double weightKg = JsonUtil.getDouble(m, "weightKgPerUnit", 0.5);

        LocalDateTime now = service.getNow();
        LocalDateTime cookedAt = now;
        if (m.containsKey("hoursSinceCooked")) {
            double h = JsonUtil.getDouble(m, "hoursSinceCooked", 0);
            cookedAt = now.minusMinutes(Math.round(h * 60.0));
        } else if (JsonUtil.getString(m, "cookedAt") != null) {
            cookedAt = LocalDateTime.parse(JsonUtil.getString(m, "cookedAt"));
        }
        boolean keptWarm = JsonUtil.getBoolean(m, "keptWarm", true);

        LocalDate expiryDate = now.toLocalDate().plusDays(7);
        if (m.containsKey("daysUntilExpiry")) {
            expiryDate = now.toLocalDate().plusDays(JsonUtil.getInt(m, "daysUntilExpiry", 7));
        } else if (JsonUtil.getString(m, "expiryDate") != null) {
            expiryDate = LocalDate.parse(JsonUtil.getString(m, "expiryDate"));
        }
        boolean sealed = JsonUtil.getBoolean(m, "sealed", true);
        String brand = JsonUtil.getString(m, "brand");

        LocalDateTime harvestedAt = now;
        if (m.containsKey("hoursSinceHarvested")) {
            double h = JsonUtil.getDouble(m, "hoursSinceHarvested", 0);
            harvestedAt = now.minusMinutes(Math.round(h * 60.0));
        } else if (JsonUtil.getString(m, "harvestedAt") != null) {
            harvestedAt = LocalDateTime.parse(JsonUtil.getString(m, "harvestedAt"));
        }
        boolean refrigerated = JsonUtil.getBoolean(m, "refrigerated", true);

        return new DistributionService.FoodItemDraft(
                foodType, name, quantity, unit, weightKg,
                cookedAt, keptWarm, expiryDate, sealed, brand, harvestedAt, refrigerated);
    }

    private Object handleSubmitRequest(User actor, Map<String, Object> body) throws FoodRescueException {
        String recipientIdOverride = JsonUtil.getString(body, "recipientId");
        String preferredFoodType = JsonUtil.getString(body, "preferredFoodType");
        int quantity = JsonUtil.getInt(body, "requestedQuantity", 0);
        int urgency = JsonUtil.getInt(body, "urgencyLevel", 5);
        String notes = JsonUtil.getString(body, "notes");

        DistributionRequest req = service.submitRequest(actor, recipientIdOverride, preferredFoodType, quantity, urgency, notes);
        repository.saveRequest(req);
        repository.saveAppState(service);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("request", requestToMap(req));
        out.put("state", buildStateMap(actor));
        return out;
    }

    private Object handleStrategy(User actor, Map<String, Object> body) throws FoodRescueException {
        service.requireRole(actor, Role.ADMIN);
        String code = JsonUtil.getString(body, "strategy");
        service.setPriorityStrategyByCode(code);
        repository.saveAppState(service);
        return buildStateMap(actor);
    }

    private Object handleMatch(User actor, Map<String, Object> body) throws FoodRescueException {
        DistributionService.MatchingResult result = service.matchAndDistribute(actor);
        for (FoodItem fi : service.getAllFoodItems()) repository.updateFoodItem(fi);
        for (DistributionRequest r : service.getRequests()) repository.updateRequest(r);
        for (Distribution d : result.createdDistributions()) repository.saveDistribution(d);
        repository.saveAppState(service);

        List<Map<String, Object>> createdList = new ArrayList<>();
        for (Distribution d : result.createdDistributions()) createdList.add(distributionToMap(d));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("createdCount", createdList.size());
        out.put("durationMs", result.durationMs());
        out.put("strategyName", result.strategyName());
        out.put("createdDistributions", createdList);
        out.put("state", buildStateMap(actor));
        return out;
    }

    private Object handleManualDistribute(User actor, Map<String, Object> body) throws FoodRescueException {
        String requestId = JsonUtil.getString(body, "requestId");
        String foodItemId = JsonUtil.getString(body, "foodItemId");
        int qty = JsonUtil.getInt(body, "quantity", 0);

        try {
            Distribution dist = service.manualDistribute(actor, requestId, foodItemId, qty);
            repository.updateFoodItem(service.findFoodItemById(foodItemId));
            repository.updateRequest(service.findRequestById(requestId));
            repository.saveDistribution(dist);
            repository.saveAppState(service);

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("distribution", distributionToMap(dist));
            out.put("state", buildStateMap(actor));
            return out;
        } catch (ExpiredFoodException e) {
            if (!service.getRejectedRecords().isEmpty()) {
                repository.saveRejectedRecord(service.getRejectedRecords().get(0));
            }
            repository.saveAppState(service);
            throw e;
        }
    }

    private Object handleAssignVolunteer(User actor, Map<String, Object> body) throws FoodRescueException {
        String distributionId = JsonUtil.getString(body, "distributionId");
        String volunteerId = JsonUtil.getString(body, "volunteerId");
        Distribution dist = service.assignVolunteer(actor, distributionId, volunteerId);
        repository.updateDistribution(dist);
        for (Volunteer v : service.getVolunteers()) repository.updateVolunteer(v);
        return buildStateMap(actor);
    }

    private Object handleUpdateStatus(User actor, Map<String, Object> body) throws FoodRescueException {
        String distributionId = JsonUtil.getString(body, "distributionId");
        String statusStr = JsonUtil.getString(body, "status");
        if (statusStr == null || statusStr.isBlank()) {
            throw new InvalidDataException("Status distribusi wajib diisi");
        }
        DistributionStatus next = DistributionStatus.valueOf(statusStr.trim().toUpperCase(Locale.ROOT));
        Distribution dist = service.updateDistributionStatus(actor, distributionId, next);
        repository.updateDistribution(dist);
        if (dist.getVolunteerId() != null) {
            User u = service.findUserById(dist.getVolunteerId());
            if (u instanceof Volunteer v) repository.updateVolunteer(v);
        }
        return buildStateMap(actor);
    }

    private Object handleAdvanceTime(User actor, Map<String, Object> body) throws FoodRescueException {
        service.requireRole(actor, Role.ADMIN);
        int hours = JsonUtil.getInt(body, "hours", 0);
        int days = JsonUtil.getInt(body, "days", 0);
        if (hours > 0) service.advanceHours(hours);
        if (days > 0) service.advanceDays(days);
        if (hours <= 0 && days <= 0) {
            throw new InvalidDataException("Isi hours > 0 atau days > 0");
        }
        repository.saveAppState(service);
        return buildStateMap(actor);
    }

    private Object handleDemoException(User actor, Map<String, Object> body) throws FoodRescueException {
        String type = JsonUtil.getString(body, "type");
        if ("INSUFFICIENT_STOCK".equalsIgnoreCase(type)) {
            throw new InsufficientStockException("FOD-003", 999, 40);
        }
        throw new ExpiredFoodException("Ayam Goreng Sisa 6 Jam", "CookedFood",
                "Sudah melewati batas 4 jam makanan matang (6 jam sejak dimasak)");
    }

    private Object handleReset(User actor, Map<String, Object> body) throws FoodRescueException {
        service.requireRole(actor, Role.ADMIN);
        this.service = repository.resetToDemo(initialNow);
        return buildStateMap(actor);
    }

    private void handleExport(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, Map.of("exception", "MethodNotAllowed", "message", "Gunakan GET"));
            return;
        }
        Map<String, Object> report;
        synchronized (lock) {
            report = new LinkedHashMap<>();
            report.put("exportedAt", service.getNow().toString());
            report.put("strategy", service.getPriorityStrategy().getName());
            report.put("stats", statsToMap(service.getRescueStats()));
            List<Map<String, Object>> dists = new ArrayList<>();
            for (Distribution d : service.getDistributions()) dists.add(distributionToMap(d));
            report.put("distributions", dists);
            List<Map<String, Object>> rejected = new ArrayList<>();
            for (RejectedFoodRecord r : service.getRejectedRecords()) rejected.add(rejectedToMap(r));
            report.put("rejectedRecords", rejected);
        }
        byte[] bytes = JsonUtil.prettyPrint(report).getBytes(StandardCharsets.UTF_8);
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", "application/json; charset=utf-8");
        h.set("Content-Disposition", "attachment; filename=\"foodrescue-report.json\"");
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    // ------------------------------------------------------------------
    // Serialization helpers
    // ------------------------------------------------------------------
    private Map<String, Object> buildStateMap(User currentUser) {
        LocalDateTime now = service.getNow();
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("now", now.toString());
        state.put("nowFormatted", now.format(ID_DATETIME));
        state.put("currentUser", currentUser == null ? null : userToMap(currentUser));

        Map<String, Object> strat = new LinkedHashMap<>();
        strat.put("code", service.getPriorityStrategy().getCode());
        strat.put("name", service.getPriorityStrategy().getName());
        strat.put("formula", service.getPriorityStrategy().getFormulaDescription());
        state.put("strategy", strat);

        state.put("stats", statsToMap(service.getRescueStats()));

        List<Map<String, Object>> items = new ArrayList<>();
        for (FoodItem fi : service.getAllFoodItems()) items.add(foodItemToMap(fi, now));
        state.put("foodItems", items);

        List<Map<String, Object>> donations = new ArrayList<>();
        for (Donation d : service.getDonations()) donations.add(donationToMap(d));
        state.put("donations", donations);

        List<Map<String, Object>> pqList = new ArrayList<>();
        int rank = 1;
        for (DistributionService.PrioritizedRequest pr : service.prioritizedRequests()) {
            Map<String, Object> pm = requestToMap(pr.request());
            pm.put("rank", rank++);
            pm.put("priorityScore", pr.score());
            pm.put("breakdown", Map.of(
                    "urgency", pr.breakdown().urgencyScore(),
                    "beneficiary", pr.breakdown().beneficiaryScore(),
                    "waiting", pr.breakdown().waitingScore(),
                    "proximity", pr.breakdown().proximityScore()
            ));
            pqList.add(pm);
        }
        state.put("priorityQueue", pqList);

        List<Map<String, Object>> allReqs = new ArrayList<>();
        for (DistributionRequest r : service.getRequests()) {
            Map<String, Object> rm = requestToMap(r);
            rm.put("priorityScore", service.getPriorityStrategy().calculateScore(r, now));
            allReqs.add(rm);
        }
        state.put("requests", allReqs);

        List<Map<String, Object>> dists = new ArrayList<>();
        for (Distribution d : service.getDistributions()) dists.add(distributionToMap(d));
        state.put("distributions", dists);

        List<Map<String, Object>> rejected = new ArrayList<>();
        for (RejectedFoodRecord r : service.getRejectedRecords()) rejected.add(rejectedToMap(r));
        state.put("rejectedRecords", rejected);

        List<Map<String, Object>> donors = new ArrayList<>();
        for (Donor d : service.getDonors()) donors.add(userToMap(d));
        state.put("donors", donors);

        List<Map<String, Object>> recipients = new ArrayList<>();
        for (Recipient r : service.getRecipients()) recipients.add(userToMap(r));
        state.put("recipients", recipients);

        List<Map<String, Object>> volunteers = new ArrayList<>();
        for (Volunteer v : service.getVolunteers()) volunteers.add(userToMap(v));
        state.put("volunteers", volunteers);

        state.put("storage", Map.of(
                "connected", repository.isDatabaseConnected(),
                "mode", repository.getStorageMode(),
                "message", repository.getStatusMessage()
        ));
        return state;
    }

    private Map<String, Object> userToMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", u.getUserId());
        m.put("role", u.getRole().name());
        m.put("roleLabel", u.getRoleLabel());
        m.put("name", u.getName());
        m.put("email", u.getEmail());
        m.put("phone", u.getPhone());
        m.put("address", u.getAddress());
        m.put("summary", u.getProfileSummary());
        if (u instanceof Donor d) {
            m.put("donorType", d.getDonorType().name());
            m.put("donorTypeLabel", d.getDonorType().getLabel());
            m.put("organizationName", d.getOrganizationName());
            m.put("distanceKm", d.getDistanceKm());
        } else if (u instanceof Recipient r) {
            m.put("recipientType", r.getRecipientType().name());
            m.put("recipientTypeLabel", r.getRecipientType().getLabel());
            m.put("beneficiaryCount", r.getBeneficiaryCount());
            m.put("distanceKm", r.getDistanceKm());
        } else if (u instanceof Volunteer v) {
            m.put("vehicleType", v.getVehicleType());
            m.put("maxCapacityPortions", v.getMaxCapacityPortions());
            m.put("available", v.isAvailable());
            m.put("completedDeliveries", v.getCompletedDeliveries());
        }
        return m;
    }

    private Map<String, Object> foodItemToMap(FoodItem fi, LocalDateTime now) {
        Map<String, Object> m = new LinkedHashMap<>();
        boolean eligible = fi.isEligible(now);
        m.put("itemId", fi.getItemId());
        m.put("donationId", fi.getDonationId());
        m.put("donorId", fi.getDonorId());
        m.put("donorName", fi.getDonorName());
        m.put("foodType", fi.getFoodType());
        m.put("categoryLabel", fi.getCategoryLabel());
        m.put("name", fi.getName());
        m.put("initialQuantity", fi.getInitialQuantity());
        m.put("remainingQuantity", fi.getRemainingQuantity());
        m.put("unit", fi.getUnit());
        m.put("weightKgPerUnit", fi.getWeightKgPerUnit());
        m.put("eligible", eligible);
        m.put("distributable", fi.isDistributable(now));
        m.put("ruleDescription", fi.getEligibilityRuleDescription());
        m.put("remainingMinutes", fi.getRemainingMinutes(now));
        m.put("shelfLifeLabel", fi.getRemainingShelfLifeLabel(now));
        m.put("ineligibilityReason", eligible ? "" : fi.getIneligibilityReason(now));
        m.put("specialDetail", fi.getSpecialDetail());
        if (fi instanceof CookedFood cf) {
            m.put("cookedAt", cf.getCookedAt().toString());
            m.put("keptWarm", cf.isKeptWarm());
        } else if (fi instanceof PackagedFood pf) {
            m.put("expiryDate", pf.getExpiryDate().toString());
            m.put("sealed", pf.isSealed());
            m.put("brand", pf.getBrand());
        } else if (fi instanceof FreshProduce fp) {
            m.put("harvestedAt", fp.getHarvestedAt().toString());
            m.put("refrigerated", fp.isRefrigerated());
        }
        return m;
    }

    private Map<String, Object> donationToMap(Donation d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("donationId", d.getDonationId());
        m.put("donorId", d.getDonorId());
        m.put("donorName", d.getDonorName());
        m.put("donorType", d.getDonorType().getLabel());
        m.put("createdAt", d.getCreatedAt().format(ID_DATETIME));
        m.put("notes", d.getNotes());
        m.put("totalInitialPortions", d.getTotalInitialPortions());
        m.put("totalRemainingPortions", d.getTotalRemainingPortions());
        List<Map<String, Object>> items = new ArrayList<>();
        for (FoodItem fi : d.getItems()) items.add(foodItemToMap(fi, service.getNow()));
        m.put("items", items);
        return m;
    }

    private Map<String, Object> requestToMap(DistributionRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("requestId", r.getRequestId());
        m.put("recipientId", r.getRecipientId());
        m.put("recipientName", r.getRecipientName());
        m.put("recipientType", r.getRecipientType().getLabel());
        m.put("preferredFoodType", r.getPreferredFoodType());
        m.put("requestedQuantity", r.getRequestedQuantity());
        m.put("fulfilledQuantity", r.getFulfilledQuantity());
        m.put("remainingNeeded", r.getRemainingNeeded());
        m.put("urgencyLevel", r.getUrgencyLevel());
        m.put("beneficiaryCount", r.getBeneficiaryCount());
        m.put("distanceKm", r.getDistanceKm());
        m.put("waitingHours", Math.round(r.getWaitingHours(service.getNow()) * 10.0) / 10.0);
        m.put("requestedAt", r.getRequestedAt().format(ID_DATETIME));
        m.put("status", r.getStatus().name());
        m.put("statusLabel", r.getStatus().getLabel());
        m.put("notes", r.getNotes());
        return m;
    }

    private Map<String, Object> distributionToMap(Distribution d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("distributionId", d.getDistributionId());
        m.put("requestId", d.getRequestId());
        m.put("recipientId", d.getRecipientId());
        m.put("recipientName", d.getRecipientName());
        m.put("donationId", d.getDonationId());
        m.put("foodItemId", d.getFoodItemId());
        m.put("foodItemName", d.getFoodItemName());
        m.put("foodType", d.getFoodType());
        m.put("donorName", d.getDonorName());
        m.put("quantity", d.getQuantity());
        m.put("totalWeightKg", d.getTotalWeightKg());
        m.put("priorityScore", d.getPriorityScore());
        m.put("strategyUsed", d.getStrategyUsed());
        m.put("volunteerId", d.getVolunteerId());
        m.put("volunteerName", d.getVolunteerName());
        m.put("status", d.getStatus().name());
        m.put("statusLabel", d.getStatus().getLabel());
        m.put("createdAt", d.getCreatedAt().format(ID_DATETIME));
        m.put("assignedAt", d.getAssignedAt() == null ? "-" : d.getAssignedAt().format(ID_DATETIME));
        m.put("deliveredAt", d.getDeliveredAt() == null ? "-" : d.getDeliveredAt().format(ID_DATETIME));
        m.put("notes", d.getNotes());
        return m;
    }

    private Map<String, Object> rejectedToMap(RejectedFoodRecord r) {
        return Map.of(
                "recordId", r.recordId(),
                "itemName", r.itemName(),
                "foodType", r.foodType(),
                "donorName", r.donorName(),
                "quantity", r.quantity(),
                "reason", r.reason(),
                "rejectedAt", r.rejectedAt().format(ID_DATETIME)
        );
    }

    private Map<String, Object> statsToMap(RescueStats s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalDonations", s.totalDonations());
        m.put("totalFoodItems", s.totalFoodItems());
        m.put("eligibleItemsCount", s.eligibleItemsCount());
        m.put("ineligibleItemsCount", s.ineligibleItemsCount());
        m.put("rejectedSubmissionsCount", s.rejectedSubmissionsCount());
        m.put("availablePortions", s.availablePortions());
        m.put("rescuedPortions", s.rescuedPortions());
        m.put("rescuedWeightKg", s.rescuedWeightKg());
        m.put("openRequestsCount", s.openRequestsCount());
        m.put("fulfilledRequestsCount", s.fulfilledRequestsCount());
        m.put("totalDistributions", s.totalDistributions());
        m.put("pendingDistributions", s.pendingDistributions());
        m.put("inProgressDistributions", s.inProgressDistributions());
        m.put("deliveredDistributions", s.deliveredDistributions());
        m.put("uniqueRecipientsHelped", s.uniqueRecipientsHelped());
        m.put("availableVolunteers", s.availableVolunteers());
        m.put("lastMatchingDurationMs", s.lastMatchingDurationMs());
        return m;
    }

    private static String readRequestBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange ex, int status, Object payload) throws IOException {
        sendText(ex, status, "application/json; charset=utf-8", JsonUtil.stringify(payload));
    }

    private static void sendText(HttpExchange ex, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        Headers h = ex.getResponseHeaders();
        h.set("Content-Type", contentType);
        h.set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
