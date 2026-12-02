
public class Transaction {
    private String sku;
    private String type;
    private int quantity;
    private double totalAmount;

    public Transaction(String sku, String type, int quantity, double totalAmount) {
        this.sku = sku;
        this.type = type;
        this.quantity = quantity;
        this.totalAmount = totalAmount;
    }

    public String getSku() { return sku; }
    public String getType() { return type; }
    public int getQuantity() { return quantity; }
    public double getTotalAmount() { return totalAmount; }
}