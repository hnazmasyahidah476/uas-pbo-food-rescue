package foodrescue.model;

public enum DistributionStatus {
    PENDING("Menunggu Kurir"),
    ASSIGNED("Kurir Ditugaskan"),
    IN_TRANSIT("Dalam Pengantaran"),
    DELIVERED("Tersalurkan"),
    CANCELLED("Dibatalkan");

    private final String label;

    DistributionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
