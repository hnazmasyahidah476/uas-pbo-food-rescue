package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.LocalDateTime;

/**
 * INHERITANCE: Recipient adalah penerima bantuan (panti asuhan, komunitas, atau individu).
 */
public class Recipient extends User {
    private final RecipientType recipientType;
    private final int beneficiaryCount;
    private final double distanceKm;

    public Recipient(String userId, String name, String email, String passwordHash,
                     String phone, String address, RecipientType recipientType,
                     int beneficiaryCount, double distanceKm, LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, phone, address, createdAt);
        if (recipientType == null) throw new InvalidDataException("Jenis penerima wajib diisi");
        if (beneficiaryCount <= 0) throw new InvalidDataException("Jumlah jiwa penerima harus > 0");
        if (distanceKm < 0) throw new InvalidDataException("Jarak penerima tidak boleh negatif");
        this.recipientType = recipientType;
        this.beneficiaryCount = beneficiaryCount;
        this.distanceKm = distanceKm;
    }

    @Override
    public Role getRole() {
        return Role.RECIPIENT;
    }

    @Override
    public String getProfileSummary() {
        return recipientType.getLabel() + " (" + beneficiaryCount + " jiwa, " + String.format("%.1f", distanceKm) + " km)";
    }

    public RecipientType getRecipientType() { return recipientType; }
    public int getBeneficiaryCount() { return beneficiaryCount; }
    public double getDistanceKm() { return distanceKm; }
}
