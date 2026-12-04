package foodrescue.exception;

/**
 * Dilempar ketika jumlah penyaluran melebihi stok makanan layak yang tersedia.
 */
public class InsufficientStockException extends FoodRescueException {
    private final String itemId;
    private final int requestedQuantity;
    private final int availableQuantity;

    public InsufficientStockException(String itemId, int requestedQuantity, int availableQuantity) {
        super(String.format("Stok tidak mencukupi untuk item %s: diminta %d, tersedia %d",
                itemId, requestedQuantity, availableQuantity));
        this.itemId = itemId;
        this.requestedQuantity = requestedQuantity;
        this.availableQuantity = availableQuantity;
    }

    public String getItemId() {
        return itemId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }
}
