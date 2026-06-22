# Enterprise Supermarket Management System (ESMS) - Database Structure & SQL Commands

This document provides a comprehensive walkthrough of the **ESMS** database structure, schema design, constraints, database-level business logic (triggers, functions, views, stored procedures), and the specific database commands executed by the application's Java DAO layer.

---

## 1. Database Architecture (ERD)

The database schema is designed for a multi-role retail system supporting cashiers, inventory managers, and administrators. It enforces strict referential integrity, check constraints for positive values, and automatic tracking through triggers.

```mermaid
erDiagram
    %% Entities
    Roles {
        INT RoleID PK
        VARCHAR RoleName UK
        VARCHAR Description
    }
    Users {
        INT UserID PK
        VARCHAR Username UK
        VARCHAR PasswordHash
        VARCHAR FullName
        VARCHAR Email
        BIT IsActive
        DATETIME CreatedAt
        DATETIME UpdatedAt
    }
    UserRoles {
        INT UserID PK, FK
        INT RoleID PK, FK
    }
    ShiftSessions {
        INT ShiftID PK
        INT UserID FK
        VARCHAR TerminalID
        DATETIME StartTime
        DATETIME EndTime
        DECIMAL OpeningCash
        DECIMAL ClosingCash
        VARCHAR Status
    }
    Categories {
        INT CategoryID PK
        VARCHAR CategoryName UK
        VARCHAR Description
    }
    Brands {
        INT BrandID PK
        VARCHAR BrandName UK
        VARCHAR Description
    }
    Suppliers {
        INT SupplierID PK
        VARCHAR CompanyName
        VARCHAR ContactPerson
        VARCHAR TaxID
        VARCHAR Address
        VARCHAR Phone
        VARCHAR Email
        DATETIME CreatedAt
    }
    Products {
        INT ProductID PK
        VARCHAR SKU UK
        VARCHAR ProductName
        VARCHAR Description
        INT CategoryID FK
        INT BrandID FK
        INT SupplierID FK
        DECIMAL CostPrice
        DECIMAL RetailPrice
        INT StockQuantity
        INT MinimumStockLevel
        BIT IsPerishable
        DATE ExpiryDate
        VARCHAR AisleLocation
        VARBINARY ProductImage
        DATETIME CreatedAt
        DATETIME UpdatedAt
    }
    LoyaltyCustomers {
        INT CustomerID PK
        VARCHAR FullName
        VARCHAR Phone UK
        VARCHAR Email
        INT LoyaltyPoints
        DATETIME CreatedAt
    }
    Sales {
        INT SaleID PK
        VARCHAR InvoiceNumber UK
        INT UserID FK
        INT CustomerID FK
        DATETIME SaleDate
        DECIMAL SubTotal
        DECIMAL TaxAmount
        DECIMAL TotalDiscount
        DECIMAL NetAmount
        VARCHAR PaymentMethod
        VARCHAR TerminalID
    }
    SaleItems {
        INT SaleID PK, FK
        INT ProductID PK, FK
        INT Quantity
        DECIMAL CostPrice
        DECIMAL RetailPrice
        DECIMAL UnitDiscount
        DECIMAL TotalPrice
    }
    Payments {
        INT PaymentID PK
        INT SaleID FK
        VARCHAR PaymentMethod
        DECIMAL AmountPaid
        VARCHAR TransactionRef
        DATETIME PaymentDate
    }
    Purchases {
        INT PurchaseID PK
        INT SupplierID FK
        DATETIME OrderDate
        DATETIME ReceivedDate
        DECIMAL TotalAmount
        VARCHAR Status
    }
    PurchaseItems {
        INT PurchaseID PK, FK
        INT ProductID PK, FK
        INT Quantity
        DECIMAL CostPrice
    }
    SystemAlerts {
        INT AlertID PK
        VARCHAR AlertType
        VARCHAR AlertMessage
        INT TargetID
        BIT IsRead
        DATETIME CreatedAt
    }
    AuditLogs {
        INT LogID PK
        VARCHAR ActionType
        VARCHAR TargetTable
        INT RecordID
        VARCHAR ExecutedBy
        NVARCHAR OldValue
        NVARCHAR NewValue
        DATETIME Timestamp
    }
    SalesAnalyticsLedger {
        DATE LedgerDate PK
        DECIMAL Revenue
        DECIMAL Cost
        DECIMAL Profit
        INT TransactionCount
    }

    %% Relationships
    Users ||--o{ UserRoles : "has roles"
    Roles ||--o{ UserRoles : "assigned to"
    Users ||--o{ ShiftSessions : "operates"
    Categories ||--o{ Products : "classifies"
    Brands ||--o{ Products : "brands"
    Suppliers ||--o{ Products : "supplies"
    Products ||--o{ SaleItems : "sold in"
    Sales ||--o{ SaleItems : "contains"
    Users ||--o{ Sales : "records"
    LoyaltyCustomers ||--o{ Sales : "purchases"
    Sales ||--o{ Payments : "settles"
    Suppliers ||--o{ Purchases : "supplies orders"
    Purchases ||--o{ PurchaseItems : "contains"
    Products ||--o{ PurchaseItems : "ordered in"
```

---

## 2. Table-by-Table Breakdown

The initialization script can be reviewed at [setup.sql](file:///c:/Users/User/Desktop/supermarket/src/main/resources/database/setup.sql). Below is the dictionary explaining each database table:

### 2.1 Users & Authentication

*   **`dbo.Roles`**: Stores user permissions roles (`ADMIN`, `INVENTORY`, `CASHIER`).
*   **`dbo.Users`**: Individual cashier and manager profiles. Stores BCrypt hashed password credentials.
*   **`dbo.UserRoles`**: Many-to-many junction table resolving user-role mappings.
*   **`dbo.ShiftSessions`**: Logs cash register shifts. When cashiers log in, they declare their `OpeningCash`. Upon shift end, they input `ClosingCash`.

### 2.2 Inventory Registry

*   **`dbo.Categories`**: Broad grouping of items (e.g., Grocery, Beverages).
*   **`dbo.Brands`**: Manufacturers or brands associated with products.
*   **`dbo.Suppliers`**: Contact and tax info for supply partners.
*   **`dbo.Products`**: Core inventory catalog. Holds prices, current stock levels, and alert thresholds. Includes constraints such as `CK_Price_Check` (`RetailPrice >= CostPrice`) to prevent sales loss.

### 2.3 Point of Sale & Invoicing

*   **`dbo.LoyaltyCustomers`**: Customer profiles for earning points. Enforces unique phone numbers.
*   **`dbo.Sales`**: Invoices. Stores invoice headers (e.g., net amounts, dates, terminals, payment methods).
*   **`dbo.SaleItems`**: Invoice line-item details. Tracks historical sales price and cost of items at the transaction time to guard against future price edits.
*   **`dbo.Payments`**: Transaction payments. Linked to invoices for cash register reconciliation.

### 2.4 Purchasing & Stock Restocking

*   **`dbo.Purchases`**: Purchase orders sent to suppliers to restock products.
*   **`dbo.PurchaseItems`**: Individual quantities and wholesale cost prices ordered for replenishment.

### 2.5 Analytics & Telemetry

*   **`dbo.SystemAlerts`**: Messages generated by internal systems (e.g., Low Stock notifications).
*   **`dbo.AuditLogs`**: Tracks data modification histories. Table changes (inserts, edits, deletions) serialize state snapshots using SQL Server JSON paths (`FOR JSON PATH`).
*   **`dbo.SalesAnalyticsLedger`**: Quick-loading financial index pre-aggregating sales, costs, and profits by date. Bypasses expensive tables-scans for plotting dashboard charts.

---

## 3. Database Indexes

Non-clustered indexes are added to expedite queries on primary lookup columns:
*   `IX_Products_SKU` on `dbo.Products(SKU)`: Speeds up barcode scanning at checkout.
*   `IX_Products_ProductName` on `dbo.Products(ProductName)`: Speeds up text searches in inventory grids.
*   `IX_Products_ExpiryDate` on `dbo.Products(ExpiryDate) WHERE ExpiryDate IS NOT NULL`: A filtered index targeting perishable foods.
*   `IX_Sales_SaleDate` on `dbo.Sales(SaleDate)`: Speeds up range-based cashier reports.
*   `IX_LoyaltyCustomers_Phone` on `dbo.LoyaltyCustomers(Phone)`: Speeds up looking up members by phone number.

---

## 4. Functions, Views, & Triggers

### 4.1 SQL Functions

#### `dbo.fn_GetTotalTransactionProfit`
Computes the net profit of a single sale by calculating total retail revenue minus total unit cost prices and subtracting invoice discounts:
```sql
CREATE FUNCTION dbo.fn_GetTotalTransactionProfit (@SaleID INT)
RETURNS DECIMAL(10,2)
AS
BEGIN
    DECLARE @Profit DECIMAL(10,2);
    SELECT @Profit = SUM(si.Quantity * (si.RetailPrice - si.CostPrice)) - ISNULL(s.TotalDiscount, 0)
    FROM dbo.SaleItems si
    INNER JOIN dbo.Sales s ON si.SaleID = s.SaleID
    WHERE si.SaleID = @SaleID
    GROUP BY s.TotalDiscount;
    
    RETURN ISNULL(@Profit, 0);
END;
```

### 4.2 SQL Views

*   **`dbo.vw_NearExpiryProducts`**: Returns perishable items expiring within the next 30 days, calculating days remaining and labeling urgency (`EXPIRED`, `CRITICAL (<= 7 days)`, `WARNING (<= 15 days)`, `ATTENTION (<= 30 days)`).
*   **`dbo.vw_OutofStockProducts`**: Returns products whose current stock level is less than or equal to their designated minimum threshold.
*   **`dbo.vw_ProductMargins`**: Calculates cash margins and profit margin percentages (`(Profit / Retail) * 100`) dynamically.

### 4.3 Triggers

*   **`dbo.trg_ReduceStockOnSale`**: Runs after new items are saved in `SaleItems`. It automatically decreases product inventory counts by the sold quantities.
*   **`dbo.trg_LowStockAlert`** & **`dbo.trg_LowStockAlert_Insert`**: Fired on changes to `Products`. If stock levels fall below the threshold limit, it logs a warning alert to `SystemAlerts`.
*   **`dbo.trg_AuditProducts`**, **`dbo.trg_AuditUsers`**, and **`dbo.trg_AuditSales`**: Capture inserts, updates, and deletes, archiving structured JSON diffs of modified fields into `AuditLogs` for security.

---

## 5. Stored Procedures

### 5.1 `dbo.sp_CreateSaleHeader`
Safely writes new invoice headers inside a database transaction block and initializes analytical ledger metrics:
*   **Parameters**: `@InvoiceNumber`, `@UserID`, `@CustomerID`, `@SubTotal`, `@TaxAmount`, `@TotalDiscount`, `@NetAmount`, `@PaymentMethod`, `@TerminalID`, and output `@SaleID`.
*   **Logic**: Inserts the sale record, fetches the generated ID, and inserts/updates `SalesAnalyticsLedger` transactions.

### 5.2 `dbo.sp_AddSaleItem`
Adds line items to sales. Increments analytics ledgers:
*   **Parameters**: `@SaleID`, `@ProductID`, `@Quantity`, `@CostPrice`, `@RetailPrice`, `@UnitDiscount`, `@TotalPrice`.
*   **Logic**: Inserts a `SaleItem` row, then updates the `SalesAnalyticsLedger` row for the day to aggregate matching revenue, cost, and net margins.

### 5.3 `dbo.sp_DailySalesSettlement`
Extracts end-of-day summary figures:
*   **Parameters**: `@SettlementDate`.
*   **Logic**: Aggregates transaction counts, tax receipts, discounts, gross/net revenues, cost of goods, and net profit.

### 5.4 `dbo.sp_MonthlyCategoryPerformance`
Ranks inventory sales sectors:
*   **Parameters**: `@Year`, `@Month`.
*   **Logic**: Sums product units and cash flows, matching categories to sort high-yield sectors.

### 5.5 `dbo.sp_ReceivePurchaseOrder`
Processes incoming supplier restocking orders:
*   **Parameters**: `@PurchaseID`.
*   **Logic**: Opens a database cursor iterating through ordered items. It computes the **Weighted Average Cost** to adjust product unit prices dynamically, increases stock counts, updates retail rates if cost exceeds retail, and flags the purchase order status as `RECEIVED`.

---

## 6. SQL Commands Used in Java DAOs

The application accesses database structures through JDBC APIs in the DAO layer. Below are the precise queries used by each class:

### 6.1 User Authentication & Shifts ([UserDAOImpl.java](file:///c:/Users/User/Desktop/supermarket/src/main/java/com/supermarket/erp/dao/UserDAOImpl.java))

*   **Authenticate User**:
    ```sql
    SELECT u.UserID, u.Username, u.PasswordHash, u.FullName, u.Email, u.IsActive, r.RoleName 
    FROM dbo.Users u 
    INNER JOIN dbo.UserRoles ur ON u.UserID = ur.UserID 
    INNER JOIN dbo.Roles r ON ur.RoleID = r.RoleID 
    WHERE u.Username = ? AND u.IsActive = 1
    ```
*   **Create User**:
    *   *Step 1 (Add user credentials)*:
        ```sql
        INSERT INTO dbo.Users (Username, PasswordHash, FullName, Email, IsActive) VALUES (?, ?, ?, ?, ?)
        ```
    *   *Step 2 (Assign role)*:
        ```sql
        INSERT INTO dbo.UserRoles (UserID, RoleID) VALUES (?, (SELECT RoleID FROM dbo.Roles WHERE RoleName = ?))
        ```
*   **Modify User**:
    *   *Update credentials*:
        ```sql
        UPDATE dbo.Users SET FullName = ?, Email = ?, IsActive = ?, UpdatedAt = GETDATE() WHERE UserID = ?
        ```
    *   *Update roles*:
        ```sql
        UPDATE dbo.UserRoles SET RoleID = (SELECT RoleID FROM dbo.Roles WHERE RoleName = ?) WHERE UserID = ?
        ```
*   **Retrieve User (Single / List)**:
    ```sql
    SELECT u.UserID, u.Username, u.FullName, u.Email, u.IsActive, r.RoleName 
    FROM dbo.Users u 
    INNER JOIN dbo.UserRoles ur ON u.UserID = ur.UserID 
    INNER JOIN dbo.Roles r ON ur.RoleID = r.RoleID 
    -- (Optionally filtered: WHERE u.UserID = ?)
    ```
*   **Shift Controls (Logins & Closing)**:
    *   *Start shift*:
        ```sql
        INSERT INTO dbo.ShiftSessions (UserID, TerminalID, StartTime, OpeningCash, Status) VALUES (?, ?, GETDATE(), ?, 'OPEN')
        ```
    *   *Check active shift*:
        ```sql
        SELECT s.ShiftID, s.UserID, s.TerminalID, s.StartTime, s.OpeningCash, s.Status, u.FullName 
        FROM dbo.ShiftSessions s 
        INNER JOIN dbo.Users u ON s.UserID = u.UserID 
        WHERE s.UserID = ? AND s.Status = 'OPEN'
        ```
    *   *Close shift*:
        ```sql
        UPDATE dbo.ShiftSessions SET EndTime = GETDATE(), ClosingCash = ?, Status = 'CLOSED' WHERE ShiftID = ?
        ```
    *   *Shift History*:
        ```sql
        SELECT s.ShiftID, s.UserID, s.TerminalID, s.StartTime, s.EndTime, s.OpeningCash, s.ClosingCash, s.Status, u.FullName 
        FROM dbo.ShiftSessions s 
        INNER JOIN dbo.Users u ON s.UserID = u.UserID 
        ORDER BY s.StartTime DESC
        ```
*   **Read System Audit Trails**:
    ```sql
    SELECT LogID, ActionType, TargetTable, RecordID, ExecutedBy, OldValue, NewValue, Timestamp 
    FROM dbo.AuditLogs ORDER BY Timestamp DESC
    ```

### 6.2 Inventory Registry ([ProductDAOImpl.java](file:///c:/Users/User/Desktop/supermarket/src/main/java/com/supermarket/erp/dao/ProductDAOImpl.java))

*   **Create Product**:
    ```sql
    INSERT INTO dbo.Products (SKU, ProductName, Description, CategoryID, BrandID, SupplierID, CostPrice, RetailPrice, StockQuantity, MinimumStockLevel, IsPerishable, ExpiryDate, AisleLocation, ProductImage, CreatedAt, UpdatedAt) 
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, GETDATE(), GETDATE())
    ```
*   **Update Product**:
    ```sql
    UPDATE dbo.Products SET SKU = ?, ProductName = ?, Description = ?, CategoryID = ?, BrandID = ?, SupplierID = ?, CostPrice = ?, RetailPrice = ?, StockQuantity = ?, MinimumStockLevel = ?, IsPerishable = ?, ExpiryDate = ?, AisleLocation = ?, ProductImage = ?, UpdatedAt = GETDATE() WHERE ProductID = ?
    ```
*   **Delete Product**:
    ```sql
    DELETE FROM dbo.Products WHERE ProductID = ?
    ```
*   **Query Product Profiles (Single / Scan / Search)**:
    ```sql
    SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName 
    FROM dbo.Products p 
    LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID 
    LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID 
    LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID
    -- (WHERE p.ProductID = ? OR p.SKU = ? OR p.SKU LIKE ? OR p.ProductName LIKE ? OR c.CategoryName LIKE ?)
    ```
*   **Warning Stock Feeds (Views)**:
    *   *Low Stock Alerts*:
        ```sql
        SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName 
        FROM dbo.vw_OutofStockProducts v 
        INNER JOIN dbo.Products p ON v.ProductID = p.ProductID 
        LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID 
        LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID 
        LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID
        ```
    *   *Near Expiry warning levels*:
        ```sql
        SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName 
        FROM dbo.vw_NearExpiryProducts v 
        INNER JOIN dbo.Products p ON v.ProductID = p.ProductID 
        LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID 
        LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID 
        LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID
        ```
*   **Read & Clear Alerts**:
    *   *Fetch Alerts*:
        ```sql
        SELECT AlertID, AlertType, AlertMessage, TargetID, IsRead, CreatedAt FROM dbo.SystemAlerts WHERE IsRead = 0 ORDER BY CreatedAt DESC
        ```
    *   *Mark Read*:
        ```sql
        UPDATE dbo.SystemAlerts SET IsRead = 1 WHERE AlertID = ?
        ```

### 6.3 Point of Sale Checkout ([SaleDAOImpl.java](file:///c:/Users/User/Desktop/supermarket/src/main/java/com/supermarket/erp/dao/SaleDAOImpl.java))

The finalization of a checkout coordinates multiple steps inside a single transactional block:
1.  **Register Invoice Header (Stored Procedure)**:
    ```sql
    {call dbo.sp_CreateSaleHeader(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}
    ```
2.  **Add Batch Items (Stored Procedure)**:
    ```sql
    {call dbo.sp_AddSaleItem(?, ?, ?, ?, ?, ?, ?)}
    ```
3.  **Process Payment Record**:
    ```sql
    INSERT INTO dbo.Payments (SaleID, PaymentMethod, AmountPaid, TransactionRef, PaymentDate) VALUES (?, ?, ?, ?, GETDATE())
    ```
4.  **Issue Loyalty Points** (Calculated as `$NetAmount / 10.0`):
    ```sql
    UPDATE dbo.LoyaltyCustomers SET LoyaltyPoints = LoyaltyPoints + ? WHERE CustomerID = ?
    ```
5.  **Search Invoices**:
    ```sql
    SELECT s.*, u.FullName AS CashierName, c.FullName AS CustomerName 
    FROM dbo.Sales s 
    INNER JOIN dbo.Users u ON s.UserID = u.UserID 
    LEFT JOIN dbo.LoyaltyCustomers c ON s.CustomerID = c.CustomerID 
    ORDER BY s.SaleDate DESC
    ```

### 6.4 Supplier restocking orders ([SupplierDAOImpl.java](file:///c:/Users/User/Desktop/supermarket/src/main/java/com/supermarket/erp/dao/SupplierDAOImpl.java))

*   **Place Purchase Order**:
    *   *Write order Header*:
        ```sql
        INSERT INTO dbo.Purchases (SupplierID, OrderDate, TotalAmount, Status) VALUES (?, GETDATE(), ?, 'PENDING')
        ```
    *   *Write order batch Items*:
        ```sql
        INSERT INTO dbo.PurchaseItems (PurchaseID, ProductID, Quantity, CostPrice) VALUES (?, ?, ?, ?)
        ```
*   **Mark Stock Received (Stored Procedure)**:
    ```sql
    {call dbo.sp_ReceivePurchaseOrder(?)}
    ```

### 6.5 Reports & Dashboard Analytics ([ReportDAOImpl.java](file:///c:/Users/User/Desktop/supermarket/src/main/java/com/supermarket/erp/dao/ReportDAOImpl.java))

*   **Shift Settlement Reports (Stored Procedure)**:
    ```sql
    {call dbo.sp_DailySalesSettlement(?)}
    ```
*   **Product Performance Reports (Stored Procedure)**:
    ```sql
    {call dbo.sp_MonthlyCategoryPerformance(?, ?)}
    ```
*   **Today KPI Stats**:
    ```sql
    SELECT 
      ISNULL(SUM(NetAmount), 0) AS Revenue, 
      ISNULL(SUM(dbo.fn_GetTotalTransactionProfit(SaleID)), 0) AS Profit, 
      COUNT(1) AS Transactions 
    FROM dbo.Sales 
    WHERE CAST(SaleDate AS DATE) = CAST(GETDATE() AS DATE)
    ```
*   **Alert Warning Counts**:
    ```sql
    SELECT COUNT(1) FROM dbo.vw_OutofStockProducts
    SELECT COUNT(1) FROM dbo.Products WHERE IsPerishable = 1 AND ExpiryDate < CAST(GETDATE() AS DATE)
    SELECT COUNT(1) FROM dbo.vw_NearExpiryProducts WHERE ExpiryDate >= CAST(GETDATE() AS DATE)
    ```
*   **Dashboard Visual Charts**:
    *   *Category Distribution*:
        ```sql
        SELECT c.CategoryName, SUM(si.TotalPrice) AS Revenue 
        FROM dbo.SaleItems si 
        INNER JOIN dbo.Products p ON si.ProductID = p.ProductID 
        INNER JOIN dbo.Categories c ON p.CategoryID = c.CategoryID 
        GROUP BY c.CategoryName
        ```
    *   *Sales Analytics ledger history (Last 7 Days)*:
        ```sql
        SELECT LedgerDate, Revenue, Profit FROM dbo.SalesAnalyticsLedger 
        WHERE LedgerDate >= DATEADD(day, -7, CAST(GETDATE() AS DATE)) 
        ORDER BY LedgerDate ASC
        ```
