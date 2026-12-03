package com.foodrescue.repository;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/** Menyimpan dan memuat data ke file (NFR-03 Reliability). */
public class DataRepository {
    private String filePath;

    public DataRepository(String filePath) {
        this.filePath = filePath;
    }

    public void simpan(DataStore data) throws IOException {
        File f = new File(filePath);
        File folder = f.getParentFile();
        if (folder != null && !folder.exists()) {
            folder.mkdirs();
        }
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(f))) {
            out.writeObject(data);
        }
    }

    /** Jika file belum ada, mengembalikan DataStore kosong. */
    public DataStore muat() throws IOException {
        File f = new File(filePath);
        if (!f.exists()) {
            return new DataStore();
        }
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(f))) {
            return (DataStore) in.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException("Format data tidak dikenali", e);
        }
    }
}
