package foodrescue.exception;

/**
 * Unchecked exception untuk validasi data input dasar (kosong, negatif, rentang tidak valid).
 */
public class InvalidDataException extends RuntimeException {
    public InvalidDataException(String message) {
        super(message);
    }
}
