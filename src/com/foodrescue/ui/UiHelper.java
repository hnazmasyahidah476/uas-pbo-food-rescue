package com.foodrescue.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Fungsi bantu agar tampilan semua layar konsisten. */
public class UiHelper {
    public static final Color HIJAU = new Color(0x2E7D32);
    public static final Color ABU_TERANG = new Color(0xEEEEEE);
    public static final Color TEKS = new Color(0x333333);

    public static JLabel judul(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 24f));
        l.setForeground(TEKS);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    public static JLabel subjudul(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 13f));
        l.setForeground(Color.GRAY);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    public static JButton tombolUtama(String teks) {
        JButton b = new JButton(teks);
        b.setBackground(HIJAU);
        b.setForeground(Color.WHITE);
        gayaTombol(b);
        return b;
    }

    public static JButton tombolSekunder(String teks) {
        JButton b = new JButton(teks);
        b.setBackground(ABU_TERANG);
        b.setForeground(TEKS);
        gayaTombol(b);
        return b;
    }

    /** Tombol bergaya tautan, misalnya "Belum punya akun? Daftar". */
    public static JButton tombolTeks(String teks) {
        JButton b = new JButton(teks);
        b.setForeground(HIJAU);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    private static void gayaTombol(JButton b) {
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 13f));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    /** Satu baris form: label di atas, isian di bawah. */
    public static JPanel kolom(String teks, JComponent isi) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        JLabel l = new JLabel(teks);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        l.setForeground(TEKS);
        p.add(l, BorderLayout.NORTH);
        p.add(isi, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height + 6));
        return p;
    }

    public static void pesanError(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Terjadi Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    public static void pesanInfo(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }
}
