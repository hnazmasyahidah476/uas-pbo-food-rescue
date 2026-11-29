package com.foodrescue.model;

public class Admin extends User {
    public Admin(String id, String nama, String username, String password) {
        super(id, nama, username, password);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}
