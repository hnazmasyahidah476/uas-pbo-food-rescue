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

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implementasi DataRepository berbasis MySQL JDBC (kompatibel dengan XAMPP / phpMyAdmin).
 */
public class MySqlDataRepository implements DataRepository {
    private final DatabaseConfig config;

    public MySqlDataRepository(DatabaseConfig config) throws SQLException, ClassNotFoundException {
        this.config = config;
        loadDriver();
        ensureDatabaseAndTables();
    }

    private static void loadDriver() throws ClassNotFoundException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException primary) {
            Class.forName("com.mysql.jdbc.Driver");
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(config.url(), config.user(), config.password());
    }

    private void ensureDatabaseAndTables() throws SQLException {
        String dbName = config.databaseName();
        if (dbName != null && dbName.matches("[A-Za-z0-9_]+")) {
            try (Connection srvConn = DriverManager.getConnection(config.serverBaseUrl(), config.user(), config.password());
                 Statement st = srvConn.createStatement()) {
                st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + dbName
                        + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            }
        }

        try (Connection conn = openConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS users (
                        user_id VARCHAR(32) PRIMARY KEY,
                        role ENUM('ADMIN','DONOR','RECIPIENT','VOLUNTEER') NOT NULL,
                        name VARCHAR(120) NOT NULL,
                        email VARCHAR(160) NOT NULL UNIQUE,
                        password_hash VARCHAR(128) NOT NULL,
                        phone VARCHAR(40) NOT NULL,
                        address VARCHAR(255) NOT NULL,
                        department VARCHAR(120) NULL,
                        donor_type VARCHAR(32) NULL,
                        organization_name VARCHAR(150) NULL,
                        recipient_type VARCHAR(32) NULL,
                        beneficiary_count INT NULL,
                        distance_km DOUBLE NULL,
                        vehicle_type VARCHAR(80) NULL,
                        max_capacity_portions INT NULL,
                        available TINYINT(1) NULL,
                        completed_deliveries INT NULL,
                        created_at DATETIME NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS donations (
                        donation_id VARCHAR(32) PRIMARY KEY,
                        donor_id VARCHAR(32) NOT NULL,
                        donor_name VARCHAR(150) NOT NULL,
                        donor_type VARCHAR(32) NOT NULL,
                        created_at DATETIME NOT NULL,
                        notes VARCHAR(255) NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS food_items (
                        item_id VARCHAR(32) PRIMARY KEY,
                        donation_id VARCHAR(32) NOT NULL,
                        donor_id VARCHAR(32) NOT NULL,
                        donor_name VARCHAR(150) NOT NULL,
                        food_type ENUM('CookedFood','PackagedFood','FreshProduce') NOT NULL,
                        name VARCHAR(150) NOT NULL,
                        initial_quantity INT NOT NULL,
                        remaining_quantity INT NOT NULL,
                        unit VARCHAR(32) NOT NULL,
                        weight_kg_per_unit DOUBLE NOT NULL,
                        cooked_at DATETIME NULL,
                        kept_warm TINYINT(1) NULL,
                        expiry_date DATE NULL,
                        sealed TINYINT(1) NULL,
                        brand VARCHAR(120) NULL,
                        harvested_at DATETIME NULL,
                        refrigerated TINYINT(1) NULL,
                        created_at DATETIME NOT NULL,
                        CONSTRAINT fk_item_donation FOREIGN KEY (donation_id) REFERENCES donations(donation_id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS distribution_requests (
                        request_id VARCHAR(32) PRIMARY KEY,
                        recipient_id VARCHAR(32) NOT NULL,
                        recipient_name VARCHAR(150) NOT NULL,
                        recipient_type VARCHAR(32) NOT NULL,
                        preferred_food_type VARCHAR(32) NOT NULL,
                        requested_quantity INT NOT NULL,
                        fulfilled_quantity INT NOT NULL,
                        urgency_level INT NOT NULL,
                        beneficiary_count INT NOT NULL,
                        distance_km DOUBLE NOT NULL,
                        requested_at DATETIME NOT NULL,
                        status VARCHAR(32) NOT NULL,
                        notes VARCHAR(255) NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS distributions (
                        distribution_id VARCHAR(32) PRIMARY KEY,
                        request_id VARCHAR(32) NOT NULL,
                        recipient_id VARCHAR(32) NOT NULL,
                        recipient_name VARCHAR(150) NOT NULL,
                        donation_id VARCHAR(32) NOT NULL,
                        food_item_id VARCHAR(32) NOT NULL,
                        food_item_name VARCHAR(150) NOT NULL,
                        food_type VARCHAR(32) NOT NULL,
                        donor_name VARCHAR(150) NOT NULL,
                        quantity INT NOT NULL,
                        total_weight_kg DOUBLE NOT NULL,
                        priority_score DOUBLE NOT NULL,
                        strategy_used VARCHAR(64) NOT NULL,
                        volunteer_id VARCHAR(32) NULL,
                        volunteer_name VARCHAR(120) NULL,
                        status VARCHAR(32) NOT NULL,
                        created_at DATETIME NOT NULL,
                        assigned_at DATETIME NULL,
                        delivered_at DATETIME NULL,
                        notes VARCHAR(255) NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS rejected_food_logs (
                        record_id VARCHAR(32) PRIMARY KEY,
                        item_name VARCHAR(150) NOT NULL,
                        food_type VARCHAR(32) NOT NULL,
                        donor_name VARCHAR(150) NOT NULL,
                        quantity INT NOT NULL,
                        reason VARCHAR(255) NOT NULL,
                        rejected_at DATETIME NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS app_state (
                        config_key VARCHAR(64) PRIMARY KEY,
                        config_value VARCHAR(255) NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                    """);
        }
    }

    @Override
    public boolean isDatabaseConnected() {
        return true;
    }

    @Override
    public String getStorageMode() {
        return "MySQL JDBC (" + config.databaseName() + ")";
    }

    @Override
    public String getStatusMessage() {
        return "Terhubung ke MySQL: " + config.databaseName();
    }

    @Override
    public DistributionService loadOrSeed(LocalDateTime defaultNow) {
        try (Connection conn = openConnection()) {
            if (isTableEmpty(conn, "users")) {
                DistributionService seeded = DemoData.load(defaultNow);
                seedDatabase(conn, seeded);
                return seeded;
            }
            return readFromDatabase(conn, defaultNow);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memuat data dari MySQL: " + e.getMessage(), e);
        }
    }

    @Override
    public DistributionService resetToDemo(LocalDateTime defaultNow) {
        DistributionService seeded = DemoData.load(defaultNow);
        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("DELETE FROM distributions");
                st.executeUpdate("DELETE FROM distribution_requests");
                st.executeUpdate("DELETE FROM food_items");
                st.executeUpdate("DELETE FROM donations");
                st.executeUpdate("DELETE FROM rejected_food_logs");
                st.executeUpdate("DELETE FROM users");
                st.executeUpdate("DELETE FROM app_state");
            }
            conn.commit();
            seedDatabase(conn, seeded);
            return seeded;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal reset MySQL ke DemoData: " + e.getMessage(), e);
        }
    }

    private void seedDatabase(Connection conn, DistributionService svc) throws SQLException {
        for (User u : svc.getUsers()) insertUser(conn, u);
        for (Donation d : svc.getDonations()) insertDonation(conn, d);
        for (DistributionRequest r : svc.getRequests()) insertRequest(conn, r);
        for (Distribution dist : svc.getDistributions()) insertDistribution(conn, dist);
        for (RejectedFoodRecord rej : svc.getRejectedRecords()) insertRejected(conn, rej);
        upsertAppState(conn, svc);
    }

    private DistributionService readFromDatabase(Connection conn, LocalDateTime defaultNow) throws SQLException {
        Map<String, String> state = new LinkedHashMap<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT config_key, config_value FROM app_state")) {
            while (rs.next()) {
                state.put(rs.getString(1), rs.getString(2));
            }
        }
        LocalDateTime now = state.containsKey("now") ? LocalDateTime.parse(state.get("now")) : defaultNow;
        DistributionService svc = new DistributionService(now);
        if (state.containsKey("strategy")) {
            svc.setPriorityStrategyByCode(state.get("strategy"));
        }

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM users ORDER BY user_id")) {
            while (rs.next()) {
                Role role = Role.valueOf(rs.getString("role"));
                String id = rs.getString("user_id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String hash = rs.getString("password_hash");
                String phone = rs.getString("phone");
                String addr = rs.getString("address");
                LocalDateTime cat = rs.getTimestamp("created_at").toLocalDateTime();
                User u = switch (role) {
                    case ADMIN -> new Admin(id, name, email, hash, phone, addr, rs.getString("department"), cat);
                    case DONOR -> new Donor(id, name, email, hash, phone, addr,
                            DonorType.valueOf(rs.getString("donor_type")),
                            rs.getString("organization_name"),
                            rs.getDouble("distance_km"), cat);
                    case RECIPIENT -> new Recipient(id, name, email, hash, phone, addr,
                            RecipientType.valueOf(rs.getString("recipient_type")),
                            rs.getInt("beneficiary_count"),
                            rs.getDouble("distance_km"), cat);
                    case VOLUNTEER -> new Volunteer(id, name, email, hash, phone, addr,
                            rs.getString("vehicle_type"),
                            rs.getInt("max_capacity_portions"),
                            rs.getBoolean("available"),
                            rs.getInt("completed_deliveries"), cat);
                };
                svc.addLoadedUser(u);
            }
        }

        Map<String, Donation> donMap = new LinkedHashMap<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM donations ORDER BY created_at DESC")) {
            while (rs.next()) {
                Donation d = new Donation(
                        rs.getString("donation_id"),
                        rs.getString("donor_id"),
                        rs.getString("donor_name"),
                        DonorType.valueOf(rs.getString("donor_type")),
                        rs.getTimestamp("created_at").toLocalDateTime(),
                        rs.getString("notes")
                );
                donMap.put(d.getDonationId(), d);
            }
        }

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM food_items ORDER BY item_id")) {
            while (rs.next()) {
                String donId = rs.getString("donation_id");
                Donation parent = donMap.get(donId);
                if (parent == null) continue;
                String type = rs.getString("food_type");
                String id = rs.getString("item_id");
                String donorId = rs.getString("donor_id");
                String donorName = rs.getString("donor_name");
                String name = rs.getString("name");
                int initQ = rs.getInt("initial_quantity");
                int remQ = rs.getInt("remaining_quantity");
                String unit = rs.getString("unit");
                double weight = rs.getDouble("weight_kg_per_unit");
                LocalDateTime cat = rs.getTimestamp("created_at").toLocalDateTime();
                FoodItem item = switch (type) {
                    case "CookedFood" -> new CookedFood(id, donId, donorId, donorName, name, initQ, remQ, unit, weight,
                            rs.getTimestamp("cooked_at").toLocalDateTime(), rs.getBoolean("kept_warm"), cat);
                    case "PackagedFood" -> new PackagedFood(id, donId, donorId, donorName, name, initQ, remQ, unit, weight,
                            rs.getDate("expiry_date").toLocalDate(), rs.getBoolean("sealed"), rs.getString("brand"), cat);
                    case "FreshProduce" -> new FreshProduce(id, donId, donorId, donorName, name, initQ, remQ, unit, weight,
                            rs.getTimestamp("harvested_at").toLocalDateTime(), rs.getBoolean("refrigerated"), cat);
                    default -> throw new IllegalStateException("FoodType tidak dikenal: " + type);
                };
                parent.addItem(item);
            }
        }
        for (Donation d : donMap.values()) svc.addLoadedDonation(d);

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM distribution_requests ORDER BY requested_at DESC")) {
            while (rs.next()) {
                svc.addLoadedRequest(new DistributionRequest(
                        rs.getString("request_id"),
                        rs.getString("recipient_id"),
                        rs.getString("recipient_name"),
                        RecipientType.valueOf(rs.getString("recipient_type")),
                        rs.getString("preferred_food_type"),
                        rs.getInt("requested_quantity"),
                        rs.getInt("fulfilled_quantity"),
                        rs.getInt("urgency_level"),
                        rs.getInt("beneficiary_count"),
                        rs.getDouble("distance_km"),
                        rs.getTimestamp("requested_at").toLocalDateTime(),
                        RequestStatus.valueOf(rs.getString("status")),
                        rs.getString("notes")
                ));
            }
        }

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM distributions ORDER BY created_at DESC")) {
            while (rs.next()) {
                Timestamp assignedTs = rs.getTimestamp("assigned_at");
                Timestamp deliveredTs = rs.getTimestamp("delivered_at");
                svc.addLoadedDistribution(new Distribution(
                        rs.getString("distribution_id"),
                        rs.getString("request_id"),
                        rs.getString("recipient_id"),
                        rs.getString("recipient_name"),
                        rs.getString("donation_id"),
                        rs.getString("food_item_id"),
                        rs.getString("food_item_name"),
                        rs.getString("food_type"),
                        rs.getString("donor_name"),
                        rs.getInt("quantity"),
                        rs.getDouble("total_weight_kg"),
                        rs.getDouble("priority_score"),
                        rs.getString("strategy_used"),
                        rs.getString("volunteer_id"),
                        rs.getString("volunteer_name"),
                        DistributionStatus.valueOf(rs.getString("status")),
                        rs.getTimestamp("created_at").toLocalDateTime(),
                        assignedTs == null ? null : assignedTs.toLocalDateTime(),
                        deliveredTs == null ? null : deliveredTs.toLocalDateTime(),
                        rs.getString("notes")
                ));
            }
        }

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM rejected_food_logs ORDER BY rejected_at DESC")) {
            while (rs.next()) {
                svc.addLoadedRejectedRecord(new RejectedFoodRecord(
                        rs.getString("record_id"),
                        rs.getString("item_name"),
                        rs.getString("food_type"),
                        rs.getString("donor_name"),
                        rs.getInt("quantity"),
                        rs.getString("reason"),
                        rs.getTimestamp("rejected_at").toLocalDateTime()
                ));
            }
        }

        svc.setSequences(
                parseInt(state.get("userSeq"), 11),
                parseInt(state.get("donationSeq"), 5),
                parseInt(state.get("itemSeq"), 10),
                parseInt(state.get("requestSeq"), 6),
                parseInt(state.get("distributionSeq"), 3),
                parseInt(state.get("rejectedSeq"), 2)
        );
        return svc;
    }

    @Override public void saveUser(User user) {
        try (Connection conn = openConnection()) { insertUser(conn, user); } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void saveDonation(Donation donation) {
        try (Connection conn = openConnection()) { insertDonation(conn, donation); } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void updateFoodItem(FoodItem item) {
        try (Connection conn = openConnection(); PreparedStatement ps = conn.prepareStatement("UPDATE food_items SET remaining_quantity=? WHERE item_id=?")) {
            ps.setInt(1, item.getRemainingQuantity());
            ps.setString(2, item.getItemId());
            ps.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void saveRequest(DistributionRequest request) {
        try (Connection conn = openConnection()) { insertRequest(conn, request); } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void updateRequest(DistributionRequest request) {
        try (Connection conn = openConnection(); PreparedStatement ps = conn.prepareStatement("UPDATE distribution_requests SET fulfilled_quantity=?, status=? WHERE request_id=?")) {
            ps.setInt(1, request.getFulfilledQuantity());
            ps.setString(2, request.getStatus().name());
            ps.setString(3, request.getRequestId());
            ps.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void saveDistribution(Distribution dist) {
        try (Connection conn = openConnection()) { insertDistribution(conn, dist); } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void updateDistribution(Distribution dist) {
        try (Connection conn = openConnection(); PreparedStatement ps = conn.prepareStatement(
                "UPDATE distributions SET volunteer_id=?, volunteer_name=?, status=?, assigned_at=?, delivered_at=? WHERE distribution_id=?")) {
            ps.setString(1, dist.getVolunteerId());
            ps.setString(2, dist.getVolunteerName());
            ps.setString(3, dist.getStatus().name());
            ps.setTimestamp(4, dist.getAssignedAt() == null ? null : Timestamp.valueOf(dist.getAssignedAt()));
            ps.setTimestamp(5, dist.getDeliveredAt() == null ? null : Timestamp.valueOf(dist.getDeliveredAt()));
            ps.setString(6, dist.getDistributionId());
            ps.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void updateVolunteer(Volunteer v) {
        try (Connection conn = openConnection(); PreparedStatement ps = conn.prepareStatement(
                "UPDATE users SET available=?, completed_deliveries=? WHERE user_id=?")) {
            ps.setBoolean(1, v.isAvailable());
            ps.setInt(2, v.getCompletedDeliveries());
            ps.setString(3, v.getUserId());
            ps.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void saveRejectedRecord(RejectedFoodRecord record) {
        try (Connection conn = openConnection()) { insertRejected(conn, record); } catch (SQLException e) { throw new IllegalStateException(e); }
    }
    @Override public void saveAppState(DistributionService service) {
        try (Connection conn = openConnection()) { upsertAppState(conn, service); } catch (SQLException e) { throw new IllegalStateException(e); }
    }

    private void insertUser(Connection conn, User u) throws SQLException {
        String sql = """
                INSERT INTO users (user_id, role, name, email, password_hash, phone, address,
                department, donor_type, organization_name, recipient_type, beneficiary_count, distance_km,
                vehicle_type, max_capacity_portions, available, completed_deliveries, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE name=VALUES(name), phone=VALUES(phone), address=VALUES(address)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.getUserId());
            ps.setString(2, u.getRole().name());
            ps.setString(3, u.getName());
            ps.setString(4, u.getEmail());
            ps.setString(5, u.getPasswordHash());
            ps.setString(6, u.getPhone());
            ps.setString(7, u.getAddress());
            ps.setNull(8, Types.VARCHAR);
            ps.setNull(9, Types.VARCHAR);
            ps.setNull(10, Types.VARCHAR);
            ps.setNull(11, Types.VARCHAR);
            ps.setNull(12, Types.INTEGER);
            ps.setNull(13, Types.DOUBLE);
            ps.setNull(14, Types.VARCHAR);
            ps.setNull(15, Types.INTEGER);
            ps.setNull(16, Types.BOOLEAN);
            ps.setNull(17, Types.INTEGER);
            if (u instanceof Admin a) ps.setString(8, a.getDepartment());
            else if (u instanceof Donor d) {
                ps.setString(9, d.getDonorType().name());
                ps.setString(10, d.getOrganizationName());
                ps.setDouble(13, d.getDistanceKm());
            } else if (u instanceof Recipient r) {
                ps.setString(11, r.getRecipientType().name());
                ps.setInt(12, r.getBeneficiaryCount());
                ps.setDouble(13, r.getDistanceKm());
            } else if (u instanceof Volunteer v) {
                ps.setString(14, v.getVehicleType());
                ps.setInt(15, v.getMaxCapacityPortions());
                ps.setBoolean(16, v.isAvailable());
                ps.setInt(17, v.getCompletedDeliveries());
            }
            ps.setTimestamp(18, Timestamp.valueOf(u.getCreatedAt()));
            ps.executeUpdate();
        }
    }

    private void insertDonation(Connection conn, Donation don) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO donations (donation_id, donor_id, donor_name, donor_type, created_at, notes) VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, don.getDonationId());
            ps.setString(2, don.getDonorId());
            ps.setString(3, don.getDonorName());
            ps.setString(4, don.getDonorType().name());
            ps.setTimestamp(5, Timestamp.valueOf(don.getCreatedAt()));
            ps.setString(6, don.getNotes());
            ps.executeUpdate();
        }
        String itemSql = """
                INSERT INTO food_items (item_id, donation_id, donor_id, donor_name, food_type, name,
                initial_quantity, remaining_quantity, unit, weight_kg_per_unit,
                cooked_at, kept_warm, expiry_date, sealed, brand, harvested_at, refrigerated, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """;
        for (FoodItem fi : don.getItems()) {
            try (PreparedStatement ps = conn.prepareStatement(itemSql)) {
                ps.setString(1, fi.getItemId());
                ps.setString(2, fi.getDonationId());
                ps.setString(3, fi.getDonorId());
                ps.setString(4, fi.getDonorName());
                ps.setString(5, fi.getFoodType());
                ps.setString(6, fi.getName());
                ps.setInt(7, fi.getInitialQuantity());
                ps.setInt(8, fi.getRemainingQuantity());
                ps.setString(9, fi.getUnit());
                ps.setDouble(10, fi.getWeightKgPerUnit());
                ps.setNull(11, Types.TIMESTAMP);
                ps.setNull(12, Types.BOOLEAN);
                ps.setNull(13, Types.DATE);
                ps.setNull(14, Types.BOOLEAN);
                ps.setNull(15, Types.VARCHAR);
                ps.setNull(16, Types.TIMESTAMP);
                ps.setNull(17, Types.BOOLEAN);
                if (fi instanceof CookedFood cf) {
                    ps.setTimestamp(11, Timestamp.valueOf(cf.getCookedAt()));
                    ps.setBoolean(12, cf.isKeptWarm());
                } else if (fi instanceof PackagedFood pf) {
                    ps.setDate(13, Date.valueOf(pf.getExpiryDate()));
                    ps.setBoolean(14, pf.isSealed());
                    ps.setString(15, pf.getBrand());
                } else if (fi instanceof FreshProduce fp) {
                    ps.setTimestamp(16, Timestamp.valueOf(fp.getHarvestedAt()));
                    ps.setBoolean(17, fp.isRefrigerated());
                }
                ps.setTimestamp(18, Timestamp.valueOf(fi.getCreatedAt()));
                ps.executeUpdate();
            }
        }
    }

    private void insertRequest(Connection conn, DistributionRequest r) throws SQLException {
        String sql = """
                INSERT INTO distribution_requests (request_id, recipient_id, recipient_name, recipient_type,
                preferred_food_type, requested_quantity, fulfilled_quantity, urgency_level, beneficiary_count,
                distance_km, requested_at, status, notes) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getRequestId());
            ps.setString(2, r.getRecipientId());
            ps.setString(3, r.getRecipientName());
            ps.setString(4, r.getRecipientType().name());
            ps.setString(5, r.getPreferredFoodType());
            ps.setInt(6, r.getRequestedQuantity());
            ps.setInt(7, r.getFulfilledQuantity());
            ps.setInt(8, r.getUrgencyLevel());
            ps.setInt(9, r.getBeneficiaryCount());
            ps.setDouble(10, r.getDistanceKm());
            ps.setTimestamp(11, Timestamp.valueOf(r.getRequestedAt()));
            ps.setString(12, r.getStatus().name());
            ps.setString(13, r.getNotes());
            ps.executeUpdate();
        }
    }

    private void insertDistribution(Connection conn, Distribution d) throws SQLException {
        String sql = """
                INSERT INTO distributions (distribution_id, request_id, recipient_id, recipient_name,
                donation_id, food_item_id, food_item_name, food_type, donor_name, quantity, total_weight_kg,
                priority_score, strategy_used, volunteer_id, volunteer_name, status, created_at, assigned_at, delivered_at, notes)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, d.getDistributionId());
            ps.setString(2, d.getRequestId());
            ps.setString(3, d.getRecipientId());
            ps.setString(4, d.getRecipientName());
            ps.setString(5, d.getDonationId());
            ps.setString(6, d.getFoodItemId());
            ps.setString(7, d.getFoodItemName());
            ps.setString(8, d.getFoodType());
            ps.setString(9, d.getDonorName());
            ps.setInt(10, d.getQuantity());
            ps.setDouble(11, d.getTotalWeightKg());
            ps.setDouble(12, d.getPriorityScore());
            ps.setString(13, d.getStrategyUsed());
            ps.setString(14, d.getVolunteerId());
            ps.setString(15, d.getVolunteerName());
            ps.setString(16, d.getStatus().name());
            ps.setTimestamp(17, Timestamp.valueOf(d.getCreatedAt()));
            ps.setTimestamp(18, d.getAssignedAt() == null ? null : Timestamp.valueOf(d.getAssignedAt()));
            ps.setTimestamp(19, d.getDeliveredAt() == null ? null : Timestamp.valueOf(d.getDeliveredAt()));
            ps.setString(20, d.getNotes());
            ps.executeUpdate();
        }
    }

    private void insertRejected(Connection conn, RejectedFoodRecord r) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO rejected_food_logs (record_id, item_name, food_type, donor_name, quantity, reason, rejected_at) VALUES (?,?,?,?,?,?,?)")) {
            ps.setString(1, r.recordId());
            ps.setString(2, r.itemName());
            ps.setString(3, r.foodType());
            ps.setString(4, r.donorName());
            ps.setInt(5, r.quantity());
            ps.setString(6, r.reason());
            ps.setTimestamp(7, Timestamp.valueOf(r.rejectedAt()));
            ps.executeUpdate();
        }
    }

    private void upsertAppState(Connection conn, DistributionService svc) throws SQLException {
        Map<String, String> kvs = new LinkedHashMap<>();
        kvs.put("now", svc.getNow().toString());
        kvs.put("strategy", svc.getPriorityStrategy().getCode());
        kvs.put("userSeq", String.valueOf(svc.getUserSeq()));
        kvs.put("donationSeq", String.valueOf(svc.getDonationSeq()));
        kvs.put("itemSeq", String.valueOf(svc.getItemSeq()));
        kvs.put("requestSeq", String.valueOf(svc.getRequestSeq()));
        kvs.put("distributionSeq", String.valueOf(svc.getDistributionSeq()));
        kvs.put("rejectedSeq", String.valueOf(svc.getRejectedSeq()));

        String sql = "INSERT INTO app_state (config_key, config_value) VALUES (?,?) ON DUPLICATE KEY UPDATE config_value=VALUES(config_value)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<String, String> e : kvs.entrySet()) {
                ps.setString(1, e.getKey());
                ps.setString(2, e.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static boolean isTableEmpty(Connection conn, String table) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static int parseInt(String val, int fallback) {
        if (val == null) return fallback;
        try { return Integer.parseInt(val); } catch (NumberFormatException e) { return fallback; }
    }
}
