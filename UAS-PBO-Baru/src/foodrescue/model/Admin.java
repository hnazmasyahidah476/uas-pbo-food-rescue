package foodrescue.model;

import java.time.LocalDateTime;

/**
 * INHERITANCE: Admin mengelola validasi, pencocokan prioritas, dan penugasan relawan.
 */
public class Admin extends User {
    private final String department;

    public Admin(String userId, String name, String email, String passwordHash,
                 String phone, String address, String department, LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, phone, address, createdAt);
        this.department = (department == null || department.isBlank()) ? "Operasional Rescue" : department.trim();
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public String getProfileSummary() {
        return "Admin (" + department + ")";
    }

    public String getDepartment() {
        return department;
    }
}
