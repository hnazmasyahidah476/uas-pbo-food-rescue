package foodrescue.test;

import foodrescue.app.DemoData;
import foodrescue.storage.DatabaseConfig;
import foodrescue.storage.InMemoryDataRepository;
import foodrescue.util.JsonUtil;
import foodrescue.web.FoodRescueWebServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Automated integration test untuk Web API Java (FoodRescueWebServer).
 * Menjalankan server HTTP nyata pada port acak dan menguji alur end-to-end.
 */
public class WebApiTest {
    private static int passed = 0;
    private static int failed = 0;
    private static HttpClient client;
    private static String baseUrl;
    private static String adminToken;
    private static String donorToken;
    private static String recipientToken;
    private static String volunteerToken;

    @FunctionalInterface
    private interface TestCase {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        FoodRescueWebServer server = new FoodRescueWebServer(
                0, DemoData.DEFAULT_NOW, new InMemoryDataRepository());
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getPort();
        client = HttpClient.newHttpClient();

        System.out.println("HASIL PENGUJIAN WEB API SMART FOOD RESCUE");
        System.out.println("-".repeat(95));

        try {
            run("W01 GET / menyajikan HTML antarmuka FoodRescue", WebApiTest::w01_servesHtml);
            run("W02 GET /api/state memuat data awal dan statistik", WebApiTest::w02_initialState);
            run("W03 POST /api/auth/login & /api/auth/register bekerja untuk semua peran", WebApiTest::w03_authAndRegister);
            run("W04 RBAC: akses tanpa login -> 401, akses beda peran -> 403", WebApiTest::w04_rbacEnforcement);
            run("W05 POST /api/donations menerima makanan layak & menolak basi -> 409 ExpiredFoodException", WebApiTest::w05_donationAndAutoReject);
            run("W06 POST /api/requests menambah permintaan ke PriorityQueue", WebApiTest::w06_submitRequest);
            run("W07 POST /api/strategy & /api/match mencocokkan donasi < 2000 ms", WebApiTest::w07_strategyAndMatch);
            run("W08 POST /api/distribute-manual melebihi stok -> 409 InsufficientStockException", WebApiTest::w08_insufficientStockRejected);
            run("W09 POST /api/assign-volunteer & /api/distributions/status menyelesaikan pengantaran", WebApiTest::w09_volunteerAndDelivery);
            run("W10 POST /api/advance-time, /api/export, /api/reset & skema SQL tersedia", WebApiTest::w10_timeExportResetAndSchema);
        } finally {
            client.close();
            server.stop();
        }

        System.out.println("-".repeat(95));
        System.out.printf("Total: %d skenario | Lulus: %d | Gagal: %d%n", passed + failed, passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static void w01_servesHtml() throws Exception {
        HttpResponse<String> res = get("/", null);
        assertEquals(200, res.statusCode(), "Status harus 200");
        assertTrue(res.body().contains("FoodRescue"), "HTML harus memuat FoodRescue");
        assertTrue(res.body().contains("/api/state"), "HTML harus terhubung ke /api/state");
    }

    @SuppressWarnings("unchecked")
    private static void w02_initialState() throws Exception {
        HttpResponse<String> res = get("/api/state", null);
        assertEquals(200, res.statusCode(), "Status harus 200");
        Map<String, Object> state = JsonUtil.parseObject(res.body());
        List<Object> items = (List<Object>) state.get("foodItems");
        assertTrue(items.size() >= 7, "Harus memuat minimal 7 FoodItem awal");
        List<Object> pq = (List<Object>) state.get("priorityQueue");
        assertTrue(!pq.isEmpty(), "PriorityQueue awal tidak boleh kosong");
    }

    private static void w03_authAndRegister() throws Exception {
        adminToken = login("admin@foodrescue.id", "1234");
        donorToken = login("donor1@foodrescue.id", "1234");
        recipientToken = login("penerima1@foodrescue.id", "1234");
        volunteerToken = login("kurir1@foodrescue.id", "1234");

        HttpResponse<String> reg = post("/api/auth/register", Map.of(
                "role", "DONOR",
                "name", "Bakery Harum",
                "email", "bakery@harum.id",
                "password", "pass123",
                "donorType", "RESTAURANT",
                "organizationName", "Bakery Harum",
                "distanceKm", 1.5
        ), null);
        assertEquals(200, reg.statusCode(), "Registrasi donor baru harus 200");
        Map<String, Object> regMap = JsonUtil.parseObject(reg.body());
        assertTrue(regMap.get("token") != null, "Token registrasi harus dikembalikan");
    }

    private static void w04_rbacEnforcement() throws Exception {
        HttpResponse<String> unauth = post("/api/match", Map.of(), null);
        assertEquals(401, unauth.statusCode(), "Tanpa login harus HTTP 401");

        HttpResponse<String> forbidden = post("/api/match", Map.of(), donorToken);
        assertEquals(403, forbidden.statusCode(), "Donor memanggil endpoint Admin harus HTTP 403");
    }

    private static void w05_donationAndAutoReject() throws Exception {
        HttpResponse<String> ok = post("/api/donations", Map.of(
                "foodType", "CookedFood",
                "name", "Nasi Uduk Hangat",
                "quantity", 20,
                "unit", "porsi",
                "weightKgPerUnit", 0.4,
                "hoursSinceCooked", 1.0,
                "keptWarm", true,
                "notes", "Baru matang"
        ), donorToken);
        assertEquals(200, ok.statusCode(), "Donasi layak harus HTTP 200");

        HttpResponse<String> bad = post("/api/donations", Map.of(
                "foodType", "CookedFood",
                "name", "Nasi Goreng Basi 6 Jam",
                "quantity", 15,
                "unit", "porsi",
                "weightKgPerUnit", 0.4,
                "hoursSinceCooked", 6.0,
                "keptWarm", false
        ), donorToken);
        assertEquals(409, bad.statusCode(), "Makanan tidak layak harus HTTP 409");
        Map<String, Object> err = JsonUtil.parseObject(bad.body());
        assertEquals("ExpiredFoodException", err.get("exception"), "Harus melempar ExpiredFoodException");
    }

    private static void w06_submitRequest() throws Exception {
        HttpResponse<String> res = post("/api/requests", Map.of(
                "preferredFoodType", "CookedFood",
                "requestedQuantity", 15,
                "urgencyLevel", 9,
                "notes", "Makan malam darurat"
        ), recipientToken);
        assertEquals(200, res.statusCode(), "Submit request harus HTTP 200");
    }

    @SuppressWarnings("unchecked")
    private static void w07_strategyAndMatch() throws Exception {
        HttpResponse<String> strat = post("/api/strategy", Map.of("strategy", "URGENCY"), adminToken);
        assertEquals(200, strat.statusCode(), "Ubah strategi harus 200");
        post("/api/strategy", Map.of("strategy", "WEIGHTED"), adminToken);

        HttpResponse<String> match = post("/api/match", Map.of(), adminToken);
        assertEquals(200, match.statusCode(), "Auto-match harus 200");
        Map<String, Object> payload = JsonUtil.parseObject(match.body());
        assertTrue(((Number) payload.get("createdCount")).intValue() > 0, "Harus menghasilkan distribusi baru");
        assertTrue(((Number) payload.get("durationMs")).longValue() < 2000L, "Durasi matching harus < 2000 ms");
    }

    private static void w08_insufficientStockRejected() throws Exception {
        HttpResponse<String> reqRes = post("/api/requests", Map.of(
                "preferredFoodType", "ANY",
                "requestedQuantity", 999,
                "urgencyLevel", 7,
                "notes", "Uji stok"
        ), recipientToken);
        Map<String, Object> reqBody = JsonUtil.parseObject(reqRes.body());
        @SuppressWarnings("unchecked")
        Map<String, Object> reqObj = (Map<String, Object>) reqBody.get("request");
        String reqId = String.valueOf(reqObj.get("requestId"));

        HttpResponse<String> res = post("/api/distribute-manual", Map.of(
                "requestId", reqId,
                "foodItemId", "FOD-006",
                "quantity", 999
        ), adminToken);
        assertEquals(409, res.statusCode(), "Melebihi stok harus HTTP 409");
        Map<String, Object> err = JsonUtil.parseObject(res.body());
        assertEquals("InsufficientStockException", err.get("exception"), "Harus melempar InsufficientStockException");
    }

    @SuppressWarnings("unchecked")
    private static void w09_volunteerAndDelivery() throws Exception {
        Map<String, Object> state = JsonUtil.parseObject(get("/api/state", adminToken).body());
        List<Object> dists = (List<Object>) state.get("distributions");
        String pendingId = null;
        for (Object obj : dists) {
            Map<String, Object> d = (Map<String, Object>) obj;
            if ("PENDING".equals(d.get("status"))) {
                pendingId = String.valueOf(d.get("distributionId"));
                break;
            }
        }
        assertTrue(pendingId != null, "Harus ada distribusi berstatus PENDING");

        HttpResponse<String> assign = post("/api/assign-volunteer", Map.of(
                "distributionId", pendingId,
                "volunteerId", "USR-008"
        ), adminToken);
        assertEquals(200, assign.statusCode(), "Assign relawan harus 200");

        HttpResponse<String> transit = post("/api/distributions/status", Map.of(
                "distributionId", pendingId,
                "status", "IN_TRANSIT"
        ), volunteerToken);
        assertEquals(200, transit.statusCode(), "Relawan mengubah IN_TRANSIT harus 200");

        HttpResponse<String> delivered = post("/api/distributions/status", Map.of(
                "distributionId", pendingId,
                "status", "DELIVERED"
        ), volunteerToken);
        assertEquals(200, delivered.statusCode(), "Relawan mengubah DELIVERED harus 200");
    }

    private static void w10_timeExportResetAndSchema() throws Exception {
        HttpResponse<String> adv = post("/api/advance-time", Map.of("hours", 2), adminToken);
        assertEquals(200, adv.statusCode(), "Advance time harus 200");

        HttpResponse<String> exp = get("/api/export", adminToken);
        assertEquals(200, exp.statusCode(), "Export JSON harus 200");
        assertTrue(exp.body().contains("rescuedPortions"), "Export harus memuat rescuedPortions");

        HttpResponse<String> rst = post("/api/reset", Map.of(), adminToken);
        assertEquals(200, rst.statusCode(), "Reset oleh Admin harus 200");

        DatabaseConfig cfg = DatabaseConfig.load();
        assertTrue(cfg.databaseName() != null && !cfg.databaseName().isBlank(), "DatabaseConfig valid");
        assertTrue(Files.isRegularFile(Path.of("database", "smart_food_rescue.sql")),
                "File database/smart_food_rescue.sql harus ada");
    }

    private static String login(String email, String password) throws Exception {
        HttpResponse<String> res = post("/api/auth/login", Map.of("email", email, "password", password), null);
        assertEquals(200, res.statusCode(), "Login " + email + " harus berhasil");
        return String.valueOf(JsonUtil.parseObject(res.body()).get("token"));
    }

    private static HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET();
        if (token != null) b.header("X-Auth-Token", token);
        return client.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(String path, Map<String, Object> body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.stringify(body)));
        if (token != null) b.header("X-Auth-Token", token);
        return client.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void run(String name, TestCase tc) {
        try {
            tc.run();
            System.out.printf("[LULUS] %s%n", name);
            passed++;
        } catch (Throwable t) {
            System.out.printf("[GAGAL] %s -> %s%n", name, t.getMessage());
            failed++;
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " | diharapkan=" + expected + ", aktual=" + actual);
        }
    }
}
