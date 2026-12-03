package com.foodrescue;

import com.foodrescue.ui.LoginFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Titik masuk aplikasi: membuka layar Login. */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // pakai tampilan bawaan jika gagal
        }
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
