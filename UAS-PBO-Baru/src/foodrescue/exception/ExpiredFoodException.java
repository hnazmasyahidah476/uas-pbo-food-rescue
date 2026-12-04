package foodrescue.exception;

/**
 * Dilempar ketika makanan gagal validasi kelayakan konsumsi (isEligible == false),
 * misalnya makanan matang > 4 jam, makanan kemasan melewati tanggal kedaluwarsa,
 * atau produk segar > 24 jam.
 */
public class ExpiredFoodException extends FoodRescueException {
    private final String itemName;
    private final String foodType;

    public ExpiredFoodException(String itemName, String foodType, String reason) {
        super("Makanan tidak layak konsumsi (" + itemName + " [" + foodType + "]): " + reason);
        this.itemName = itemName;
        this.foodType = foodType;
    }

    public String getItemName() {
        return itemName;
    }

    public String getFoodType() {
        return foodType;
    }
}
