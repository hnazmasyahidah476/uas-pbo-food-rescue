package foodrescue.exception;

/**
 * Base exception untuk seluruh pelanggaran aturan bisnis pada Smart Food Rescue & Distribution System.
 */
public class FoodRescueException extends Exception {
    public FoodRescueException(String message) {
        super(message);
    }

    public FoodRescueException(String message, Throwable cause) {
        super(message, cause);
    }
}
