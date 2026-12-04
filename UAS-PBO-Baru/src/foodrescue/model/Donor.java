package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.LocalDateTime;

/**
 * INHERITANCE: Donor adalah restoran, hotel, atau supermarket penyumbang makanan berlebih.
 */
public class Donor extends User {
    private final DonorType donorType;
    private final String organizationName;
    private final double distanceKm;

    public Donor(String userId, String name, String email, String passwordHash,
                 String phone, String address, DonorType donorType,
                 String organizationName, double distanceKm, LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, phone, address, createdAt);
        if (donorType == null) throw new InvalidDataException("Jenis donor wajib diisi");
        if (distanceKm < 0) throw new InvalidDataException("Jarak lokasi donor tidak boleh negatif");
        this.donorType = donorType;
        this.organizationName = (organizationName == null || organizationName.isBlank())
                ? name.trim() : organizationName.trim();
        this.distanceKm = distanceKm;
    }

    @Override
    public Role getRole() {
        return Role.DONOR;
    }

    @Override
    public String getProfileSummary() {
        return donorType.getLabel() + " - " + organizationName;
    }

    public DonorType getDonorType() { return donorType; }
    public String getOrganizationName() { return organizationName; }
    public double getDistanceKm() { return distanceKm; }
}
