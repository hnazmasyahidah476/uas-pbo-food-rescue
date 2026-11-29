package com.foodrescue.exception;

public class InsufficientStockException extends Exception {
    private final int sisaStok;

    public InsufficientStockException(String message, int sisaStok) {
        super(message);
        this.sisaStok = sisaStok;
    }

    public int getSisaStok() {
        return sisaStok;
    }
}
