
import java.sql.SQLException;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        InventoryService service = new InventoryService();
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n========= RETAIL STOCK PULSE =========");
            System.out.println("1. Add New Product");
            System.out.println("2. View All Products");
            System.out.println("3. Record Purchase Receipt (Add Stock)");
            System.out.println("4. Record Sale (Deduct Stock)");
            System.out.println("5. Configure Reorder Threshold");
            System.out.println("6. Check Low-Stock Alerts");
            System.out.println("7. Generate Valuation & Sales Reports");
            System.out.println("8. Exit");
            System.out.print("Select an option: ");

            int choice = sc.nextInt();
            sc.nextLine();

            try {
                switch (choice) {
                    case 1:
                        System.out.print("Enter SKU: ");
                        String sku = sc.nextLine();
                        System.out.print("Enter Product Name: ");
                        String name = sc.nextLine();
                        System.out.print("Enter Category: ");
                        String category = sc.nextLine();
                        System.out.print("Enter Selling Price: ");
                        double price = sc.nextDouble();
                        System.out.print("Enter Initial Stock: ");
                        int stock = sc.nextInt();
                        System.out.print("Enter Reorder Threshold: ");
                        int threshold = sc.nextInt();
                        service.addProduct(new Product(sku, name, category, price, stock, threshold));
                        break;

                    case 2:
                        service.listAllProducts();
                        break;

                    case 3:
                        System.out.print("Enter SKU: ");
                        String pSku = sc.nextLine();
                        System.out.print("Enter Purchase Quantity: ");
                        int pQty = sc.nextInt();
                        service.recordPurchase(pSku, pQty);
                        break;

                    case 4:
                        System.out.print("Enter SKU: ");
                        String sSku = sc.nextLine();
                        System.out.print("Enter Sale Quantity: ");
                        int sQty = sc.nextInt();
                        service.recordSale(sSku, sQty);
                        break;

                    case 5:
                        System.out.print("Enter SKU: ");
                        String tSku = sc.nextLine();
                        System.out.print("Enter New Reorder Threshold: ");
                        int newThresh = sc.nextInt();
                        service.updateThreshold(tSku, newThresh);
                        break;

                    case 6:
                        service.showLowStockProducts();
                        break;

                    case 7:
                        service.generateReports();
                        break;

                    case 8:
                        System.out.println("Exiting Retail Stock Pulse...");
                        sc.close();
                        return;

                    default:
                        System.out.println("Invalid option.");
                }
            } catch (InsufficientStockException e) {
                System.err.println("ERROR: " + e.getMessage());
            } catch (SQLException e) {
                System.err.println("DATABASE ERROR: " + e.getMessage());
            }
        }
    }
}