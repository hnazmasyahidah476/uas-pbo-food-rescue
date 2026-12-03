package com.foodrescue.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public class UiHelper extends JFrame {

    private static final Color GREEN_PRIMARY = new Color(0x387643);
    private static final Color GREEN_HOVER = new Color(0x2B5E34);
    private static final Color SAGE_BG = new Color(0xEDF3ED);
    private static final Color SAGE_ACTIVE = new Color(0xD3E3D5);
    private static final Color SAGE_WAVE = new Color(0xDCE8DD);
    private static final Color CARD_WHITE = Color.WHITE;
    private static final Color TEXT_DARK = new Color(0x1E2923);
    private static final Color TEXT_MUTED = new Color(0x6B7B70);
    private static final Color BORDER_SOFT = new Color(0xDCE5DD);
    private static final Color BTN_LIGHT = new Color(0xEEF3EE);
    private static final Color BTN_LIGHT_HOVER = new Color(0xE1EAE1);

    private static final Font FONT_BRAND = new Font("SansSerif", Font.BOLD, 22);
    private static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 24);
    private static final Font FONT_SUBTITLE = new Font("SansSerif", Font.PLAIN, 13);
    private static final Font FONT_LABEL = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FONT_INPUT = new Font("SansSerif", Font.PLAIN, 13);
    private static final Font FONT_BUTTON = new Font("SansSerif", Font.BOLD, 13);

    private final List<User> users = new ArrayList<>();
    private final List<Donation> donations = new ArrayList<>();
    private User currentUser;
    private final JPanel rootContainer = new JPanel(new CardLayout());

    public UiHelper() {
        setTitle("Smart Food Rescue");
        setSize(1150, 720);
        setMinimumSize(new Dimension(980, 640));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        rootContainer.setBackground(CARD_WHITE);
        add(rootContainer);
        initDefaultUsers();
        tampilkanLogin();
    }

    private void initDefaultUsers() {
        users.add(new User("Admin Smart Food", "admin", "admin123", "Admin", "Kantor Pusat Food Rescue"));
        users.add(new User("Salwa Salsabila", "salwa", "12345", "Donor", "PT Cicak Cicak di Dinding"));
    }

    private void tampilkanLogin() {
        JPanel wrapper = new JPanel(new GridLayout(1, 2));
        wrapper.setBackground(CARD_WHITE);

        JPanel panelKiri = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SAGE_BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(SAGE_WAVE);
                g2.fillOval(-80, getHeight() - 160, 380, 260);
                g2.fillOval(180, getHeight() - 110, 420, 220);
                g2.dispose();
            }
        };
        panelKiri.setLayout(new BoxLayout(panelKiri, BoxLayout.Y_AXIS));
        panelKiri.setBorder(BorderFactory.createEmptyBorder(185, 40, 40, 40));

        JLabel brandTitle = new JLabel("Smart Food Rescue");
        brandTitle.setFont(FONT_BRAND);
        brandTitle.setForeground(TEXT_DARK);
        brandTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel brandSub = new JLabel("Siap masuk untuk menyalurkan");
        brandSub.setFont(FONT_SUBTITLE);
        brandSub.setForeground(TEXT_MUTED);
        brandSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        panelKiri.add(brandTitle);
        panelKiri.add(Box.createVerticalStrut(6));
        panelKiri.add(brandSub);

        JPanel panelKanan = new JPanel(new GridBagLayout());
        panelKanan.setBackground(CARD_WHITE);

        JPanel formBox = new JPanel();
        formBox.setOpaque(false);
        formBox.setPreferredSize(new Dimension(380, 460));
        formBox.setLayout(new BoxLayout(formBox, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel("Smart Food Rescue");
        lblJudul.setFont(FONT_TITLE);
        lblJudul.setForeground(TEXT_DARK);
        lblJudul.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel("Siap masuk untuk menyalurkan");
        lblSub.setFont(FONT_SUBTITLE);
        lblSub.setForeground(TEXT_MUTED);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedTextField txtUser = new RoundedTextField();
        RoundedPasswordField txtPass = new RoundedPasswordField();
        JComboBox<String> cmbPeran = new JComboBox<>(new String[]{"Admin", "Donor", "Penerima", "Relawan"});
        styleComboBox(cmbPeran);

        JButton btnLogin = createPrimaryButton("Login");
        JButton btnDaftarLink = createLinkButton("Belum punya akun? Daftar");

        btnLogin.addActionListener(e -> {
            currentUser = new User(txtUser.getText(), txtUser.getText(), new String(txtPass.getPassword()), cmbPeran.getSelectedItem().toString(), "PT Cicak Cicak di Dinding");
            tampilkanDashboard("catat");
        });
        btnDaftarLink.addActionListener(e -> tampilkanRegister());

        formBox.add(lblJudul);
        formBox.add(Box.createVerticalStrut(4));
        formBox.add(lblSub);
        formBox.add(Box.createVerticalStrut(26));
        formBox.add(buildFieldGroup("Username", txtUser));
        formBox.add(Box.createVerticalStrut(14));
        formBox.add(buildFieldGroup("Password", txtPass));
        formBox.add(Box.createVerticalStrut(14));
        formBox.add(buildFieldGroup("Peran", cmbPeran));
        formBox.add(Box.createVerticalStrut(24));
        formBox.add(btnLogin);
        formBox.add(Box.createVerticalStrut(14));
        formBox.add(btnDaftarLink);

        panelKanan.add(formBox);
        wrapper.add(panelKiri);
        wrapper.add(panelKanan);
        setPage(wrapper);
    }

    private void tampilkanRegister() {
        JPanel layout = new JPanel(new BorderLayout());
        layout.setBackground(CARD_WHITE);
        layout.add(buildSidebar("daftar", true), BorderLayout.WEST);

        JPanel rightWrapper = new JPanel(new BorderLayout());
        rightWrapper.setBackground(CARD_WHITE);
        rightWrapper.setBorder(BorderFactory.createEmptyBorder(20, 45, 30, 45));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.setOpaque(false);
        JButton topLogout = createSoftButton("Logout", 90, 34);
        topLogout.addActionListener(e -> tampilkanLogin());
        topBar.add(topLogout);
        rightWrapper.add(topBar, BorderLayout.NORTH);

        JPanel formContainer = new JPanel(new GridBagLayout());
        formContainer.setOpaque(false);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(520, 540));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Daftar Akun Baru");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Isi data diri sesuai peran Anda");
        subtitle.setFont(FONT_SUBTITLE);
        subtitle.setForeground(TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedTextField txtNama = new RoundedTextField();
        RoundedTextField txtUser = new RoundedTextField();
        RoundedPasswordField txtPass = new RoundedPasswordField();
        JComboBox<String> cmbPeran = new JComboBox<>(new String[]{"Donor", "Penerima", "Relawan"});
        styleComboBox(cmbPeran);
        RoundedTextField txtAlamat = new RoundedTextField();

        JButton btnDaftar = createPrimaryButton("Daftar");
        JButton btnKembali = createSoftButton("Kembali ke Login", 520, 42);
        btnKembali.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnKembali.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnDaftar.addActionListener(e -> {
            users.add(new User(txtNama.getText(), txtUser.getText(), new String(txtPass.getPassword()), cmbPeran.getSelectedItem().toString(), txtAlamat.getText()));
            showMsg("Akun berhasil didaftarkan!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            tampilkanLogin();
        });
        btnKembali.addActionListener(e -> tampilkanLogin());

        form.add(title);
        form.add(Box.createVerticalStrut(4));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(20));
        form.add(buildFieldGroup("Nama Lengkap", txtNama));
        form.add(Box.createVerticalStrut(12));
        form.add(buildFieldGroup("Username", txtUser));
        form.add(Box.createVerticalStrut(12));
        form.add(buildFieldGroup("Password", txtPass));
        form.add(Box.createVerticalStrut(12));
        form.add(buildFieldGroup("Peran", cmbPeran));
        form.add(Box.createVerticalStrut(12));
        form.add(buildFieldGroup("Alamat", txtAlamat));
        form.add(Box.createVerticalStrut(22));
        form.add(btnDaftar);
        form.add(Box.createVerticalStrut(10));
        form.add(btnKembali);

        formContainer.add(form);
        rightWrapper.add(formContainer, BorderLayout.CENTER);
        layout.add(rightWrapper, BorderLayout.CENTER);
        setPage(layout);
    }

    private void tampilkanDashboard(String activeTab) {
        JPanel layout = new JPanel(new BorderLayout());
        layout.setBackground(CARD_WHITE);
        layout.add(buildSidebar(activeTab, false), BorderLayout.WEST);

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(CARD_WHITE);
        mainArea.setBorder(BorderFactory.createEmptyBorder(28, 38, 28, 38));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel greetingBox = new JPanel();
        greetingBox.setOpaque(false);
        greetingBox.setLayout(new BoxLayout(greetingBox, BoxLayout.Y_AXIS));

        String displayName = (currentUser != null) ? currentUser.nama : "Salwa Salsabila";
        String displayOrg = (currentUser != null) ? currentUser.alamat + "  |  " + currentUser.peran : "PT Cicak Cicak di Dinding  |  Donor";

        JLabel lblHalo = new JLabel("Halo, " + displayName);
        lblHalo.setFont(FONT_TITLE);
        lblHalo.setForeground(TEXT_DARK);

        JLabel lblSubInfo = new JLabel(displayOrg);
        lblSubInfo.setFont(FONT_SUBTITLE);
        lblSubInfo.setForeground(TEXT_MUTED);

        greetingBox.add(lblHalo);
        greetingBox.add(Box.createVerticalStrut(4));
        greetingBox.add(lblSubInfo);

        JButton btnTopLogout = createSoftButton("Logout", 95, 36);
        btnTopLogout.addActionListener(e -> { currentUser = null; tampilkanLogin(); });

        JPanel topRightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topRightWrap.setOpaque(false);
        topRightWrap.add(btnTopLogout);

        headerPanel.add(greetingBox, BorderLayout.WEST);
        headerPanel.add(topRightWrap, BorderLayout.EAST);

        JPanel contentBody = new JPanel();
        contentBody.setOpaque(false);
        contentBody.setLayout(new BoxLayout(contentBody, BoxLayout.Y_AXIS));

        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tabBar.setOpaque(false);
        tabBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton tabCatat = createTabButton("Catat Donasi", activeTab.equals("catat"));
        JButton tabRiwayat = createTabButton("Riwayat Donasi", activeTab.equals("riwayat"));
        tabCatat.addActionListener(e -> tampilkanDashboard("catat"));
        tabRiwayat.addActionListener(e -> tampilkanDashboard("riwayat"));

        tabBar.add(tabCatat);
        tabBar.add(tabRiwayat);

        contentBody.add(Box.createVerticalStrut(20));
        contentBody.add(tabBar);
        contentBody.add(Box.createVerticalStrut(18));

        JPanel formRow1 = new JPanel(new GridBagLayout());
        formRow1.setOpaque(false);
        formRow1.setAlignmentX(Component.LEFT_ALIGNMENT);
        formRow1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JComboBox<String> cmbJenis = new JComboBox<>(new String[]{"Matang", "Kemasan", "Buah & Sayur", "Roti & Kue"});
        styleComboBox(cmbJenis);
        RoundedTextField txtNamaMakanan = new RoundedTextField();
        RoundedTextField txtJumlah = new RoundedTextField();
        RoundedTextField txtSatuan = new RoundedTextField();

        addGridComponent(formRow1, buildFieldGroup("Jenis Makanan", cmbJenis), 0, 0, 0.22);
        addGridComponent(formRow1, buildFieldGroup("Nama Makanan", txtNamaMakanan), 1, 0, 0.36);
        addGridComponent(formRow1, buildFieldGroup("Jumlah", txtJumlah), 2, 0, 0.16);
        addGridComponent(formRow1, buildFieldGroup("Satuan (porsi / kg / pcs)", txtSatuan), 3, 0, 0.26);

        JPanel formRow2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        formRow2.setOpaque(false);
        formRow2.setAlignmentX(Component.LEFT_ALIGNMENT);
        formRow2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        RoundedTextField txtWaktu = new RoundedTextField();
        txtWaktu.setText("2026-12-03 20:22");
        txtWaktu.setPreferredSize(new Dimension(220, 38));

        JPanel waktuGroup = buildFieldGroup("Waktu Dibuat / Tanggal Kedaluwarsa", txtWaktu);
        waktuGroup.setPreferredSize(new Dimension(240, 62));

        JButton btnTambahDaftar = createSoftButton("+  Tambah ke Daftar", 175, 38);
        JPanel btnAlignPanel = new JPanel(new BorderLayout());
        btnAlignPanel.setOpaque(false);
        btnAlignPanel.setPreferredSize(new Dimension(185, 62));
        btnAlignPanel.add(btnTambahDaftar, BorderLayout.SOUTH);

        formRow2.add(waktuGroup);
        formRow2.add(btnAlignPanel);

        JLabel lblHint = new JLabel("Matang: isi waktu makanan dibuat (yyyy-MM-dd HH:mm): Layak maksimal 4 jam sejak dibuat.");
        lblHint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblHint.setForeground(TEXT_MUTED);
        lblHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        contentBody.add(formRow1);
        contentBody.add(Box.createVerticalStrut(10));
        contentBody.add(formRow2);
        contentBody.add(Box.createVerticalStrut(8));
        contentBody.add(lblHint);
        contentBody.add(Box.createVerticalStrut(16));

        String[] columns = {"Jenis", "Nama", "Jumlah", "Satuan", "Waktu / Kedaluwarsa"};
        DefaultTableModel tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (Donation d : donations) {
            tableModel.addRow(new Object[]{d.jenis, d.nama, d.jumlah, d.satuan, d.waktu});
        }

        JTable table = new JTable(tableModel);
        styleModernTable(table);

        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setBackground(new Color(0xF9FBF9));
        tableContainer.setBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1, true));
        tableContainer.setAlignmentX(Component.LEFT_ALIGNMENT);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(new Color(0xF9FBF9));

        if (donations.isEmpty()) {
            JPanel emptyOverlay = new JPanel();
            emptyOverlay.setOpaque(false);
            emptyOverlay.setLayout(new BoxLayout(emptyOverlay, BoxLayout.Y_AXIS));
            emptyOverlay.setBorder(BorderFactory.createEmptyBorder(45, 0, 45, 0));

            JLabel iconBox = new JLabel("🥡", SwingConstants.CENTER);
            iconBox.setFont(new Font("SansSerif", Font.PLAIN, 32));
            iconBox.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel emptyText = new JLabel("Belum ada item donasi");
            emptyText.setFont(FONT_SUBTITLE);
            emptyText.setForeground(TEXT_MUTED);
            emptyText.setAlignmentX(Component.CENTER_ALIGNMENT);

            emptyOverlay.add(iconBox);
            emptyOverlay.add(Box.createVerticalStrut(6));
            emptyOverlay.add(emptyText);

            tableContainer.add(table.getTableHeader(), BorderLayout.NORTH);
            tableContainer.add(emptyOverlay, BorderLayout.CENTER);
        } else {
            tableContainer.add(scrollPane, BorderLayout.CENTER);
        }

        btnTambahDaftar.addActionListener(e -> {
            if (txtNamaMakanan.getText().trim().isEmpty() || txtJumlah.getText().trim().isEmpty()) {
                showMsg("Lengkapi data makanan terlebih dahulu.", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            donations.add(new Donation(cmbJenis.getSelectedItem().toString(), txtNamaMakanan.getText(), txtJumlah.getText(), txtSatuan.getText(), txtWaktu.getText()));
            tampilkanDashboard(activeTab);
        });

        contentBody.add(tableContainer);
        contentBody.add(Box.createVerticalStrut(16));

        JPanel bottomActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomActions.setOpaque(false);
        bottomActions.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnHapus = createSoftButton("Hapus Item Terpilih", 155, 38);
        JButton btnSimpan = createPrimaryButton("Simpan Donasi");
        btnSimpan.setPreferredSize(new Dimension(145, 38));
        btnSimpan.setMaximumSize(new Dimension(145, 38));

        btnHapus.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row != -1) { donations.remove(row); tampilkanDashboard(activeTab); }
        });
        btnSimpan.addActionListener(e -> showMsg("Donasi berhasil disimpan!", "Sukses", JOptionPane.INFORMATION_MESSAGE));

        bottomActions.add(btnHapus);
        bottomActions.add(btnSimpan);
        contentBody.add(bottomActions);

        mainArea.add(headerPanel, BorderLayout.NORTH);
        mainArea.add(contentBody, BorderLayout.CENTER);
        layout.add(mainArea, BorderLayout.CENTER);
        setPage(layout);
    }

    private JPanel buildSidebar(String activeKey, boolean showRegisterMenu) {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(SAGE_BG);
        sidebar.setPreferredSize(new Dimension(225, 720));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_SOFT),
            BorderFactory.createEmptyBorder(26, 16, 22, 16)
        ));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandRow.setMaximumSize(new Dimension(200, 36));

        JLabel leafIcon = new JLabel("🍃");
        JLabel brandName = new JLabel("Smart Food Rescue");
        brandName.setFont(new Font("SansSerif", Font.BOLD, 14));
        brandName.setForeground(TEXT_DARK);

        brandRow.add(leafIcon);
        brandRow.add(brandName);
        sidebar.add(brandRow);
        sidebar.add(Box.createVerticalStrut(28));

        sidebar.add(createSidebarItem("⌂   Beranda", activeKey.equals("beranda"), e -> tampilkanDashboard("beranda")));
        sidebar.add(Box.createVerticalStrut(6));
        if (showRegisterMenu) {
            sidebar.add(createSidebarItem("👤   Daftar Akun Baru", activeKey.equals("daftar"), e -> tampilkanRegister()));
            sidebar.add(Box.createVerticalStrut(6));
        }
        sidebar.add(createSidebarItem("🍴   Catat Donasi", activeKey.equals("catat"), e -> tampilkanDashboard("catat")));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(createSidebarItem("📄   Riwayat Donasi", activeKey.equals("riwayat"), e -> tampilkanDashboard("riwayat")));
        sidebar.add(Box.createVerticalGlue());

        if (!showRegisterMenu) {
            RoundedButton logoutBtn = new RoundedButton("↪   Logout", new Color(0xE4ECE4), SAGE_ACTIVE, TEXT_DARK);
            logoutBtn.setHorizontalAlignment(SwingConstants.LEFT);
            logoutBtn.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
            logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            logoutBtn.addActionListener(e -> { currentUser = null; tampilkanLogin(); });
            sidebar.add(logoutBtn);
        }
        return sidebar;
    }

    private JPanel buildFieldGroup(String labelText, Component field) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setFont(FONT_LABEL);
        label.setForeground(TEXT_DARK);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (field instanceof JComponent) {
            JComponent jc = (JComponent) field;
            jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            jc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            jc.setPreferredSize(new Dimension(jc.getPreferredSize().width, 38));
        }

        group.add(label);
        group.add(Box.createVerticalStrut(5));
        group.add(field);
        return group;
    }

    private JButton createPrimaryButton(String text) {
        RoundedButton btn = new RoundedButton(text, GREEN_PRIMARY, GREEN_HOVER, Color.WHITE);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setPreferredSize(new Dimension(160, 42));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return btn;
    }

    private JButton createSoftButton(String text, int w, int h) {
        return new RoundedButton(text, BTN_LIGHT, BTN_LIGHT_HOVER, TEXT_DARK) {{
            setPreferredSize(new Dimension(w, h));
        }};
    }

    private JButton createTabButton(String text, boolean active) {
        return new RoundedButton(text, active ? GREEN_PRIMARY : BTN_LIGHT, active ? GREEN_HOVER : BTN_LIGHT_HOVER, active ? Color.WHITE : TEXT_DARK) {{
            setPreferredSize(new Dimension(130, 34));
        }};
    }

    private JButton createSidebarItem(String text, boolean active, java.awt.event.ActionListener action) {
        RoundedButton btn = new RoundedButton(text, active ? SAGE_ACTIVE : SAGE_BG, SAGE_ACTIVE, active ? TEXT_DARK : TEXT_MUTED);
        btn.setFont(active ? FONT_BUTTON : FONT_INPUT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.addActionListener(action);
        return btn;
    }

    private JButton createLinkButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btn.setForeground(GREEN_PRIMARY);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        return btn;
    }

    private void styleComboBox(JComboBox<String> combo) {
        combo.setFont(FONT_INPUT);
        combo.setForeground(TEXT_DARK);
        combo.setBackground(CARD_WHITE);
        combo.setBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1, true));
    }

    private void styleModernTable(JTable table) {
        table.setFont(FONT_INPUT);
        table.setForeground(TEXT_DARK);
        table.setBackground(CARD_WHITE);
        table.setRowHeight(36);
        table.setGridColor(BORDER_SOFT);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(SAGE_BG);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_LABEL);
        header.setForeground(TEXT_DARK);
        header.setBackground(new Color(0xE8EFE8));
        header.setPreferredSize(new Dimension(1, 36));

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
    }

    private void addGridComponent(JPanel parent, Component comp, int x, int y, double weightX) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x; gbc.gridy = y; gbc.weightx = weightX;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, x == 0 ? 0 : 10, 0, 0);
        parent.add(comp, gbc);
    }

    private void setPage(JPanel page) {
        rootContainer.removeAll();
        rootContainer.add(page);
        rootContainer.revalidate();
        rootContainer.repaint();
    }

    private void showMsg(String msg, String title, int type) {
        JOptionPane.showMessageDialog(this, msg, title, type);
    }

    private static class User {
        String nama, username, password, peran, alamat;
        User(String nama, String username, String password, String peran, String alamat) {
            this.nama = nama; this.username = username; this.password = password; this.peran = peran; this.alamat = alamat;
        }
    }

    private static class Donation {
        String jenis, nama, jumlah, satuan, waktu;
        Donation(String jenis, String nama, String jumlah, String satuan, String waktu) {
            this.jenis = jenis; this.nama = nama; this.jumlah = jumlah; this.satuan = satuan; this.waktu = waktu;
        }
    }

    private static class RoundedButton extends JButton {
        private final Color bgColor, hoverColor;
        RoundedButton(String text, Color bgColor, Color hoverColor, Color fgColor) {
            super(text);
            this.bgColor = bgColor; this.hoverColor = hoverColor;
            setFont(FONT_BUTTON); setForeground(fgColor);
            setFocusPainted(false); setBorderPainted(false); setContentAreaFilled(false);
            setOpaque(false); setCursor(new Cursor(Cursor.HAND_CURSOR));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? hoverColor : bgColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedTextField extends JTextField {
        RoundedTextField() {
            setFont(FONT_INPUT); setForeground(TEXT_DARK); setBackground(CARD_WHITE);
            setCaretColor(GREEN_PRIMARY); setOpaque(false);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1, true), BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(CARD_WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedPasswordField extends JPasswordField {
        RoundedPasswordField() {
            setFont(FONT_INPUT); setForeground(TEXT_DARK); setBackground(CARD_WHITE);
            setCaretColor(GREEN_PRIMARY); setOpaque(false);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1, true), BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(CARD_WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiHelper app = new UiHelper();
            app.setVisible(true);
        });
    }
}