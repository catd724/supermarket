-- ========================================================
-- ENTERPRISE SUPERMARKET MANAGEMENT SYSTEM (ESMS)
-- COMPLETE DATABASE INITIALIZATION SCRIPT
-- ========================================================

SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'ESMS')
BEGIN
    CREATE DATABASE ESMS;
END
GO

USE ESMS;
GO

-- ========================================================
-- DROP EXISTING OBJECTS IN CORRECT REVERSE DEPENDENCY ORDER
-- ========================================================
IF OBJECT_ID('dbo.trg_ReduceStockOnSale', 'TR') IS NOT NULL DROP TRIGGER dbo.trg_ReduceStockOnSale;
IF OBJECT_ID('dbo.trg_LowStockAlert', 'TR') IS NOT NULL DROP TRIGGER dbo.trg_LowStockAlert;
IF OBJECT_ID('dbo.trg_LowStockAlert_Insert', 'TR') IS NOT NULL DROP TRIGGER dbo.trg_LowStockAlert_Insert;
IF OBJECT_ID('dbo.trg_AuditProducts', 'TR') IS NOT NULL DROP TRIGGER dbo.trg_AuditProducts;
IF OBJECT_ID('dbo.trg_AuditUsers', 'TR') IS NOT NULL DROP TRIGGER dbo.trg_AuditUsers;
IF OBJECT_ID('dbo.trg_AuditSales', 'TR') IS NOT NULL DROP TRIGGER dbo.trg_AuditSales;
GO

IF OBJECT_ID('dbo.SaleItems', 'U') IS NOT NULL DROP TABLE dbo.SaleItems;
IF OBJECT_ID('dbo.Payments', 'U') IS NOT NULL DROP TABLE dbo.Payments;
IF OBJECT_ID('dbo.Sales', 'U') IS NOT NULL DROP TABLE dbo.Sales;
IF OBJECT_ID('dbo.ShiftSessions', 'U') IS NOT NULL DROP TABLE dbo.ShiftSessions;
IF OBJECT_ID('dbo.UserRoles', 'U') IS NOT NULL DROP TABLE dbo.UserRoles;
IF OBJECT_ID('dbo.Users', 'U') IS NOT NULL DROP TABLE dbo.Users;
IF OBJECT_ID('dbo.Roles', 'U') IS NOT NULL DROP TABLE dbo.Roles;
IF OBJECT_ID('dbo.PurchaseItems', 'U') IS NOT NULL DROP TABLE dbo.PurchaseItems;
IF OBJECT_ID('dbo.Purchases', 'U') IS NOT NULL DROP TABLE dbo.Purchases;
IF OBJECT_ID('dbo.Products', 'U') IS NOT NULL DROP TABLE dbo.Products;
IF OBJECT_ID('dbo.Categories', 'U') IS NOT NULL DROP TABLE dbo.Categories;
IF OBJECT_ID('dbo.Brands', 'U') IS NOT NULL DROP TABLE dbo.Brands;
IF OBJECT_ID('dbo.Suppliers', 'U') IS NOT NULL DROP TABLE dbo.Suppliers;
IF OBJECT_ID('dbo.LoyaltyCustomers', 'U') IS NOT NULL DROP TABLE dbo.LoyaltyCustomers;
IF OBJECT_ID('dbo.SystemAlerts', 'U') IS NOT NULL DROP TABLE dbo.SystemAlerts;
IF OBJECT_ID('dbo.AuditLogs', 'U') IS NOT NULL DROP TABLE dbo.AuditLogs;
IF OBJECT_ID('dbo.SalesAnalyticsLedger', 'U') IS NOT NULL DROP TABLE dbo.SalesAnalyticsLedger;
GO

-- ========================================================
-- 1. TABLE CREATION
-- ========================================================

-- Roles Table
CREATE TABLE dbo.Roles (
    RoleID INT IDENTITY(1,1) PRIMARY KEY,
    RoleName VARCHAR(50) NOT NULL UNIQUE,
    Description VARCHAR(255) NULL
);

-- Users Table
CREATE TABLE dbo.Users (
    UserID INT IDENTITY(1,1) PRIMARY KEY,
    Username VARCHAR(50) NOT NULL UNIQUE,
    PasswordHash VARCHAR(255) NOT NULL,
    FullName VARCHAR(100) NOT NULL,
    Email VARCHAR(100) NOT NULL,
    IsActive BIT NOT NULL DEFAULT 1,
    CreatedAt DATETIME NOT NULL DEFAULT GETDATE(),
    UpdatedAt DATETIME NOT NULL DEFAULT GETDATE()
);

-- UserRoles Table (Composite PK)
CREATE TABLE dbo.UserRoles (
    UserID INT NOT NULL,
    RoleID INT NOT NULL,
    PRIMARY KEY (UserID, RoleID),
    CONSTRAINT FK_UserRoles_Users FOREIGN KEY (UserID) REFERENCES dbo.Users(UserID) ON DELETE CASCADE,
    CONSTRAINT FK_UserRoles_Roles FOREIGN KEY (RoleID) REFERENCES dbo.Roles(RoleID) ON DELETE CASCADE
);

-- ShiftSessions Table
CREATE TABLE dbo.ShiftSessions (
    ShiftID INT IDENTITY(1,1) PRIMARY KEY,
    UserID INT NOT NULL,
    TerminalID VARCHAR(50) NOT NULL,
    StartTime DATETIME NOT NULL DEFAULT GETDATE(),
    EndTime DATETIME NULL,
    OpeningCash DECIMAL(10,2) NOT NULL CHECK (OpeningCash >= 0),
    ClosingCash DECIMAL(10,2) NULL CHECK (ClosingCash >= 0),
    Status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (Status IN ('OPEN', 'CLOSED')),
    CONSTRAINT FK_ShiftSessions_Users FOREIGN KEY (UserID) REFERENCES dbo.Users(UserID) ON DELETE CASCADE
);

-- Categories Table
CREATE TABLE dbo.Categories (
    CategoryID INT IDENTITY(1,1) PRIMARY KEY,
    CategoryName VARCHAR(100) NOT NULL UNIQUE,
    Description VARCHAR(255) NULL
);

-- Brands Table
CREATE TABLE dbo.Brands (
    BrandID INT IDENTITY(1,1) PRIMARY KEY,
    BrandName VARCHAR(100) NOT NULL UNIQUE,
    Description VARCHAR(255) NULL
);

-- Suppliers Table
CREATE TABLE dbo.Suppliers (
    SupplierID INT IDENTITY(1,1) PRIMARY KEY,
    CompanyName VARCHAR(100) NOT NULL,
    ContactPerson VARCHAR(100) NOT NULL,
    TaxID VARCHAR(50) NULL,
    Address VARCHAR(255) NULL,
    Phone VARCHAR(50) NOT NULL,
    Email VARCHAR(100) NOT NULL,
    CreatedAt DATETIME NOT NULL DEFAULT GETDATE()
);

-- Products Table (Highly Normalized)
CREATE TABLE dbo.Products (
    ProductID INT IDENTITY(1,1) PRIMARY KEY,
    SKU VARCHAR(50) NOT NULL UNIQUE,
    ProductName VARCHAR(150) NOT NULL,
    Description VARCHAR(255) NULL,
    CategoryID INT NULL,
    BrandID INT NULL,
    SupplierID INT NULL,
    CostPrice DECIMAL(10,2) NOT NULL CHECK (CostPrice >= 0),
    RetailPrice DECIMAL(10,2) NOT NULL CHECK (RetailPrice >= 0),
    StockQuantity INT NOT NULL DEFAULT 0 CHECK (StockQuantity >= 0),
    MinimumStockLevel INT NOT NULL DEFAULT 10 CHECK (MinimumStockLevel >= 0),
    IsPerishable BIT NOT NULL DEFAULT 0,
    ExpiryDate DATE NULL,
    AisleLocation VARCHAR(50) NULL,
    ProductImage VARBINARY(MAX) NULL,
    CreatedAt DATETIME NOT NULL DEFAULT GETDATE(),
    UpdatedAt DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_Products_Categories FOREIGN KEY (CategoryID) REFERENCES dbo.Categories(CategoryID) ON DELETE SET NULL,
    CONSTRAINT FK_Products_Brands FOREIGN KEY (BrandID) REFERENCES dbo.Brands(BrandID) ON DELETE SET NULL,
    CONSTRAINT FK_Products_Suppliers FOREIGN KEY (SupplierID) REFERENCES dbo.Suppliers(SupplierID) ON DELETE SET NULL,
    CONSTRAINT CK_Price_Check CHECK (RetailPrice >= CostPrice)
);

-- LoyaltyCustomers Table
CREATE TABLE dbo.LoyaltyCustomers (
    CustomerID INT IDENTITY(1,1) PRIMARY KEY,
    FullName VARCHAR(100) NOT NULL,
    Phone VARCHAR(50) NOT NULL UNIQUE,
    Email VARCHAR(100) NULL,
    LoyaltyPoints INT NOT NULL DEFAULT 0 CHECK (LoyaltyPoints >= 0),
    CreatedAt DATETIME NOT NULL DEFAULT GETDATE()
);

-- Sales Table
CREATE TABLE dbo.Sales (
    SaleID INT IDENTITY(1,1) PRIMARY KEY,
    InvoiceNumber VARCHAR(50) NOT NULL UNIQUE,
    UserID INT NOT NULL,
    CustomerID INT NULL,
    SaleDate DATETIME NOT NULL DEFAULT GETDATE(),
    SubTotal DECIMAL(10,2) NOT NULL CHECK (SubTotal >= 0),
    TaxAmount DECIMAL(10,2) NOT NULL CHECK (TaxAmount >= 0),
    TotalDiscount DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (TotalDiscount >= 0),
    NetAmount DECIMAL(10,2) NOT NULL CHECK (NetAmount >= 0),
    PaymentMethod VARCHAR(50) NOT NULL,
    TerminalID VARCHAR(50) NOT NULL,
    CONSTRAINT FK_Sales_Users FOREIGN KEY (UserID) REFERENCES dbo.Users(UserID) ON DELETE CASCADE,
    CONSTRAINT FK_Sales_LoyaltyCustomers FOREIGN KEY (CustomerID) REFERENCES dbo.LoyaltyCustomers(CustomerID) ON DELETE SET NULL
);

-- SaleItems Table (Composite PK)
CREATE TABLE dbo.SaleItems (
    SaleID INT NOT NULL,
    ProductID INT NOT NULL,
    Quantity INT NOT NULL CHECK (Quantity > 0),
    CostPrice DECIMAL(10,2) NOT NULL CHECK (CostPrice >= 0),
    RetailPrice DECIMAL(10,2) NOT NULL CHECK (RetailPrice >= 0),
    UnitDiscount DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (UnitDiscount >= 0),
    TotalPrice DECIMAL(10,2) NOT NULL CHECK (TotalPrice >= 0),
    PRIMARY KEY (SaleID, ProductID),
    CONSTRAINT FK_SaleItems_Sales FOREIGN KEY (SaleID) REFERENCES dbo.Sales(SaleID) ON DELETE CASCADE,
    CONSTRAINT FK_SaleItems_Products FOREIGN KEY (ProductID) REFERENCES dbo.Products(ProductID) ON DELETE CASCADE
);

-- Payments Table
CREATE TABLE dbo.Payments (
    PaymentID INT IDENTITY(1,1) PRIMARY KEY,
    SaleID INT NOT NULL,
    PaymentMethod VARCHAR(50) NOT NULL,
    AmountPaid DECIMAL(10,2) NOT NULL CHECK (AmountPaid >= 0),
    TransactionRef VARCHAR(100) NULL,
    PaymentDate DATETIME NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_Payments_Sales FOREIGN KEY (SaleID) REFERENCES dbo.Sales(SaleID) ON DELETE CASCADE
);

-- Purchases Table (Stock restocking)
CREATE TABLE dbo.Purchases (
    PurchaseID INT IDENTITY(1,1) PRIMARY KEY,
    SupplierID INT NOT NULL,
    OrderDate DATETIME NOT NULL DEFAULT GETDATE(),
    ReceivedDate DATETIME NULL,
    TotalAmount DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (TotalAmount >= 0),
    Status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (Status IN ('PENDING', 'RECEIVED', 'CANCELLED')),
    CONSTRAINT FK_Purchases_Suppliers FOREIGN KEY (SupplierID) REFERENCES dbo.Suppliers(SupplierID) ON DELETE CASCADE
);

-- PurchaseItems Table (Composite PK)
CREATE TABLE dbo.PurchaseItems (
    PurchaseID INT NOT NULL,
    ProductID INT NOT NULL,
    Quantity INT NOT NULL CHECK (Quantity > 0),
    CostPrice DECIMAL(10,2) NOT NULL CHECK (CostPrice >= 0),
    PRIMARY KEY (PurchaseID, ProductID),
    CONSTRAINT FK_PurchaseItems_Purchases FOREIGN KEY (PurchaseID) REFERENCES dbo.Purchases(PurchaseID) ON DELETE CASCADE,
    CONSTRAINT FK_PurchaseItems_Products FOREIGN KEY (ProductID) REFERENCES dbo.Products(ProductID) ON DELETE CASCADE
);

-- SystemAlerts Table
CREATE TABLE dbo.SystemAlerts (
    AlertID INT IDENTITY(1,1) PRIMARY KEY,
    AlertType VARCHAR(50) NOT NULL,
    AlertMessage VARCHAR(255) NOT NULL,
    TargetID INT NOT NULL,
    IsRead BIT NOT NULL DEFAULT 0,
    CreatedAt DATETIME NOT NULL DEFAULT GETDATE()
);

-- AuditLogs Table
CREATE TABLE dbo.AuditLogs (
    LogID INT IDENTITY(1,1) PRIMARY KEY,
    ActionType VARCHAR(10) NOT NULL CHECK (ActionType IN ('INSERT', 'UPDATE', 'DELETE')),
    TargetTable VARCHAR(50) NOT NULL,
    RecordID INT NOT NULL,
    ExecutedBy VARCHAR(100) NULL,
    OldValue NVARCHAR(MAX) NULL,
    NewValue NVARCHAR(MAX) NULL,
    Timestamp DATETIME NOT NULL DEFAULT GETDATE()
);

-- SalesAnalyticsLedger Table (for quick financial retrieval)
CREATE TABLE dbo.SalesAnalyticsLedger (
    LedgerDate DATE PRIMARY KEY,
    Revenue DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (Revenue >= 0),
    Cost DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (Cost >= 0),
    Profit DECIMAL(10,2) NOT NULL DEFAULT 0,
    TransactionCount INT NOT NULL DEFAULT 0 CHECK (TransactionCount >= 0)
);
GO

-- ========================================================
-- 2. NON-CLUSTERED INDEXES ON SEARCH FIELDS
-- ========================================================
CREATE NONCLUSTERED INDEX IX_Products_SKU ON dbo.Products(SKU);
CREATE NONCLUSTERED INDEX IX_Products_ProductName ON dbo.Products(ProductName);
CREATE NONCLUSTERED INDEX IX_Products_ExpiryDate ON dbo.Products(ExpiryDate) WHERE ExpiryDate IS NOT NULL;
CREATE NONCLUSTERED INDEX IX_Sales_SaleDate ON dbo.Sales(SaleDate);
CREATE NONCLUSTERED INDEX IX_LoyaltyCustomers_Phone ON dbo.LoyaltyCustomers(Phone);
GO

-- ========================================================
-- 3. FUNCTIONS
-- ========================================================
IF OBJECT_ID('dbo.fn_GetTotalTransactionProfit', 'FN') IS NOT NULL DROP FUNCTION dbo.fn_GetTotalTransactionProfit;
GO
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
GO

-- ========================================================
-- 4. VIEWS
-- ========================================================
IF OBJECT_ID('dbo.vw_NearExpiryProducts', 'V') IS NOT NULL DROP VIEW dbo.vw_NearExpiryProducts;
GO
CREATE VIEW dbo.vw_NearExpiryProducts AS
SELECT 
    ProductID, 
    SKU, 
    ProductName, 
    ExpiryDate, 
    StockQuantity,
    DATEDIFF(day, CAST(GETDATE() AS DATE), ExpiryDate) AS DaysUntilExpiry,
    CASE 
        WHEN ExpiryDate < CAST(GETDATE() AS DATE) THEN 'EXPIRED'
        WHEN DATEDIFF(day, CAST(GETDATE() AS DATE), ExpiryDate) <= 7 THEN 'CRITICAL (<= 7 days)'
        WHEN DATEDIFF(day, CAST(GETDATE() AS DATE), ExpiryDate) <= 15 THEN 'WARNING (<= 15 days)'
        ELSE 'ATTENTION (<= 30 days)'
    END AS ExpiryStatus
FROM dbo.Products
WHERE IsPerishable = 1 
  AND ExpiryDate IS NOT NULL 
  AND ExpiryDate <= DATEADD(day, 30, CAST(GETDATE() AS DATE));
GO

IF OBJECT_ID('dbo.vw_OutofStockProducts', 'V') IS NOT NULL DROP VIEW dbo.vw_OutofStockProducts;
GO
CREATE VIEW dbo.vw_OutofStockProducts AS
SELECT 
    ProductID, 
    SKU, 
    ProductName, 
    StockQuantity, 
    MinimumStockLevel, 
    AisleLocation
FROM dbo.Products
WHERE StockQuantity <= MinimumStockLevel;
GO

IF OBJECT_ID('dbo.vw_ProductMargins', 'V') IS NOT NULL DROP VIEW dbo.vw_ProductMargins;
GO
CREATE VIEW dbo.vw_ProductMargins AS
SELECT 
    ProductID, 
    SKU, 
    ProductName, 
    CostPrice, 
    RetailPrice,
    (RetailPrice - CostPrice) AS UnitProfit,
    CASE 
        WHEN RetailPrice > 0 THEN ROUND(((RetailPrice - CostPrice) / RetailPrice) * 100, 2)
        ELSE 0 
    END AS MarginPercentage
FROM dbo.Products;
GO

-- ========================================================
-- 5. TRIGGERS
-- ========================================================

-- Trigger 1: Auto Inventory Reduction
CREATE TRIGGER dbo.trg_ReduceStockOnSale
ON dbo.SaleItems
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE p
    SET p.StockQuantity = p.StockQuantity - i.Quantity,
        p.UpdatedAt = GETDATE()
    FROM dbo.Products p
    INNER JOIN inserted i ON p.ProductID = i.ProductID;
END;
GO

-- Trigger 2: Low Stock Alerts
CREATE TRIGGER dbo.trg_LowStockAlert
ON dbo.Products
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO dbo.SystemAlerts (AlertType, AlertMessage, TargetID)
    SELECT 
        'LOW_STOCK', 
        'Product ' + i.ProductName + ' (SKU: ' + i.SKU + ') has dropped below threshold. Current: ' + CAST(i.StockQuantity AS VARCHAR) + ', Minimum Required: ' + CAST(i.MinimumStockLevel AS VARCHAR), 
        i.ProductID
    FROM inserted i
    INNER JOIN deleted d ON i.ProductID = d.ProductID
    WHERE i.StockQuantity <= i.MinimumStockLevel 
      AND d.StockQuantity > d.MinimumStockLevel;
END;
GO

CREATE TRIGGER dbo.trg_LowStockAlert_Insert
ON dbo.Products
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO dbo.SystemAlerts (AlertType, AlertMessage, TargetID)
    SELECT 
        'LOW_STOCK', 
        'Product ' + i.ProductName + ' (SKU: ' + i.SKU + ') was added with low stock. Current: ' + CAST(i.StockQuantity AS VARCHAR) + ', Minimum Required: ' + CAST(i.MinimumStockLevel AS VARCHAR), 
        i.ProductID
    FROM inserted i
    WHERE i.StockQuantity <= i.MinimumStockLevel;
END;
GO

-- Trigger 3: Audit Triggers
CREATE TRIGGER dbo.trg_AuditProducts
ON dbo.Products
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @Action VARCHAR(10);
    IF EXISTS(SELECT * FROM inserted) AND EXISTS(SELECT * FROM deleted)
        SET @Action = 'UPDATE';
    ELSE IF EXISTS(SELECT * FROM inserted)
        SET @Action = 'INSERT';
    ELSE
        SET @Action = 'DELETE';

    IF @Action = 'INSERT'
    BEGIN
        INSERT INTO dbo.AuditLogs (ActionType, TargetTable, RecordID, ExecutedBy, NewValue)
        SELECT 'INSERT', 'Products', ProductID, SYSTEM_USER, 
               (SELECT ProductID, SKU, ProductName, CostPrice, RetailPrice, StockQuantity, MinimumStockLevel FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
        FROM inserted;
    END
    ELSE IF @Action = 'UPDATE'
    BEGIN
        INSERT INTO dbo.AuditLogs (ActionType, TargetTable, RecordID, ExecutedBy, OldValue, NewValue)
        SELECT 'UPDATE', 'Products', i.ProductID, SYSTEM_USER, 
               (SELECT d.ProductID, d.SKU, d.ProductName, d.CostPrice, d.RetailPrice, d.StockQuantity, d.MinimumStockLevel FROM deleted d WHERE d.ProductID = i.ProductID FOR JSON PATH, WITHOUT_ARRAY_WRAPPER),
               (SELECT ins.ProductID, ins.SKU, ins.ProductName, ins.CostPrice, ins.RetailPrice, ins.StockQuantity, ins.MinimumStockLevel FROM inserted ins WHERE ins.ProductID = i.ProductID FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
        FROM inserted i;
    END
    ELSE IF @Action = 'DELETE'
    BEGIN
        INSERT INTO dbo.AuditLogs (ActionType, TargetTable, RecordID, ExecutedBy, OldValue)
        SELECT 'DELETE', 'Products', ProductID, SYSTEM_USER, 
               (SELECT ProductID, SKU, ProductName, CostPrice, RetailPrice, StockQuantity, MinimumStockLevel FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
        FROM deleted;
    END
END;
GO

CREATE TRIGGER dbo.trg_AuditUsers
ON dbo.Users
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @Action VARCHAR(10);
    IF EXISTS(SELECT * FROM inserted) AND EXISTS(SELECT * FROM deleted)
        SET @Action = 'UPDATE';
    ELSE IF EXISTS(SELECT * FROM inserted)
        SET @Action = 'INSERT';
    ELSE
        SET @Action = 'DELETE';

    IF @Action = 'INSERT'
    BEGIN
        INSERT INTO dbo.AuditLogs (ActionType, TargetTable, RecordID, ExecutedBy, NewValue)
        SELECT 'INSERT', 'Users', UserID, SYSTEM_USER, 
               (SELECT UserID, Username, FullName, Email, IsActive FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
        FROM inserted;
    END
    ELSE IF @Action = 'UPDATE'
    BEGIN
        INSERT INTO dbo.AuditLogs (ActionType, TargetTable, RecordID, ExecutedBy, OldValue, NewValue)
        SELECT 'UPDATE', 'Users', i.UserID, SYSTEM_USER, 
               (SELECT d.UserID, d.Username, d.FullName, d.Email, d.IsActive FROM deleted d WHERE d.UserID = i.UserID FOR JSON PATH, WITHOUT_ARRAY_WRAPPER),
               (SELECT ins.UserID, ins.Username, ins.FullName, ins.Email, ins.IsActive FROM inserted ins WHERE ins.UserID = i.UserID FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
        FROM inserted i;
    END
    ELSE IF @Action = 'DELETE'
    BEGIN
        INSERT INTO dbo.AuditLogs (ActionType, TargetTable, RecordID, ExecutedBy, OldValue)
        SELECT 'DELETE', 'Users', UserID, SYSTEM_USER, 
               (SELECT UserID, Username, FullName, Email, IsActive FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
        FROM deleted;
    END
END;
GO

CREATE TRIGGER dbo.trg_AuditSales
ON dbo.Sales
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO dbo.AuditLogs (ActionType, TargetTable, RecordID, ExecutedBy, NewValue)
    SELECT 'INSERT', 'Sales', SaleID, SYSTEM_USER, 
           (SELECT SaleID, InvoiceNumber, TotalDiscount, NetAmount, PaymentMethod FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
    FROM inserted;
END;
GO

-- ========================================================
-- 6. STORED PROCEDURES
-- ========================================================
IF OBJECT_ID('dbo.sp_CreateSaleHeader', 'P') IS NOT NULL DROP PROCEDURE dbo.sp_CreateSaleHeader;
GO
CREATE PROCEDURE dbo.sp_CreateSaleHeader
    @InvoiceNumber VARCHAR(50),
    @UserID INT,
    @CustomerID INT = NULL,
    @SubTotal DECIMAL(10,2),
    @TaxAmount DECIMAL(10,2),
    @TotalDiscount DECIMAL(10,2),
    @NetAmount DECIMAL(10,2),
    @PaymentMethod VARCHAR(50),
    @TerminalID VARCHAR(50),
    @SaleID INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    BEGIN TRY
        BEGIN TRANSACTION;
        
        INSERT INTO dbo.Sales (InvoiceNumber, UserID, CustomerID, SaleDate, SubTotal, TaxAmount, TotalDiscount, NetAmount, PaymentMethod, TerminalID)
        VALUES (@InvoiceNumber, @UserID, @CustomerID, GETDATE(), @SubTotal, @TaxAmount, @TotalDiscount, @NetAmount, @PaymentMethod, @TerminalID);
        
        SET @SaleID = SCOPE_IDENTITY();
        
        -- Insert or Update ledger for the day
        DECLARE @SaleDateOnly DATE = CAST(GETDATE() AS DATE);
        IF EXISTS (SELECT 1 FROM dbo.SalesAnalyticsLedger WHERE LedgerDate = @SaleDateOnly)
        BEGIN
            UPDATE dbo.SalesAnalyticsLedger
            SET TransactionCount = TransactionCount + 1
            WHERE LedgerDate = @SaleDateOnly;
        END
        ELSE
        BEGIN
            INSERT INTO dbo.SalesAnalyticsLedger (LedgerDate, Revenue, Cost, Profit, TransactionCount)
            VALUES (@SaleDateOnly, 0, 0, 0, 1);
        END
        
        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0
            ROLLBACK TRANSACTION;
        ;THROW;
    END CATCH
END;
GO

IF OBJECT_ID('dbo.sp_AddSaleItem', 'P') IS NOT NULL DROP PROCEDURE dbo.sp_AddSaleItem;
GO
CREATE PROCEDURE dbo.sp_AddSaleItem
    @SaleID INT,
    @ProductID INT,
    @Quantity INT,
    @CostPrice DECIMAL(10,2),
    @RetailPrice DECIMAL(10,2),
    @UnitDiscount DECIMAL(10,2),
    @TotalPrice DECIMAL(10,2)
AS
BEGIN
    SET NOCOUNT ON;
    BEGIN TRY
        BEGIN TRANSACTION;
        
        INSERT INTO dbo.SaleItems (SaleID, ProductID, Quantity, CostPrice, RetailPrice, UnitDiscount, TotalPrice)
        VALUES (@SaleID, @ProductID, @Quantity, @CostPrice, @RetailPrice, @UnitDiscount, @TotalPrice);
        
        -- Update financial ledger
        DECLARE @SaleDateOnly DATE;
        SELECT @SaleDateOnly = CAST(SaleDate AS DATE) FROM dbo.Sales WHERE SaleID = @SaleID;
        
        DECLARE @ItemCost DECIMAL(10,2) = @Quantity * @CostPrice;
        DECLARE @ItemRevenue DECIMAL(10,2) = @TotalPrice;
        DECLARE @ItemProfit DECIMAL(10,2) = @ItemRevenue - @ItemCost;
        
        UPDATE dbo.SalesAnalyticsLedger
        SET Revenue = Revenue + @ItemRevenue,
            Cost = Cost + @ItemCost,
            Profit = Profit + @ItemProfit
        WHERE LedgerDate = @SaleDateOnly;
        
        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0
            ROLLBACK TRANSACTION;
        ;THROW;
    END CATCH
END;
GO

IF OBJECT_ID('dbo.sp_DailySalesSettlement', 'P') IS NOT NULL DROP PROCEDURE dbo.sp_DailySalesSettlement;
GO
CREATE PROCEDURE dbo.sp_DailySalesSettlement
    @SettlementDate DATE
AS
BEGIN
    SET NOCOUNT ON;
    SELECT 
        CAST(s.SaleDate AS DATE) AS SettlementDate,
        COUNT(DISTINCT s.SaleID) AS TotalTransactions,
        SUM(s.SubTotal) AS GrossRevenue,
        SUM(s.TaxAmount) AS TotalTaxCollected,
        SUM(s.TotalDiscount) AS TotalDiscountsGiven,
        SUM(s.NetAmount) AS NetRevenue,
        SUM(si.Quantity * si.CostPrice) AS TotalCostOfGoodsSold,
        SUM(si.TotalPrice - (si.Quantity * si.CostPrice)) - SUM(DISTINCT s.TotalDiscount) AS NetProfit
    FROM dbo.Sales s
    INNER JOIN dbo.SaleItems si ON s.SaleID = si.SaleID
    WHERE CAST(s.SaleDate AS DATE) = @SettlementDate
    GROUP BY CAST(s.SaleDate AS DATE);
END;
GO

IF OBJECT_ID('dbo.sp_MonthlyCategoryPerformance', 'P') IS NOT NULL DROP PROCEDURE dbo.sp_MonthlyCategoryPerformance;
GO
CREATE PROCEDURE dbo.sp_MonthlyCategoryPerformance
    @Year INT,
    @Month INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT 
        c.CategoryName,
        SUM(si.Quantity) AS TotalUnitsSold,
        SUM(si.TotalPrice) AS TotalRevenue,
        SUM(si.Quantity * si.CostPrice) AS TotalCost,
        SUM(si.TotalPrice - (si.Quantity * si.CostPrice)) AS GrossProfit,
        CASE 
            WHEN SUM(si.TotalPrice) > 0 THEN ROUND((SUM(si.TotalPrice - (si.Quantity * si.CostPrice)) / SUM(si.TotalPrice)) * 100, 2)
            ELSE 0 
        END AS MarginPercentage
    FROM dbo.SaleItems si
    INNER JOIN dbo.Sales s ON si.SaleID = s.SaleID
    INNER JOIN dbo.Products p ON si.ProductID = p.ProductID
    INNER JOIN dbo.Categories c ON p.CategoryID = c.CategoryID
    WHERE YEAR(s.SaleDate) = @Year AND MONTH(s.SaleDate) = @Month
    GROUP BY c.CategoryName
    ORDER BY TotalRevenue DESC;
END;
GO

IF OBJECT_ID('dbo.sp_ReceivePurchaseOrder', 'P') IS NOT NULL DROP PROCEDURE dbo.sp_ReceivePurchaseOrder;
GO
CREATE PROCEDURE dbo.sp_ReceivePurchaseOrder
    @PurchaseID INT
AS
BEGIN
    SET NOCOUNT ON;
    BEGIN TRY
        BEGIN TRANSACTION;
        
        DECLARE @CurrentStatus VARCHAR(20);
        SELECT @CurrentStatus = Status FROM dbo.Purchases WHERE PurchaseID = @PurchaseID;
        
        IF @CurrentStatus <> 'PENDING'
        BEGIN
            RAISERROR('Purchase order is not in PENDING status.', 16, 1);
            ROLLBACK TRANSACTION;
            RETURN;
        END
        
        DECLARE @ProdID INT, @Qty INT, @NewCost DECIMAL(10,2);
        
        DECLARE item_cursor CURSOR FOR 
        SELECT ProductID, Quantity, CostPrice FROM dbo.PurchaseItems WHERE PurchaseID = @PurchaseID;
        
        OPEN item_cursor;
        FETCH NEXT FROM item_cursor INTO @ProdID, @Qty, @NewCost;
        
        WHILE @@FETCH_STATUS = 0
        BEGIN
            DECLARE @OldQty INT, @OldCost DECIMAL(10,2);
            SELECT @OldQty = StockQuantity, @OldCost = CostPrice FROM dbo.Products WHERE ProductID = @ProdID;
            
            DECLARE @TotalQty INT = @OldQty + @Qty;
            DECLARE @AvgCost DECIMAL(10,2) = @OldCost;
            
            IF @TotalQty > 0
            BEGIN
                SET @AvgCost = ((@OldQty * @OldCost) + (@Qty * @NewCost)) / @TotalQty;
            END
            
            UPDATE dbo.Products
            SET StockQuantity = @TotalQty,
                CostPrice = @AvgCost,
                RetailPrice = CASE WHEN @AvgCost > RetailPrice THEN @AvgCost ELSE RetailPrice END,
                UpdatedAt = GETDATE()
            WHERE ProductID = @ProdID;
            
            FETCH NEXT FROM item_cursor INTO @ProdID, @Qty, @NewCost;
        END
        
        CLOSE item_cursor;
        DEALLOCATE item_cursor;
        
        UPDATE dbo.Purchases
        SET Status = 'RECEIVED',
            ReceivedDate = GETDATE()
        WHERE PurchaseID = @PurchaseID;
        
        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0
            ROLLBACK TRANSACTION;
        IF CURSOR_STATUS('global', 'item_cursor') >= 0
        BEGIN
            CLOSE item_cursor;
            DEALLOCATE item_cursor;
        END
        ;THROW;
    END CATCH
END;
GO

-- ========================================================
-- 7. SEED MOCK SAMPLE DATA
-- ========================================================

-- Roles
INSERT INTO dbo.Roles (RoleName, Description) VALUES
('ADMIN', 'Full Administrative Access'),
('INVENTORY', 'Inventory and Restock Management'),
('CASHIER', 'POS Sales Transactions and Terminals');

-- Users
-- Password for all seed users is 'password123'
-- Hashed using standard BCrypt ($2a$10$.G8P3fUKljgrUq3PnV/FKuESUdkvcK.ZKSD.vLIFSbxHXahe00Oba)
INSERT INTO dbo.Users (Username, PasswordHash, FullName, Email, IsActive) VALUES
('admin', '$2a$10$.G8P3fUKljgrUq3PnV/FKuESUdkvcK.ZKSD.vLIFSbxHXahe00Oba', 'Global Supermarket Admin', 'admin@supermarket.com', 1),
('inventory_mgr', '$2a$10$.G8P3fUKljgrUq3PnV/FKuESUdkvcK.ZKSD.vLIFSbxHXahe00Oba', 'Stock Logistics Manager', 'inventory@supermarket.com', 1),
('cashier01', '$2a$10$.G8P3fUKljgrUq3PnV/FKuESUdkvcK.ZKSD.vLIFSbxHXahe00Oba', 'POS Cashier Station 1', 'cashier01@supermarket.com', 1);

-- Map Roles
INSERT INTO dbo.UserRoles (UserID, RoleID) VALUES
((SELECT UserID FROM dbo.Users WHERE Username='admin'), (SELECT RoleID FROM dbo.Roles WHERE RoleName='ADMIN')),
((SELECT UserID FROM dbo.Users WHERE Username='inventory_mgr'), (SELECT RoleID FROM dbo.Roles WHERE RoleName='INVENTORY')),
((SELECT UserID FROM dbo.Users WHERE Username='cashier01'), (SELECT RoleID FROM dbo.Roles WHERE RoleName='CASHIER'));

-- Categories
INSERT INTO dbo.Categories (CategoryName, Description) VALUES
('Grocery', 'Flour, rice, beans, pasta, etc.'),
('Dairy & Eggs', 'Milk, butter, cheeses, eggs'),
('Beverages', 'Soft drinks, fruit juices, bottled water, tea'),
('Produce', 'Fresh fruits and seasonal vegetables'),
('Household', 'Cleaning supplies, laundry detergents, paper towels');

-- Brands
INSERT INTO dbo.Brands (BrandName, Description) VALUES
('Nestle', 'Confectionery, coffee, milk powder'),
('Coca-Cola', 'Carbonated soft drinks and juices'),
('Great Value', 'Supermarket private-label grocery items'),
('Heinz', 'Condiments, sauces, and canned foods'),
('Dawn', 'Dawn dish washing soaps and liquids');

-- Suppliers
INSERT INTO dbo.Suppliers (CompanyName, ContactPerson, TaxID, Address, Phone, Email) VALUES
('Nestle Distribution Inc.', 'John Miller', 'TX-99887722', '12 Industry Blvd, Dallas, TX', '555-0199', 'orders@nestledist.com'),
('Coca-Cola Bottling Co.', 'Sarah Jenkins', 'TX-11223344', '50 Soda Way, Atlanta, GA', '555-0211', 'supplies@coca-cola.com'),
('Universal Foods Ltd.', 'Robert Chen', 'TX-55443322', '101 Farm Road, Omaha, NE', '555-0322', 'logistics@unifoods.net');

-- Products
INSERT INTO dbo.Products (SKU, ProductName, Description, CategoryID, BrandID, SupplierID, CostPrice, RetailPrice, StockQuantity, MinimumStockLevel, IsPerishable, ExpiryDate, AisleLocation) VALUES
('SKU-GRO-GV01', 'Long Grain White Rice 5kg', 'Standard long grain white rice bag', (SELECT CategoryID FROM dbo.Categories WHERE CategoryName='Grocery'), (SELECT BrandID FROM dbo.Brands WHERE BrandName='Great Value'), (SELECT SupplierID FROM dbo.Suppliers WHERE CompanyName='Universal Foods Ltd.'), 4.50, 6.99, 120, 20, 0, NULL, 'Aisle 3A'),
('SKU-DAI-NEST01', 'Condensed Sweetened Milk 300g', 'Nestle sweetened dairy recipe milk can', (SELECT CategoryID FROM dbo.Categories WHERE CategoryName='Dairy & Eggs'), (SELECT BrandID FROM dbo.Brands WHERE BrandName='Nestle'), (SELECT SupplierID FROM dbo.Suppliers WHERE CompanyName='Nestle Distribution Inc.'), 1.20, 2.49, 15, 25, 1, DATEADD(day, 20, CAST(GETDATE() AS DATE)), 'Aisle 2B'),
('SKU-BEV-COKE01', 'Coca-Cola Can 355ml', 'Classic Coca-Cola carbonated soft drink', (SELECT CategoryID FROM dbo.Categories WHERE CategoryName='Beverages'), (SELECT BrandID FROM dbo.Brands WHERE BrandName='Coca-Cola'), (SELECT SupplierID FROM dbo.Suppliers WHERE CompanyName='Coca-Cola Bottling Co.'), 0.40, 1.25, 250, 50, 1, DATEADD(day, 60, CAST(GETDATE() AS DATE)), 'Aisle 1A'),
('SKU-PRO-UNI01', 'Fresh Organic Bananas 1kg', 'Organic yellow sweet bananas bundle', (SELECT CategoryID FROM dbo.Categories WHERE CategoryName='Produce'), NULL, (SELECT SupplierID FROM dbo.Suppliers WHERE CompanyName='Universal Foods Ltd.'), 0.90, 1.99, 8, 15, 1, DATEADD(day, 4, CAST(GETDATE() AS DATE)), 'Aisle 4B'),
('SKU-HOU-DAWN01', 'Dawn Ultra Dish Soap 500ml', 'Dawn dishwashing liquid platinum formula', (SELECT CategoryID FROM dbo.Categories WHERE CategoryName='Household'), (SELECT BrandID FROM dbo.Brands WHERE BrandName='Dawn'), (SELECT SupplierID FROM dbo.Suppliers WHERE CompanyName='Universal Foods Ltd.'), 1.80, 3.49, 45, 10, 0, NULL, 'Aisle 5C');

-- Loyalty Customers
INSERT INTO dbo.LoyaltyCustomers (FullName, Phone, Email, LoyaltyPoints) VALUES
('Jane Doe', '555-9080', 'jane.doe@gmail.com', 150),
('Mark Smith', '555-8070', 'mark.smith@yahoo.com', 45);

-- Finalized Sales Analytics Pre-population
-- (We populate the analytics ledger to simulate historical sales for charts)
INSERT INTO dbo.SalesAnalyticsLedger (LedgerDate, Revenue, Cost, Profit, TransactionCount) VALUES
(DATEADD(day, -3, CAST(GETDATE() AS DATE)), 450.50, 280.00, 170.50, 12),
(DATEADD(day, -2, CAST(GETDATE() AS DATE)), 620.00, 390.00, 230.00, 18),
(DATEADD(day, -1, CAST(GETDATE() AS DATE)), 710.25, 430.50, 279.75, 22),
(CAST(GETDATE() AS DATE), 0.00, 0.00, 0.00, 0);
GO
