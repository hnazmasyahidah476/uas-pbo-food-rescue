package com.foodrescue.ui;

import com.foodrescue.exception.InvalidStatusException;
import com.foodrescue.model.Distribution;
import com.foodrescue.model.DistributionRequest;
import com.foodrescue.model.DistributionStatus;
import com.foodrescue.model.Donation;
import com.foodrescue.model.DonationStatus;
import com.foodrescue.model.FoodItem;
import com.foodrescue.model.Recipient;
import com.foodrescue.model.User;
import com.foodrescue.model.Volunteer;
import com.foodrescue.service.DistributionService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;

/** Layar Admin: pencocokan donasi, antrean prioritas, penugasan relawan, dan laporan. */
public class AdminFrame extends JFrame {
    private static final DateTimeFormatter FORMAT_TAMPIL =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JTabbedPane tab = new JTabbedPane();

    // Tab 1: Donasi
    private final DefaultTableModel modelDonasi =
            modelTabel("ID", "Donor", "Tanggal", "Isi Donasi", "Total", "Sisa", "Status");
    private final JTable tabelDonasi = new JTable(modelDonasi);
    private List<Donation> daftarDonasi = new ArrayList<>();

    // Tab 2: Antrean
    private final DefaultTableModel modelAntrean =
            modelTabel("No", "ID", "Penerima", "Diminta", "Urgensi", "Jiwa", "Jarak (km)", "Skor");
    private final JTable tabelAntrean = new JTable(modelAntrean);

    // Tab 3: Penugasan
    private final DefaultTableModel modelDistribusi =
            modelTabel("ID", "Penerima", "Donor", "Jumlah", "Status", "Relawan");
    private final JTable tabelDistribusi = new JTable(modelDistribusi);
    private List<Distribution> daftarDistribusi = new ArrayList<>();
    private final JComboBox<Volunteer> cbRelawan = new JComboBox<>();

    // Tab 4: Laporan
    private final JTextArea txtLaporan = new JTextArea();

    public AdminFrame() {
        setTitle("Smart Food Rescue - Admin");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 660);
        setLocationRelativeTo(null);
        susunTampilan();
        muatSemua();
    }

    private static DefaultTableModel modelTabel(String... kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void susunTampilan() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.add(buatHeader(), BorderLayout.NORTH);

        tab.addTab("Donasi & Pencocokan", buatTabDonasi());
        tab.addTab("Antrean Permintaan", bungkus(tabelAntrean));
        tab.addTab("Penugasan Relawan", buatTabPenugasan());
        tab.addTab("Laporan", buatTabLaporan());
        tab.addChangeListener(e -> muatSemua());
        root.add(tab, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 12, 24));

        User admin = AppContext.getUserAktif();
        JPanel kiri = new JPanel();
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.setBackground(Color.WHITE);
        kiri.add(UiHelper.judul("Halo, " + admin.getNama()));
        kiri.add(UiHelper.subjudul("Admin  |  kelola pencocokan dan pengantaran"));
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

    private JPanel bungkus(JTable tabel) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(12, 24, 16, 24));
        p.add(new JScrollPane(tabel), BorderLayout.CENTER);
        return p;
    }

    // ===== TAB 1: DONASI & PENCOCOKAN =====
    private JPanel buatTabDonasi() {
        JPanel p = bungkus(tabelDonasi);
        tabelDonasi.getColumnModel().getColumn(3).setPreferredWidth(300);

        JButton btnCocok = UiHelper.tombolUtama("Cocokkan Donasi Terpilih ke Antrean");
        btnCocok.addActionListener(e -> cocokkan());
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bawah.setBackground(Color.WHITE);
        bawah.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        bawah.add(btnCocok);
        p.add(bawah, BorderLayout.SOUTH);
        return p;
    }

    private void cocokkan() {
        int baris = tabelDonasi.getSelectedRow();
        if (baris < 0) {
            UiHelper.pesanError(this, "Pilih dulu satu donasi di tabel");
            return;
        }
        Donation d = daftarDonasi.get(baris);
        if (d.getStatus() == DonationStatus.HABIS) {
            UiHelper.pesanError(this, "Donasi " + d.getId() + " sudah habis disalurkan");
            return;
        }

        List<Distribution> hasil = AppContext.getService().cocokkan(d);
        if (hasil.isEmpty()) {
            UiHelper.pesanInfo(this, "Belum ada permintaan berstatus MENUNGGU untuk dicocokkan.");
            return;
        }
        AppContext.simpan();

        StringBuilder sb = new StringBuilder("Pencocokan berhasil:\n");
        for (Distribution dist : hasil) {
            sb.append("- ").append(dist.getId()).append(": ")
              .append(dist.getRequest().getRecipient().getNama()).append(" menerima ")
              .append(dist.getJumlahDisalurkan()).append(" unit\n");
        }
        sb.append("\nSisa stok donasi: ").append(d.getSisaStok());
        UiHelper.pesanInfo(this, sb.toString());
        muatSemua();
    }

    // ===== TAB 3: PENUGASAN RELAWAN =====
    private JPanel buatTabPenugasan() {
        JPanel p = bungkus(tabelDistribusi);

        JButton btnTugaskan = UiHelper.tombolUtama("Tugaskan Relawan");
        btnTugaskan.addActionListener(e -> tugaskan());
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bawah.setBackground(Color.WHITE);
        bawah.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        bawah.add(new JLabel("Relawan tersedia:"));
        bawah.add(cbRelawan);
        bawah.add(btnTugaskan);
        p.add(bawah, BorderLayout.SOUTH);
        return p;
    }

    private void tugaskan() {
        int baris = tabelDistribusi.getSelectedRow();
        if (baris < 0) {
            UiHelper.pesanError(this, "Pilih dulu satu pengantaran di tabel");
            return;
        }
        Distribution dist = daftarDistribusi.get(baris);
        if (dist.getVolunteer() != null) {
            UiHelper.pesanError(this, "Pengantaran ini sudah punya relawan: "
                    + dist.getVolunteer().getNama());
            return;
        }
        Volunteer v = (Volunteer) cbRelawan.getSelectedItem();
        if (v == null) {
            UiHelper.pesanError(this, "Tidak ada relawan yang tersedia");
            return;
        }

        try {
            AppContext.getService().tugaskanRelawan(dist, v);   // BR-08
            AppContext.simpan();
            UiHelper.pesanInfo(this, v.getNama() + " ditugaskan untuk " + dist.getId());
            muatSemua();
        } catch (InvalidStatusException e) {
            UiHelper.pesanError(this, e.getMessage());
        }
    }

    // ===== TAB 4: LAPORAN =====
    private JPanel buatTabLaporan() {
        txtLaporan.setEditable(false);
        txtLaporan.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        txtLaporan.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(12, 24, 16, 24));
        p.add(new JScrollPane(txtLaporan), BorderLayout.CENTER);
        return p;
    }

    // ===== MEMUAT DATA =====
    private void muatSemua() {
        DistributionService svc = AppContext.getService();

        // Donasi
        modelDonasi.setRowCount(0);
        daftarDonasi = svc.getDaftarDonasi();
        for (Donation d : daftarDonasi) {
            List<String> isi = new ArrayList<>();
            for (FoodItem item : d.getItems()) {
                isi.add(item.toString());
            }
            modelDonasi.addRow(new Object[]{d.getId(), d.getDonor().getNamaUsaha(),
                d.getTanggalDonasi().format(FORMAT_TAMPIL), String.join("; ", isi),
                d.getTotalJumlah(), d.getSisaStok(), d.getStatus()});
        }

        // Antrean prioritas
        modelAntrean.setRowCount(0);
        int no = 1;
        for (DistributionRequest r : svc.urutkanPermintaan()) {
            Recipient pn = r.getRecipient();
            modelAntrean.addRow(new Object[]{no++, r.getId(), pn.getNama(), r.getJumlahDiminta(),
                pn.getTingkatUrgensi(), pn.getJumlahJiwa(), pn.getJarakKm(),
                String.format("%.1f", svc.hitungSkor(r))});
        }

        // Pengantaran dan relawan
        modelDistribusi.setRowCount(0);
        daftarDistribusi = svc.getDaftarDistribusi();
        for (Distribution dist : daftarDistribusi) {
            modelDistribusi.addRow(new Object[]{dist.getId(),
                dist.getRequest().getRecipient().getNama(),
                dist.getDonation().getDonor().getNamaUsaha(), dist.getJumlahDisalurkan(),
                dist.getStatus(), dist.getVolunteer() == null ? "-" : dist.getVolunteer().getNama()});
        }
        cbRelawan.removeAllItems();
        for (User u : svc.getDaftarUser()) {
            if (u instanceof Volunteer && ((Volunteer) u).isTersedia()) {
                cbRelawan.addItem((Volunteer) u);
            }
        }

        muatLaporan(svc);
    }

    private void muatLaporan(DistributionService svc) {
        int donor = 0, penerima = 0, relawan = 0, admin = 0;
        for (User u : svc.getDaftarUser()) {
            switch (u.getRole()) {
                case "DONOR": donor++; break;
                case "PENERIMA": penerima++; break;
                case "RELAWAN": relawan++; break;
                default: admin++;
            }
        }
        int menunggu = 0, dipenuhi = 0;
        for (DistributionRequest r : svc.getDaftarPermintaan()) {
            if (DistributionRequest.MENUNGGU.equals(r.getStatus())) {
                menunggu++;
            } else {
                dipenuhi++;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("LAPORAN SMART FOOD RESCUE\n");
        sb.append("=========================\n\n");
        sb.append("Total makanan terselamatkan : ").append(svc.hitungTotalTerselamatkan())
          .append(" unit (pengantaran SELESAI)\n\n");
        sb.append("Pengguna : ").append(donor).append(" donor, ").append(penerima)
          .append(" penerima, ").append(relawan).append(" relawan, ").append(admin).append(" admin\n");
        sb.append("Donasi   : ").append(svc.getDaftarDonasi().size()).append("\n");
        sb.append("Permintaan: ").append(menunggu).append(" menunggu, ").append(dipenuhi)
          .append(" dipenuhi\n\n");
        sb.append("Pengantaran per status:\n");
        for (DistributionStatus s : DistributionStatus.values()) {
            int jumlah = 0;
            for (Distribution dist : svc.getDaftarDistribusi()) {
                if (dist.getStatus() == s) {
                    jumlah++;
                }
            }
            sb.append("  ").append(String.format("%-18s", s)).append(": ").append(jumlah).append("\n");
        }
        txtLaporan.setText(sb.toString());
        txtLaporan.setCaretPosition(0);
    }
}
