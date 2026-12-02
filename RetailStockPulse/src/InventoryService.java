import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

public class InventoryService {
    private Map<String, Product> productCatalog = new HashMap<>();
    private List<Transaction> transactionHistory = new ArrayList<>();

    public InventoryService() {
        loadFromDatabase();
    }

    private void loadFromDatabase() {
        try (Connection conn = DBConnection.getConnection()) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT * FROM products");
            while (rs.next()) {
                Product p = new Product(
                    rs.getString("sku"),
                    rs.getString("name"),
                    rs.getString("category"),
                    rs.getDouble("selling_price"),
                    rs.getInt("current_stock"),
                    rs.getInt("reorder_threshold")
                );
                productCatalog.put(p.getSku(), p);
            }

            ResultSet txRs = stmt.executeQuery("SELECT * FROM transactions");
            while (txRs.next()) {
                transactionHistory.add(new Transaction(
                    txRs.getString("sku"),
                    txRs.getString("tx_type"),
                    txRs.getInt("quantity"),
                    txRs.getDouble("total_amount")
                ));
            }
        } catch (SQLException e) {
            System.out.println("DB Sync Note: Running with fresh/local state (" + e.getMessage() + ")");
        }
    }

    public void addProduct(Product p) throws SQLException {
        String sql = "INSERT INTO products (sku, name, category, selling_price, current_stock, reorder_threshold) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, p.getSku());
            pstmt.setString(2, p.getName());
            pstmt.setString(3, p.getCategory());
            pstmt.setDouble(4, p.getSellingPrice());
            pstmt.setInt(5, p.getCurrentStock());
            pstmt.setInt(6, p.getReorderThreshold());
            pstmt.executeUpdate();
        }
        productCatalog.put(p.getSku(), p);
        System.out.println("Product added successfully.");
    }

    public void recordPurchase(String sku, int qty) throws SQLException {
        Product p = productCatalog.get(sku);
        if (p == null) {
            System.out.println("Product SKU not found!");
            return;
        }
        int updatedStock = p.getCurrentStock() + qty;
        double amount = p.getSellingPrice() * qty;
        updateStockAndLogTx(p, updatedStock, "PURCHASE", qty, amount);
        System.out.println("Purchase recorded. New stock for " + sku + ": " + updatedStock);
    }

    public void recordSale(String sku, int qty) throws InsufficientStockException, SQLException {
        Product p = productCatalog.get(sku);
        if (p == null) {
            System.out.println("Product SKU not found!");
            return;
        }
        if (p.getCurrentStock() < qty) {
            throw new InsufficientStockException(
                "Sale Rejected! Requested: " + qty + ", Available for " + p.getName() + ": " + p.getCurrentStock()
            );
        }
        int updatedStock = p.getCurrentStock() - qty;
        double amount = p.getSellingPrice() * qty;
        updateStockAndLogTx(p, updatedStock, "SALE", qty, amount);
        System.out.println("Sale recorded! Total: ₹" + amount + " | Remaining stock: " + updatedStock);
    }

    private void updateStockAndLogTx(Product p, int newStock, String type, int qty, double amount) throws SQLException {
        String updateSql = "UPDATE products SET current_stock = ? WHERE sku = ?";
        String insertTxSql = "INSERT INTO transactions (sku, tx_type, quantity, total_amount) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement upStmt = conn.prepareStatement(updateSql);
                 PreparedStatement txStmt = conn.prepareStatement(insertTxSql)) {
                
                upStmt.setInt(1, newStock);
                upStmt.setString(2, p.getSku());
                upStmt.executeUpdate();

                txStmt.setString(1, p.getSku());
                txStmt.setString(2, type);
                txStmt.setInt(3, qty);
                txStmt.setDouble(4, amount);
                txStmt.executeUpdate();

                conn.commit();
                p.setCurrentStock(newStock);
                transactionHistory.add(new Transaction(p.getSku(), type, qty, amount));
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void updateThreshold(String sku, int newThreshold) throws SQLException {
        Product p = productCatalog.get(sku);
        if (p == null) {
            System.out.println("SKU not found.");
            return;
        }
        String sql = "UPDATE products SET reorder_threshold = ? WHERE sku = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, newThreshold);
            pstmt.setString(2, sku);
            pstmt.executeUpdate();
        }
        p.setReorderThreshold(newThreshold);
        System.out.println("Threshold updated to " + newThreshold);
    }

    public void showLowStockProducts() {
        System.out.println("\n--- LOW STOCK ALERTS ---");
        List<Product> lowStock = productCatalog.values().stream()
                .filter(p -> p.getCurrentStock() <= p.getReorderThreshold())
                .collect(Collectors.toList());

        if (lowStock.isEmpty()) {
            System.out.println("All stock levels are healthy.");
        } else {
            lowStock.forEach(p -> System.out.println(p));
        }
    }

    public void generateReports() {
        System.out.println("\n=== CATEGORY-WISE STOCK VALUATION ===");
        Map<String, Double> categoryValuation = productCatalog.values().stream()
                .collect(Collectors.groupingBy(
                    Product::getCategory,
                    Collectors.summingDouble(p -> p.getSellingPrice() * p.getCurrentStock())
                ));
        categoryValuation.forEach((cat, val) -> System.out.printf("Category: %-15s | Valuation: ₹%.2f%n", cat, val));

        System.out.println("\n=== FAST-MOVING ITEMS (BY UNITS SOLD) ===");
        Map<String, Integer> salesBySku = transactionHistory.stream()
                .filter(tx -> "SALE".equals(tx.getType()))
                .collect(Collectors.groupingBy(
                    Transaction::getSku,
                    Collectors.summingInt(Transaction::getQuantity)
                ));

        salesBySku.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(entry -> {
                    Product p = productCatalog.get(entry.getKey());
                    String name = (p != null) ? p.getName() : entry.getKey();
                    System.out.printf("SKU: %-8s (%-15s) | Units Sold: %d%n", entry.getKey(), name, entry.getValue());
                });

        System.out.println("\n=== TOTAL SALES REVENUE REPORT ===");
        double totalRevenue = transactionHistory.stream()
                .filter(tx -> "SALE".equals(tx.getType()))
                .mapToDouble(Transaction::getTotalAmount)
                .sum();
        System.out.printf("Total Revenue Generated: ₹%.2f%n", totalRevenue);
    }

    public void listAllProducts() {
        System.out.println("\n--- CURRENT INVENTORY ---");
        productCatalog.values().forEach(System.out::println);
    }
}