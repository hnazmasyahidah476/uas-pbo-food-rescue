package com.foodrescue.model;

import com.foodrescue.exception.InvalidStatusException;
import java.time.LocalDateTime;

public class Distribution implements java.io.Serializable {
    private String id;
    private Donation donation;
    private DistributionRequest request;
    private Volunteer volunteer;      // null sampai relawan ditugaskan
    private int jumlahDisalurkan;
    private DistributionStatus status;
    private LocalDateTime waktuUpdate;

    public Distribution(String id, Donation donation, DistributionRequest request,
                        int jumlahDisalurkan) {
        this.id = id;
        this.donation = donation;
        this.request = request;
        this.jumlahDisalurkan = jumlahDisalurkan;
        this.status = DistributionStatus.MENUNGGU_RELAWAN;
        this.waktuUpdate = LocalDateTime.now();
    }

    /** BR-08: satu relawan hanya boleh punya satu pengantaran aktif. */
    public void tugaskan(Volunteer v) throws InvalidStatusException {
        if (!v.isTersedia()) {
            throw new InvalidStatusException(v.getNama() + " sedang menangani pengantaran lain");
        }
        this.volunteer = v;
        v.setTersedia(false);
        this.waktuUpdate = LocalDateTime.now();
    }

    /** Status hanya boleh maju satu tahap sesuai urutan enum. */
    public void updateStatus(DistributionStatus baru) throws InvalidStatusException {
        if (volunteer == null) {
            throw new InvalidStatusException("Relawan belum ditugaskan");
        }
        if (baru.ordinal() != status.ordinal() + 1) {
            throw new InvalidStatusException(
                    "Urutan status tidak valid: " + status + " ke " + baru);
        }
        this.status = baru;
        this.waktuUpdate = LocalDateTime.now();
        if (baru == DistributionStatus.SELESAI) {
            volunteer.setTersedia(true);
        }
    }

    public String getId() { return id; }
    public Donation getDonation() { return donation; }
    public DistributionRequest getRequest() { return request; }
    public Volunteer getVolunteer() { return volunteer; }
    public int getJumlahDisalurkan() { return jumlahDisalurkan; }
    public DistributionStatus getStatus() { return status; }
    public LocalDateTime getWaktuUpdate() { return waktuUpdate; }

    @Override
    public String toString() {
        return id + " | " + request.getRecipient().getNama() + " | "
                + jumlahDisalurkan + " | " + status;
    }
}
