
public class Product {
    private String sku;
    private String name;
    private String category;
    private double sellingPrice;
    private int currentStock;
    private int reorderThreshold;

    public Product(String sku, String name, String category, double sellingPrice, int currentStock, int reorderThreshold) {
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.sellingPrice = sellingPrice;
        this.currentStock = currentStock;
        this.reorderThreshold = reorderThreshold;
    }

    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public double getSellingPrice() { return sellingPrice; }
    public int getCurrentStock() { return currentStock; }
    public void setCurrentStock(int currentStock) { this.currentStock = currentStock; }
    public int getReorderThreshold() { return reorderThreshold; }
    public void setReorderThreshold(int reorderThreshold) { this.reorderThreshold = reorderThreshold; }

    @Override
    public String toString() {
        return String.format("SKU: %-8s | Name: %-15s | Cat: %-12s | Price: ₹%-8.2f | Stock: %-4d | Reorder At: %d",
                sku, name, category, sellingPrice, currentStock, reorderThreshold);
    }
}