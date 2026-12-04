package foodrescue.exception;

/**
 * Dilempar ketika entitas (User, Donation, FoodItem, Request, Distribution) tidak ditemukan.
 */
public class EntityNotFoundException extends FoodRescueException {
    public EntityNotFoundException(String entityType, String id) {
        super(entityType + " dengan ID '" + id + "' tidak ditemukan");
    }
}
