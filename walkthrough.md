# Development Walkthrough - Enterprise Supermarket Management System (ESMS)

I have successfully designed, built, and compiled the Enterprise Supermarket Management System (ESMS) from scratch. The application connects a modern JavaFX frontend with an MS SQL Server database.

---

## 1. Database Architecture & Seeding
All database tables, constraints, default states, stored procedures, triggers, views, and functions were successfully run and compiled against the local SQL Server Express instance (`localhost\SQLEXPRESS`).

**Created Database Schema:**
- `Users`, `Roles`, `UserRoles` (Authentication)
- `ShiftSessions` (Cashier cash drawers and logins)
- `Products`, `Categories`, `Brands`, `Suppliers` (Product Register)
- `Sales`, `SaleItems`, `Payments`, `LoyaltyCustomers` (POS Invoices)
- `Purchases`, `PurchaseItems` (Restocking orders)
- `SystemAlerts`, `AuditLogs`, `SalesAnalyticsLedger` (Internal telemetry)

**Loaded Database Procedures & Triggers:**
- `sp_CreateSaleHeader` & `sp_AddSaleItem` (Atomic invoicing transaction)
- `sp_ReceivePurchaseOrder` (Replenishes stock and performs Weighted Cost Averaging)
- `sp_DailySalesSettlement` & `sp_MonthlyCategoryPerformance` (Summarizes shift revenue/profits)
- `trg_ReduceStockOnSale` (Decrements inventory counts upon transaction commit)
- `trg_LowStockAlert` (Fires notifications when stock quantities fall below minimum levels)
- `trg_AuditProducts`, `trg_AuditUsers`, `trg_AuditSales` (Serializes records change histories to JSON)
- `vw_NearExpiryProducts` & `vw_OutofStockProducts` (Dynamic warning feeds)
- `fn_GetTotalTransactionProfit` (Computes margins of invoices on-the-fly)

---

## 2. Configuration & Java Source Layers
I structured the Java project using Maven and a modular package structure:
- **Build Configurations**: [pom.xml](file:///c:/Users/User/Desktop/supermarket/pom.xml) downloads JavaFX 21, HikariCP, BCrypt, and MS SQL Server JDBC drivers.
- **Connection Management**: [db.properties](file:///c:/Users/User/Desktop/supermarket/src/main/resources/db.properties) configures HikariCP to use Windows Native Authentication via pure Java active directory bindings (`integratedSecurity=true`), bypassing external DLL path requirements. [ConnectionManager.java](file:///c:/Users/User/Desktop/supermarket/src/main/java/com/supermarket/erp/database/ConnectionManager.java) runs the connection pool.
- **Entity POJOs**: Maps all database columns into corresponding objects.
- **DAO Persistence**: Highly decoupled DAO layer separating interfaces and implementations (`UserDAOImpl`, `ProductDAOImpl`, `SaleDAOImpl`, `SupplierDAOImpl`, `ReportDAOImpl`). Wraps operations in Java try-with-resources statements and transactional commit/rollback blocks.
- **Utilities**: BCrypt password hashing (`PasswordHasher.java`), syntax RegEx validation (`ValidationUtils.java`), local currency/date formatting (`FormattingUtils.java`), and thread-safe session caches (`SessionContext.java`).

---

## 3. UI Presentation & Controller Bindings
- **Stylesheets**: [dark_theme.css](file:///c:/Users/User/Desktop/supermarket/src/main/resources/css/dark_theme.css) defines deep-gray dark backgrounds (`#121214`), accents (`#00adb5`), TableView styles, hover states, KPI cards, and custom chart designs.
- **FXML Layouts**: Layout structures for the authentication prompt, navigation shell, dashboard graphs, POS checkout lane, inventory registrar, supplier restocks, and auditing logs.
- **Controllers**:
  - `LoginController.java` (Authentication, check active shift, dialog for opening cash).
  - `MainShellController.java` (Swaps panels, checks user role navigation visibility, ends shifts).
  - `DashboardController.java` (Binds real-time PieChart category counts and LineChart revenue trends).
  - `POSController.java` (Binds barcodes SKU scans, loyalty lookups, cart changes, payment methods, receipt window printing).
  - `InventoryController.java` (Product register CRUD, file picker image uploads, perishable switches).
  - `SupplierController.java` (Supplier list edits, restocking order grids, Mark Received callbacks).
  - `ReportsController.java` (DatePicker daily settlement execute calls, search log event JSON text fields).

---

## 4. Compilation Results
I executed compiler checks in the workspace directory:
```powershell
mvn clean compile
```
- **Result**: `BUILD SUCCESS` (Completed compilation of resources and 36 Java source classes).

---

## 5. Ready to Run
To boot up the application:
```powershell
mvn javafx:run
```
Use the following credentials to test different system perspectives (all passwords: `password123`):
- **Global Administrator**: username `admin`
- **Cashier / Sales Staff**: username `cashier01`
- **Logistics Manager**: username `inventory_mgr`

> [!NOTE]
> The original BCrypt hashes in `setup.sql` did not match the password `password123` correctly. We have updated the database entries and the seed script [setup.sql](file:///c:/Users/User/Desktop/supermarket/src/main/resources/database/setup.sql) with the correct BCrypt hashes to ensure that login succeeds using `password123` for all accounts.
