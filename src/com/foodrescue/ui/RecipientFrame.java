package com.foodrescue.ui;

import com.foodrescue.model.Distribution;
import com.foodrescue.model.DistributionRequest;
import com.foodrescue.model.Recipient;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Layar Penerima: mengajukan permintaan makanan dan memantau statusnya. */
public class RecipientFrame extends JFrame {
    private static final DateTimeFormatter FORMAT_TAMPIL =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Recipient penerima;
    private final JTextField txtJumlah = new JTextField(10);
    private final JTabbedPane tab = new JTabbedPane();

    private final DefaultTableModel modelRiwayat = new DefaultTableModel(
            new String[]{"ID", "Tanggal", "Jumlah Diminta", "Skor Prioritas", "Status", "Relawan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabelRiwayat = new JTable(modelRiwayat);

    public RecipientFrame() {
        this.penerima = (Recipient) AppContext.getUserAktif();
        setTitle("Smart Food Rescue - Penerima");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 640);
        setLocationRelativeTo(null);
        susunTampilan();
        muatRiwayat();
    }

    private void susunTampilan() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.add(buatHeader(), BorderLayout.NORTH);

        tab.addTab("Ajukan Permintaan", buatTabAjukan());
        tab.addTab("Permintaan Saya", buatTabRiwayat());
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
        kiri.add(UiHelper.judul("Halo, " + penerima.getNama()));
        kiri.add(UiHelper.subjudul("Penerima  |  " + penerima.getJumlahJiwa() + " jiwa  |  urgensi "
                + penerima.getTingkatUrgensi() + "  |  jarak " + penerima.getJarakKm() + " km"));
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

    // ===== TAB 1: AJUKAN PERMINTAAN =====
    private JPanel buatTabAjukan() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        panel.add(UiHelper.judul("Ajukan Permintaan Makanan"));
        panel.add(UiHelper.subjudul("Permintaan Anda masuk antrean dan diprioritaskan oleh sistem."));
        panel.add(Box.createVerticalStrut(20));
        panel.add(UiHelper.kolom("Jumlah makanan yang dibutuhkan (porsi / unit)", txtJumlah));
        panel.add(Box.createVerticalStrut(12));

        JButton btnAjukan = UiHelper.tombolUtama("Ajukan Permintaan");
        btnAjukan.addActionListener(e -> ajukan());
        panel.add(btnAjukan);
        getRootPane().setDefaultButton(btnAjukan);
        panel.add(Box.createVerticalGlue());

        JPanel pembungkus = new JPanel(new BorderLayout());
        pembungkus.setBackground(Color.WHITE);
        pembungkus.add(panel, BorderLayout.NORTH);
        return pembungkus;
    }

    private void ajukan() {
        int jumlah;
        try {
            jumlah = Integer.parseInt(txtJumlah.getText().trim());
        } catch (NumberFormatException e) {
            UiHelper.pesanError(this, "Jumlah harus berupa angka bulat");
            return;
        }

        try {
            DistributionRequest req = penerima.ajukanPermintaan(jumlah);
            AppContext.getService().ajukanPermintaan(req);
            AppContext.simpan();
            UiHelper.pesanInfo(this, "Permintaan " + req.getId() + " berhasil diajukan ("
                    + jumlah + " unit).");
            txtJumlah.setText("");
            tab.setSelectedIndex(1);   // pindah ke daftar, otomatis dimuat ulang
        } catch (IllegalArgumentException e) {
            UiHelper.pesanError(this, e.getMessage());
        }
    }

    // ===== TAB 2: PERMINTAAN SAYA =====
    private JPanel buatTabRiwayat() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 24, 16, 24));
        panel.add(new JScrollPane(tabelRiwayat), BorderLayout.CENTER);
        return panel;
    }

    private void muatRiwayat() {
        modelRiwayat.setRowCount(0);
        for (DistributionRequest req : AppContext.getService().getDaftarPermintaan()) {
            if (req.getRecipient() != penerima) {
                continue;
            }
            String status = req.getStatus();
            String relawan = "-";
            for (Distribution dist : AppContext.getService().getDaftarDistribusi()) {
                if (dist.getRequest() == req) {
                    status = dist.getStatus().toString();
                    if (dist.getVolunteer() != null) {
                        relawan = dist.getVolunteer().getNama();
                    }
                }
            }
            modelRiwayat.addRow(new Object[]{req.getId(),
                req.getTanggalRequest().format(FORMAT_TAMPIL), req.getJumlahDiminta(),
                String.format("%.1f", AppContext.getService().hitungSkor(req)), status, relawan});
        }
    }
}
