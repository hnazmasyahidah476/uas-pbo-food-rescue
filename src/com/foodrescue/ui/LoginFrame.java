package com.foodrescue.ui;

import com.foodrescue.model.User;
import java.awt.Color;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class LoginFrame extends JFrame {
    private final JTextField txtUsername = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final JComboBox<String> cbPeran =
            new JComboBox<>(new String[]{"Admin", "Donor", "Penerima", "Relawan"});

    public LoginFrame() {
        setTitle("Smart Food Rescue - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 500);
        setLocationRelativeTo(null);
        setResizable(false);
        susunTampilan();
    }

    private void susunTampilan() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(32, 40, 24, 40));

        panel.add(UiHelper.judul("Smart Food Rescue"));
        panel.add(UiHelper.subjudul("Siap masuk untuk menyalurkan"));
        panel.add(Box.createVerticalStrut(24));

        panel.add(UiHelper.kolom("Username", txtUsername));
        panel.add(UiHelper.kolom("Password", txtPassword));
        panel.add(UiHelper.kolom("Peran", cbPeran));
        panel.add(Box.createVerticalStrut(16));

        JButton btnLogin = UiHelper.tombolUtama("Login");
        btnLogin.addActionListener(e -> prosesLogin());
        panel.add(btnLogin);
        panel.add(Box.createVerticalStrut(8));

        JButton btnDaftar = UiHelper.tombolTeks("Belum punya akun? Daftar");
        btnDaftar.addActionListener(e -> {
            dispose();
            new RegisterFrame().setVisible(true);
        });
        panel.add(btnDaftar);

        getRootPane().setDefaultButton(btnLogin);   // tekan Enter = Login
        setContentPane(panel);
    }

    private void prosesLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            UiHelper.pesanError(this, "Username dan password wajib diisi");
            return;
        }

        User u = AppContext.getService().login(username, password);
        if (u == null) {
            UiHelper.pesanError(this, "Username atau password salah");
            return;
        }

        String peran = cbPeran.getSelectedItem().toString().toUpperCase();
        if (!u.getRole().equals(peran)) {
            UiHelper.pesanError(this, "Akun ini bukan berperan sebagai "
                    + cbPeran.getSelectedItem());
            return;
        }

        AppContext.setUserAktif(u);
        dispose();
        Router.buka(u);
    }
}
