package foodrescue.exception;

/**
 * Dilempar ketika pengguna belum login atau tidak memiliki hak akses (RBAC) untuk aksi tertentu.
 */
public class UnauthorizedException extends FoodRescueException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
