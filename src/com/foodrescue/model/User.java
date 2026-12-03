package com.foodrescue.model;

import com.foodrescue.util.PasswordUtil;

/** Abstract class induk semua pengguna (Abstraction + Encapsulation). */
public abstract class User implements java.io.Serializable {
    private String id;
    private String nama;
    private String username;
    private String passwordHash;

    public User(String id, String nama, String username, String password) {
        this.id = id;
        this.nama = nama;
        this.username = username;
        this.passwordHash = PasswordUtil.hash(password);
    }

    public boolean login(String username, String password) {
        return this.username.equals(username)
                && this.passwordHash.equals(PasswordUtil.hash(password));
    }

    public String getId() { return id; }
    public String getNama() { return nama; }
    public String getUsername() { return username; }

    public void setNama(String nama) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama tidak boleh kosong");
        }
        this.nama = nama;
    }

    /** Dipakai untuk hak akses menu (NFR-04). */
    public abstract String getRole();

    @Override
    public String toString() {
        return getRole() + " - " + nama + " (" + id + ")";
    }
}
