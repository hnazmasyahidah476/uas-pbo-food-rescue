package com.foodrescue.ui;

import com.foodrescue.model.Donor;
import com.foodrescue.model.Recipient;
import com.foodrescue.model.User;
import com.foodrescue.model.Volunteer;
import com.foodrescue.util.IdGenerator;
import java.awt.CardLayout;
import java.awt.Color;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

public class RegisterFrame extends JFrame {
    private final JTextField txtNama = new JTextField(20);
    private final JTextField txtUsername = new JTextField(20);
    private final JPasswordField txtPassword = new JPasswordField(20);
    private final JComboBox<String> cbPeran =
            new JComboBox<>(new String[]{"Donor", "Penerima", "Relawan"});

    private final CardLayout kartu = new CardLayout();
    private final JPanel panelKhusus = new JPanel(kartu);

    // Donor
    private final JTextField txtNamaUsaha = new JTextField(20);
    private final JTextField txtAlamat = new JTextField(20);
    // Penerima
    private final JTextField txtJumlahJiwa = new JTextField(20);
    private final JComboBox<Integer> cbUrgensi = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});
    private final JTextField txtJarak = new JTextField(20);
    // Relawan
    private final JTextField txtKendaraan = new JTextField(20);

    public RegisterFrame() {
        setTitle("Smart Food Rescue - Daftar Akun Baru");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(440, 680);
        setLocationRelativeTo(null);
        susunTampilan();
    }

    private void susunTampilan() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 40, 24, 40));

        panel.add(UiHelper.judul("Daftar Akun Baru"));
        panel.add(UiHelper.subjudul("Isi data diri sesuai peran Anda"));
        panel.add(Box.createVerticalStrut(16));

        panel.add(UiHelper.kolom("Nama Lengkap", txtNama));
        panel.add(UiHelper.kolom("Username", txtUsername));
        panel.add(UiHelper.kolom("Password", txtPassword));
        panel.add(UiHelper.kolom("Peran", cbPeran));

        // Data tambahan berubah sesuai peran (CardLayout)
        panelKhusus.setBackground(Color.WHITE);
        panelKhusus.add(kartuDonor(), "Donor");
        panelKhusus.add(kartuPenerima(), "Penerima");
        panelKhusus.add(kartuRelawan(), "Relawan");
        panelKhusus.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(panelKhusus);
        cbPeran.addActionListener(e -> kartu.show(panelKhusus, (String) cbPeran.getSelectedItem()));

        panel.add(Box.createVerticalStrut(16));
        JButton btnDaftar = UiHelper.tombolUtama("Daftar");
        btnDaftar.addActionListener(e -> prosesDaftar());
        panel.add(btnDaftar);
        panel.add(Box.createVerticalStrut(8));

        JButton btnKembali = UiHelper.tombolSekunder("Kembali ke Login");
        btnKembali.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        panel.add(btnKembali);

        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(null);
        setContentPane(scroll);
    }

    private JPanel kartuDonor() {
        JPanel p = baru();
        p.add(UiHelper.kolom("Nama Usaha", txtNamaUsaha));
        p.add(UiHelper.kolom("Alamat", txtAlamat));
        return p;
    }

    private JPanel kartuPenerima() {
        JPanel p = baru();
        p.add(UiHelper.kolom("Jumlah Jiwa", txtJumlahJiwa));
        p.add(UiHelper.kolom("Tingkat Urgensi (1 = rendah, 5 = sangat mendesak)", cbUrgensi));
        p.add(UiHelper.kolom("Jarak dari Lokasi Donor (km)", txtJarak));
        return p;
    }

    private JPanel kartuRelawan() {
        JPanel p = baru();
        p.add(UiHelper.kolom("Jenis Kendaraan", txtKendaraan));
        return p;
    }

    private JPanel baru() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        return p;
    }

    private void prosesDaftar() {
        String nama = txtNama.getText().trim();
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (nama.isEmpty() || username.isEmpty() || password.isEmpty()) {
            UiHelper.pesanError(this, "Nama, username, dan password wajib diisi");
            return;
        }
        if (password.length() < 4) {
            UiHelper.pesanError(this, "Password minimal 4 karakter");
            return;
        }

        String peran = (String) cbPeran.getSelectedItem();
        User baru;
        try {
            if (peran.equals("Donor")) {
                String usaha = txtNamaUsaha.getText().trim();
                if (usaha.isEmpty()) {
                    UiHelper.pesanError(this, "Nama usaha wajib diisi");
                    return;
                }
                baru = new Donor(IdGenerator.next("USR"), nama, username, password,
                        usaha, txtAlamat.getText().trim());
            } else if (peran.equals("Penerima")) {
                int jiwa = Integer.parseInt(txtJumlahJiwa.getText().trim());
                double jarak = Double.parseDouble(txtJarak.getText().trim().replace(',', '.'));
                baru = new Recipient(IdGenerator.next("USR"), nama, username, password,
                        jiwa, (Integer) cbUrgensi.getSelectedItem(), jarak);
            } else {
                String kendaraan = txtKendaraan.getText().trim();
                if (kendaraan.isEmpty()) {
                    UiHelper.pesanError(this, "Jenis kendaraan wajib diisi");
                    return;
                }
                baru = new Volunteer(IdGenerator.next("USR"), nama, username, password, kendaraan);
            }

            AppContext.getService().daftarkanUser(baru);
            AppContext.simpan();
            UiHelper.pesanInfo(this, "Pendaftaran berhasil. Silakan login.");
            dispose();
            new LoginFrame().setVisible(true);

        } catch (NumberFormatException e) {
            UiHelper.pesanError(this, "Jumlah jiwa dan jarak harus berupa angka");
        } catch (IllegalArgumentException e) {
            UiHelper.pesanError(this, e.getMessage());
        }
    }
}
