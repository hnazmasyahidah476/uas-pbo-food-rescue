package com.foodrescue.ui;

import com.foodrescue.exception.InvalidStatusException;
import com.foodrescue.model.Distribution;
import com.foodrescue.model.DistributionStatus;
import com.foodrescue.model.Volunteer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Layar Relawan: melihat tugas pengantaran dan memperbarui statusnya. */
public class VolunteerFrame extends JFrame {
    private static final DateTimeFormatter FORMAT_TAMPIL =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Volunteer relawan;
    private final JLabel lblKetersediaan = new JLabel();
    private final DefaultTableModel modelTugas = new DefaultTableModel(
            new String[]{"ID", "Penerima", "Ambil dari", "Alamat Donor", "Jumlah", "Status", "Update Terakhir"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabelTugas = new JTable(modelTugas);
    private List<Distribution> daftarTugas = new ArrayList<>();

    public VolunteerFrame() {
        this.relawan = (Volunteer) AppContext.getUserAktif();
        setTitle("Smart Food Rescue - Relawan");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 640);
        setLocationRelativeTo(null);
        susunTampilan();
        muatTugas();
    }

    private void susunTampilan() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.add(buatHeader(), BorderLayout.NORTH);

        JPanel tengah = new JPanel(new BorderLayout(0, 12));
        tengah.setBackground(Color.WHITE);
        tengah.setBorder(BorderFactory.createEmptyBorder(8, 24, 16, 24));
        tengah.add(UiHelper.judul("Tugas Pengantaran Saya"), BorderLayout.NORTH);
        tengah.add(new JScrollPane(tabelTugas), BorderLayout.CENTER);

        JButton btnUpdate = UiHelper.tombolUtama("Perbarui ke Status Berikutnya");
        btnUpdate.addActionListener(e -> perbaruiStatus());
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bawah.setBackground(Color.WHITE);
        bawah.add(new JLabel("Urutan status: MENUNGGU_RELAWAN > DIAMBIL > DALAM_PERJALANAN > SELESAI"));
        bawah.add(btnUpdate);
        tengah.add(bawah, BorderLayout.SOUTH);

        root.add(tengah, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 12, 24));

        JPanel kiri = new JPanel();
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.setBackground(Color.WHITE);
        kiri.add(UiHelper.judul("Halo, " + relawan.getNama()));
        kiri.add(UiHelper.subjudul("Relawan  |  kendaraan: " + relawan.getKendaraan()));
        lblKetersediaan.setAlignmentX(LEFT_ALIGNMENT);
        kiri.add(lblKetersediaan);
        header.add(kiri, BorderLayout.WEST);

        JButton btnLogout = UiHelper.tombolSekunder("Logout");
        btnLogout.addActionListener(e -> {
            AppContext.setUserAktif(null);
            dispose();
            new LoginFrame().setVisible(true);
        });
        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        kanan.setBackground(Color.WHITE);
        kanan.add(btnLogout);
        header.add(kanan, BorderLayout.EAST);
        return header;
    }

    private void muatTugas() {
        modelTugas.setRowCount(0);
        daftarTugas = AppContext.getService().getDistribusiRelawan(relawan);
        for (Distribution d : daftarTugas) {
            modelTugas.addRow(new Object[]{d.getId(), d.getRequest().getRecipient().getNama(),
                d.getDonation().getDonor().getNamaUsaha(), d.getDonation().getDonor().getAlamat(),
                d.getJumlahDisalurkan(), d.getStatus(), d.getWaktuUpdate().format(FORMAT_TAMPIL)});
        }
        lblKetersediaan.setText(relawan.isTersedia()
                ? "Status: tersedia (belum ada tugas aktif)"
                : "Status: sedang bertugas");
        lblKetersediaan.setForeground(relawan.isTersedia() ? UiHelper.HIJAU : Color.GRAY);
    }

    private void perbaruiStatus() {
        int baris = tabelTugas.getSelectedRow();
        if (baris < 0) {
            UiHelper.pesanError(this, "Pilih dulu satu tugas di tabel");
            return;
        }
        Distribution d = daftarTugas.get(baris);
        DistributionStatus[] semua = DistributionStatus.values();
        int berikut = d.getStatus().ordinal() + 1;
        if (berikut >= semua.length) {
            UiHelper.pesanError(this, "Pengantaran " + d.getId() + " sudah SELESAI");
            return;
        }

        try {
            AppContext.getService().perbaruiStatus(d, semua[berikut]);
            AppContext.simpan();
            UiHelper.pesanInfo(this, d.getId() + " sekarang berstatus " + d.getStatus());
            muatTugas();
        } catch (InvalidStatusException e) {
            UiHelper.pesanError(this, e.getMessage());
        }
    }
}
