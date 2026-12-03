package com.foodrescue.ui;

import com.foodrescue.exception.ExpiredFoodException;
import com.foodrescue.model.CookedFood;
import com.foodrescue.model.Donation;
import com.foodrescue.model.Donor;
import com.foodrescue.model.FoodItem;
import com.foodrescue.model.FreshProduce;
import com.foodrescue.model.PackagedFood;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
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
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Layar Donor: mencatat donasi baru dan melihat riwayat donasi. */
public class DonorFrame extends JFrame {
    private static final DateTimeFormatter FORMAT_WAKTU =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter FORMAT_TAMPIL =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Donor donor;
    private final List<FoodItem> daftarItem = new ArrayList<>();

    // Form input
    private final JComboBox<String> cbJenis =
            new JComboBox<>(new String[]{"Matang", "Segar", "Kemasan"});
    private final JTextField txtNama = new JTextField(16);
    private final JTextField txtJumlah = new JTextField(6);
    private final JTextField txtSatuan = new JTextField(8);
    private final JTextField txtWaktu = new JTextField(16);
    private final JLabel lblPetunjuk = new JLabel();

    // Tabel daftar makanan yang akan didonasikan
    private final DefaultTableModel modelItem = new DefaultTableModel(
            new String[]{"Jenis", "Nama", "Jumlah", "Satuan", "Waktu / Kedaluwarsa"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabelItem = new JTable(modelItem);

    // Tabel riwayat donasi
    private final DefaultTableModel modelRiwayat = new DefaultTableModel(
            new String[]{"ID", "Tanggal", "Isi Donasi", "Total", "Tersalurkan", "Sisa", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabelRiwayat = new JTable(modelRiwayat);

    private final JTabbedPane tab = new JTabbedPane();

    public DonorFrame() {
        this.donor = (Donor) AppContext.getUserAktif();
        setTitle("Smart Food Rescue - Donor");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 640);
        setLocationRelativeTo(null);
        susunTampilan();
        aturPetunjukWaktu();
        muatRiwayat();
    }

    private void susunTampilan() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.add(buatHeader(), BorderLayout.NORTH);

        tab.addTab("Catat Donasi", buatTabCatat());
        tab.addTab("Riwayat Donasi", buatTabRiwayat());
        tab.addChangeListener(e -> muatRiwayat());
        root.add(tab, BorderLayout.CENTER);

        setContentPane(root);
    }

    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 12, 24));

        JPanel kiri = new JPanel();
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.setBackground(Color.WHITE);
        kiri.add(UiHelper.judul("Halo, " + donor.getNama()));
        kiri.add(UiHelper.subjudul(donor.getNamaUsaha() + "  |  Donor"));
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

    // ===== TAB 1: CATAT DONASI =====
    private JPanel buatTabCatat() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 24, 16, 24));

        // Form input
        JPanel atas = new JPanel();
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBackground(Color.WHITE);

        JPanel baris1 = barisBaru();
        baris1.add(UiHelper.kolom("Jenis Makanan", cbJenis));
        baris1.add(UiHelper.kolom("Nama Makanan", txtNama));
        baris1.add(UiHelper.kolom("Jumlah", txtJumlah));
        baris1.add(UiHelper.kolom("Satuan (porsi / kg / pcs)", txtSatuan));

        JPanel baris2 = barisBaru();
        baris2.add(UiHelper.kolom("Waktu dibuat / Tanggal kedaluwarsa", txtWaktu));
        JButton btnTambah = UiHelper.tombolSekunder("+ Tambah ke Daftar");
        btnTambah.addActionListener(e -> tambahItem());
        baris2.add(btnTambah);

        JPanel baris3 = barisBaru();
        lblPetunjuk.setForeground(Color.GRAY);
        baris3.add(lblPetunjuk);

        atas.add(baris1);
        atas.add(baris2);
        atas.add(baris3);
        cbJenis.addActionListener(e -> aturPetunjukWaktu());

        panel.add(atas, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabelItem), BorderLayout.CENTER);

        // Tombol bawah
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bawah.setBackground(Color.WHITE);
        JButton btnHapus = UiHelper.tombolSekunder("Hapus Item Terpilih");
        btnHapus.addActionListener(e -> hapusItem());
        JButton btnSimpan = UiHelper.tombolUtama("Simpan Donasi");
        btnSimpan.addActionListener(e -> simpanDonasi());
        bawah.add(btnHapus);
        bawah.add(btnSimpan);
        panel.add(bawah, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel barisBaru() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setBackground(Color.WHITE);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    /** Mengubah isi bawaan dan petunjuk kolom waktu sesuai jenis makanan. */
    private void aturPetunjukWaktu() {
        String jenis = (String) cbJenis.getSelectedItem();
        if (jenis.equals("Kemasan")) {
            txtWaktu.setText(LocalDate.now().plusMonths(1).toString());
            lblPetunjuk.setText("Kemasan: isi tanggal kedaluwarsa (yyyy-MM-dd). "
                    + "Layak selama belum lewat tanggal tersebut.");
        } else if (jenis.equals("Matang")) {
            txtWaktu.setText(LocalDateTime.now().format(FORMAT_WAKTU));
            lblPetunjuk.setText("Matang: isi waktu makanan dibuat (yyyy-MM-dd HH:mm). "
                    + "Layak maksimal 4 jam sejak dibuat.");
        } else {
            txtWaktu.setText(LocalDateTime.now().format(FORMAT_WAKTU));
            lblPetunjuk.setText("Segar: isi waktu pencatatan (yyyy-MM-dd HH:mm). "
                    + "Layak maksimal 24 jam sejak dicatat.");
        }
    }

    private void tambahItem() {
        String nama = txtNama.getText().trim();
        String satuan = txtSatuan.getText().trim();
        if (nama.isEmpty() || satuan.isEmpty()) {
            UiHelper.pesanError(this, "Nama makanan dan satuan wajib diisi");
            return;
        }

        int jumlah;
        try {
            jumlah = Integer.parseInt(txtJumlah.getText().trim());
        } catch (NumberFormatException e) {
            UiHelper.pesanError(this, "Jumlah harus berupa angka bulat");
            return;
        }

        String jenis = (String) cbJenis.getSelectedItem();
        String waktu = txtWaktu.getText().trim();
        try {
            FoodItem item;
            if (jenis.equals("Kemasan")) {
                item = new PackagedFood(nama, jumlah, satuan, LocalDate.parse(waktu));
            } else {
                LocalDateTime w = LocalDateTime.parse(waktu, FORMAT_WAKTU);
                item = jenis.equals("Matang")
                        ? new CookedFood(nama, jumlah, satuan, w)
                        : new FreshProduce(nama, jumlah, satuan, w);
            }
            daftarItem.add(item);
            modelItem.addRow(new Object[]{item.getJenis(), item.getNama(),
                item.getJumlah(), item.getSatuan(), waktu});
            txtNama.setText("");
            txtJumlah.setText("");
            txtNama.requestFocus();
        } catch (DateTimeParseException e) {
            UiHelper.pesanError(this, jenis.equals("Kemasan")
                    ? "Format tanggal salah. Contoh: 2026-12-31"
                    : "Format waktu salah. Contoh: 2026-12-03 14:30");
        } catch (IllegalArgumentException e) {
            UiHelper.pesanError(this, e.getMessage());
        }
    }

    private void hapusItem() {
        int baris = tabelItem.getSelectedRow();
        if (baris < 0) {
            UiHelper.pesanError(this, "Pilih dulu item yang ingin dihapus");
            return;
        }
        daftarItem.remove(baris);
        modelItem.removeRow(baris);
    }

    private void simpanDonasi() {
        if (daftarItem.isEmpty()) {
            UiHelper.pesanError(this, "Tambahkan minimal satu makanan ke daftar");
            return;
        }

        Donation d = donor.buatDonasi();
        for (FoodItem item : daftarItem) {
            d.tambahItem(item);
        }

        try {
            AppContext.getService().catatDonasi(d);   // validasi kelayakan (BR-01 s.d. BR-04)
            AppContext.simpan();
            UiHelper.pesanInfo(this, "Donasi " + d.getId() + " berhasil dicatat ("
                    + d.getTotalJumlah() + " unit).");
            daftarItem.clear();
            modelItem.setRowCount(0);
            tab.setSelectedIndex(1);   // pindah ke riwayat, otomatis dimuat ulang
        } catch (ExpiredFoodException e) {
            UiHelper.pesanError(this, e.getMessage());
        } catch (IllegalArgumentException e) {
            UiHelper.pesanError(this, e.getMessage());
        }
    }

    // ===== TAB 2: RIWAYAT DONASI =====
    private JPanel buatTabRiwayat() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 24, 16, 24));
        tabelRiwayat.getColumnModel().getColumn(2).setPreferredWidth(320);
        panel.add(new JScrollPane(tabelRiwayat), BorderLayout.CENTER);
        return panel;
    }

    private void muatRiwayat() {
        modelRiwayat.setRowCount(0);
        for (Donation d : AppContext.getService().getDaftarDonasi()) {
            if (d.getDonor() != donor) {
                continue;
            }
            List<String> isi = new ArrayList<>();
            for (FoodItem item : d.getItems()) {
                isi.add(item.toString());
            }
            modelRiwayat.addRow(new Object[]{d.getId(),
                d.getTanggalDonasi().format(FORMAT_TAMPIL), String.join("; ", isi),
                d.getTotalJumlah(), d.getJumlahTersalurkan(), d.getSisaStok(), d.getStatus()});
        }
    }
}
