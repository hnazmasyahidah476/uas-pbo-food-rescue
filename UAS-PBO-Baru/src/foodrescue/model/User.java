package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * ABSTRACTION & ENCAPSULATION:
 * Kelas abstrak User merepresentasikan seluruh aktor sistem (Admin, Donor, Recipient, Volunteer).
 */
public abstract class User {
    private final String userId;
    private String name;
    private final String email;
    private String passwordHash;
    private String phone;
    private String address;
    private final LocalDateTime createdAt;

    protected User(String userId, String name, String email, String passwordHash,
                   String phone, String address, LocalDateTime createdAt) {
        requireText(userId, "User ID");
        requireText(name, "Nama");
        requireText(email, "Email");
        requireText(passwordHash, "Password");
        this.userId = userId.trim();
        this.name = name.trim();
        this.email = email.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.phone = phone == null ? "-" : phone.trim();
        this.address = address == null ? "-" : address.trim();
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    protected static void requireText(String val, String label) {
        if (val == null || val.isBlank()) {
            throw new InvalidDataException(label + " wajib diisi");
        }
    }

    public abstract Role getRole();

    public abstract String getProfileSummary();

    public String getRoleLabel() {
        return getRole().getLabel();
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setName(String name) {
        requireText(name, "Nama");
        this.name = name.trim();
    }

    public void setPhone(String phone) {
        this.phone = phone == null ? "-" : phone.trim();
    }

    public void setAddress(String address) {
        this.address = address == null ? "-" : address.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return userId.equals(other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }
}
