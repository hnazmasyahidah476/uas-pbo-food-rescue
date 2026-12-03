package com.foodrescue.ui;

import com.foodrescue.model.Admin;
import com.foodrescue.model.Donor;
import com.foodrescue.model.Recipient;
import com.foodrescue.model.User;
import com.foodrescue.model.Volunteer;
import javax.swing.JOptionPane;

/** Mengarahkan pengguna ke halaman sesuai perannya (NFR-04). */
public class Router {
    public static void buka(User u) {
        if (u instanceof Donor) {
            new DonorFrame().setVisible(true);
            return;
        }
        if (u instanceof Admin) {
            new AdminFrame().setVisible(true);
            return;
        }
        if (u instanceof Recipient) {
            new RecipientFrame().setVisible(true);
            return;
        }
        if (u instanceof Volunteer) {
            new VolunteerFrame().setVisible(true);
            return;
        }
        // Cadangan jika ada peran yang belum punya layar: halaman peran lain dibuat pada langkah berikutnya.
        JOptionPane.showMessageDialog(null,
                "Login berhasil sebagai " + u.getRole() + ": " + u.getNama()
                + "\n(Halaman " + u.getRole() + " dibuat di langkah berikutnya)");
        new LoginFrame().setVisible(true);
    }
}
