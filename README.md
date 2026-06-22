# Enterprise Supermarket Management System (ESMS)

ESMS is a production-grade, multi-role Supermarket Management System built on a layered MVC + DAO Java architecture, styled with a high-end dark modern UI using JavaFX, and powered by Microsoft SQL Server. All core transactional computations, inventory reductions, audit logging, low stock triggers, cost averaging, and financial ledgers reside natively on the database layer.

---

## Technical Stack
- **Frontend**: Java 21, JavaFX 21, FXML, CSS
- **Database**: Microsoft SQL Server (2016+ compatible, fully tested on SQL Server 2025 Express)
- **Driver / Pooling**: Microsoft JDBC Driver for SQL Server, HikariCP Connection Pool
- **Security**: BCrypt Password Cryptography
- **Build System**: Apache Maven 3.9+

---

## Project Structure Layout
```text
supermarket/
│
├── pom.xml                               # Maven Project build configuration
│
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── supermarket/
        │           └── erp/
        │               ├── Main.java              # Bootstrap entry launcher
        │               ├── MainApp.java           # JavaFX Application class
        │               │
        │               ├── database/
        │               │   └── ConnectionManager.java  # HikariCP pooling manager
        │               │
        │               ├── models/                # Plain Old Java Objects (Entities)
        │               │   ├── User.java
        │               │   ├── Product.java
        │               │   ├── Category.java
        │               │   ├── Brand.java
        │               │   ├── Supplier.java
        │               │   ├── LoyaltyCustomer.java
        │               │   ├── Sale.java
        │               │   ├── SaleItem.java
        │               │   ├── ShiftSession.java
        │               │   ├── AuditLog.java
        │               │   ├── SystemAlert.java
        │               │   ├── Purchase.java
        │               │   └── PurchaseItem.java
        │               │
        │               ├── dao/                   # Decoupled Data Access Interfaces
        │               │   ├── UserDAO.java / UserDAOImpl.java
        │               │   ├── ProductDAO.java / ProductDAOImpl.java
        │               │   ├── SaleDAO.java / SaleDAOImpl.java
        │               │   ├── SupplierDAO.java / SupplierDAOImpl.java
        │               │   └── ReportDAO.java / ReportDAOImpl.java
        │               │
        │               ├── controllers/           # UI Controller Bindings
        │               │   ├── LoginController.java
        │               │   ├── MainShellController.java
        │               │   ├── DashboardController.java
        │               │   ├── POSController.java
        │               │   ├── InventoryController.java
        │               │   ├── SupplierController.java
        │               │   └── ReportsController.java
        │               │
        │               └── utils/                 # Help and validation classes
        │                   ├── ValidationUtils.java
        │                   ├── FormattingUtils.java
        │                   └── SessionContext.java
        │
        └── resources/
            ├── db.properties             # SQL Server JDBC configurations
            ├── css/
            │   └── dark_theme.css        # Enterprise dark stylesheet
            │
            ├── views/                    # Layout FXML templates
            │   ├── login.fxml
            │   ├── main_shell.fxml
            │   ├── dashboard.fxml
            │   ├── pos.fxml
            │   ├── inventory.fxml
            │   ├── suppliers.fxml
            │   └── reports.fxml
            │
            └── database/
                └── setup.sql             # SQL Script (Tables, SPs, Triggers, Views, Seeds)
```

---

## Setup & Deployment Guide

### Prerequisites
1. **Java Development Kit (JDK) 21** installed and configured (`JAVA_HOME` set).
2. **Apache Maven 3.9+** installed and added to the system `PATH`.
3. **Microsoft SQL Server** running (Express or Standard edition).
4. **Named Instance name**: `SQLEXPRESS` (default configuration).

### Step 1: Database Initialization
Open a command prompt or terminal in the project root folder and execute the database setup script. Since encryption is enabled by default in newer drivers, use the `-C` flag to trust the server certificate:

```powershell
sqlcmd -S .\SQLEXPRESS -E -C -i src/main/resources/database/setup.sql
```
This will:
1. Create the `ESMS` database.
2. Formulate highly normalized tables, relationships, and non-clustered indexes.
3. Hook up triggers:
   - `trg_ReduceStockOnSale`: Automatically drops product stock levels upon transaction commits.
   - `trg_LowStockAlert`: Detects stock levels falling below minimum thresholds and outputs warnings.
   - `trg_AuditProducts`/`trg_AuditUsers`/`trg_AuditSales`: Captures data state diffs and exports them as serialized JSON fields to `AuditLogs`.
4. Compile Stored Procedures:
   - `sp_CreateSaleHeader` and `sp_AddSaleItem` (Finalizing cash drawer payments transactionally).
   - `sp_ReceivePurchaseOrder` (Performs Weighted Cost Averaging calculations when shipments arrive).
   - `sp_DailySalesSettlement` and `sp_MonthlyCategoryPerformance` (Balances shift metrics).
5. Load Views and Scalar Functions.
6. Populate mock seed data with default roles, categories, products, and user accounts.

### Step 2: Configure Database Credentials
Verify or update connection settings inside the [db.properties](file:///c:/Users/User/Desktop/supermarket/src/main/resources/db.properties) configuration file:
- Under standard Windows environments with `SQLEXPRESS`, **Windows Native Authentication** is configured by default using:
  `integratedSecurity=true;`
  This enables automatic pure Java security handshakes without requiring external native DLLs on your classpath.

### Step 3: Compile the Project
Build the Maven structure to verify class links, resource layouts, and compiler dependencies:
```powershell
mvn clean compile
```

### Step 4: Run the Application
Start the JavaFX application window. Since Windows Integrated Authentication is used, the native DLL must be visible in the library path. You can run the application in one of the following ways:

#### Option A: JavaFX Maven Plugin (Recommended & Simplest)
This is preconfigured in `pom.xml` to launch the application with the library path:
```powershell
mvn javafx:run
```

#### Option B: Exec Java Goal (with MAVEN_OPTS)
If you want to run via `exec:java`, you must set the `MAVEN_OPTS` environment variable to include the library path:

**For PowerShell:**
```powershell
$env:MAVEN_OPTS="-Djava.library.path=target/classes"
mvn exec:java "-Dexec.mainClass=com.supermarket.erp.Main"
```

**For Command Prompt (cmd):**
```cmd
set MAVEN_OPTS=-Djava.library.path=target/classes
mvn exec:java -Dexec.mainClass="com.supermarket.erp.Main"
```

---

## Seed Authentication Accounts
For testing and validation, use the following preconfigured accounts (all passwords are set to `password123` and hashed inside the database with BCrypt):

| Username | Role | Purpose | Accessible Views |
| :--- | :--- | :--- | :--- |
| **admin** | **ADMIN** | System-wide administrative controls | All views (Dashboard, POS, Inventory, Suppliers, Reports, Auditing Logs) |
| **inventory_mgr** | **INVENTORY** | Supply-chain restocks and stock register | Dashboard, Products/Stock, Restock & Suppliers (Cannot access POS checkout) |
| **cashier01** | **CASHIER** | Checkout lane terminal registrations | POS Sales Checkout, Shift reconciliations (Cannot access Inventory or audit configurations) |

---

## Core System Operations Flow

### 1. Shift Drawer Management
- Upon logging in as a **Cashier**, the system verifies if you have an open shift. If not, it requests an **Opening Cash** input to balance the drawer.
- At the end of the shift, cashiers click **End Shift** in the top-right header and input the final closing drawer cash, updating DB shift states.

### 2. POS Checkout Simulation
1. Log in as a Cashier (or Admin).
2. Scan / Type SKU codes:
   - Try typing `SKU-BEV-COKE01` or `SKU-GRO-GV01` and click **ADD TO CART**.
   - Items load in the table. Quantity modification (+ / -) automatically recalculates taxable subtotals and 10% VAT.
3. Loyalty Program:
   - Type `555-9080` (Jane Doe) in the Phone field and click **Find**. Member details load. Finalizing sales will award 1 point for every $10 spent.
   - If phone does not match, a prompt offers to create a member profile on the fly.
4. Finalize Checkout:
   - Select Payment (Cash, Credit Card). If cash, enter amount. Click **FINALIZE TRANSACTION**.
   - The system calls the stored procedures inside a single ACID JDBC connection commit. If stock is available, it decreases quantities, calculates today's analytics ledger, awards points, and opens a simulated terminal receipt print window.

### 3. Cost Averaging & Restocking
1. Log in as `inventory_mgr`.
2. Go to **Restock & Suppliers** panel.
3. Select a supplier on the left directory.
4. Formulate a PO order list on the bottom right: select products, restock counts, and cost values. Click **SUBMIT PO**.
5. The PO is created in a `PENDING` state.
6. When goods arrive, click the PO line and tap **Mark Received (Cost Averaging)**. The database runs `sp_ReceivePurchaseOrder` to increase stocks and recalculate the product's `CostPrice` using the Weighted Cost Average formula:
   $$\text{New Cost} = \frac{(Q_{\text{old}} \times C_{\text{old}}) + (Q_{\text{new}} \times C_{\text{new}})}{Q_{\text{old}} + Q_{\text{new}}}$$
   Verify changes on the **Products & Stock** tab!

### 4. Mutation Auditing
- Perform updates on users, sales, or products.
- Log in as `admin` and open the **Settlements & Logs** view.
- Under the **System Audit Logs** tab, tap **Refresh Logs**. Mutation entries show which tables were edited, which user performed the edits, and format JSON representations showing old vs new record values.
