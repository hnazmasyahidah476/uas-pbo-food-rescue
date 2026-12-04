package foodrescue.model;

public enum RequestStatus {
    OPEN("Menunggu Penyaluran"),
    PARTIALLY_FULFILLED("Terpenuhi Sebagian"),
    FULFILLED("Terpenuhi"),
    CANCELLED("Dibatalkan");

    private final String label;

    RequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
