package com.foodrescue.exception;

public class ExpiredFoodException extends Exception {
    public ExpiredFoodException(String message) {
        super(message);
    }
}
