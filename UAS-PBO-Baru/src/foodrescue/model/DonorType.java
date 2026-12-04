package foodrescue.model;

public enum DonorType {
    RESTAURANT("Restoran"),
    HOTEL("Hotel"),
    SUPERMARKET("Supermarket");

    private final String label;

    DonorType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
