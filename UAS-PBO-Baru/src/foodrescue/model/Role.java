package foodrescue.model;

/**
 * Peran aktor dalam sistem Smart Food Rescue & Distribution (RBAC).
 */
public enum Role {
    ADMIN("Admin"),
    DONOR("Donor"),
    RECIPIENT("Penerima"),
    VOLUNTEER("Relawan");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
