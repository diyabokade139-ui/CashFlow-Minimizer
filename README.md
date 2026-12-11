# CashFlow Minimizer 💸

A Java-based expense management application that helps friends manage shared expenses, track individual balances, and minimize the number of transactions required to settle debts.

## 📌 Project Overview

CashFlow Minimizer is designed to simplify group expense management. Users can add friends, record shared expenses, choose equal or custom expense splitting, view balances, and calculate optimized settlements.

The project combines Java, MySQL, JDBC, and a web-based frontend to provide a practical expense-sharing solution.

## ✨ Features

- **Friend Management:** Add and manage friends.
- **Expense Tracking:** Record group expenses with descriptions and amounts.
- **Equal Split:** Divide expenses equally among selected participants.
- **Custom Split:** Enter individual shares for each participant.
- **Payer Selection:** Select the friend who paid the bill.
- **Balance Tracking:** Calculate how much each person owes or should receive.
- **Transaction Minimization:** Calculate settlements to reduce the number of payments.
- **Web Interface:** Manage expenses through a browser-based dashboard.
- **MySQL Integration:** Store friends, expenses, and participant shares.

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Java | Backend development |
| JDBC | Database connectivity |
| MySQL | Database management |
| HTML | Webpage structure |
| CSS | Frontend styling |
| JavaScript | Frontend functionality |
| Java HTTP Server | Backend API |
| Git & GitHub | Version control |

## 📂 Project Structure

```text
CsshFlowMinimizer/
│
├── src/
│   ├── CashFlowApi.java
│   ├── DatabaseConnection.java
│   ├── DatabaseSettlementService.java
│   ├── FriendDAO.java
│   ├── ExpenseDAO.java
│   ├── Expense.java
│   ├── ExpenseManager.java
│   ├── SettlementService.java
│   └── Main.java
│
├── web/
│   ├── index.html
│   ├── css/
│   │   └── style.css
│   └── js/
│       └── app.js
│
├── lib/
│   └── MySQL JDBC Connector
│
├── out/
├── README.md
└── .gitignore
```

## 🗄️ Database Setup

1. Install MySQL Server and MySQL Workbench.
2. Open MySQL Workbench and connect to your MySQL server.
3. Create the database:

```sql
CREATE DATABASE cashflow_db;
USE cashflow_db;
```

4. Create the required tables:

```sql
CREATE TABLE friends (
    friend_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE expenses (
    expense_id INT AUTO_INCREMENT PRIMARY KEY,
    description VARCHAR(255) NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    paid_by INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (paid_by) REFERENCES friends(friend_id)
);

CREATE TABLE expense_participants (
    id INT AUTO_INCREMENT PRIMARY KEY,
    expense_id INT NOT NULL,
    friend_id INT NOT NULL,
    share_amount DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (expense_id) REFERENCES expenses(expense_id),
    FOREIGN KEY (friend_id) REFERENCES friends(friend_id)
);
```

## ⚙️ Configuration

Set your MySQL credentials using environment variables. Never hardcode your database password or upload it to GitHub.

In PowerShell:

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = Read-Host "Enter your MySQL root password"
```

Make sure the JDBC connection URL in `DatabaseConnection.java` points to your database:

```java
jdbc:mysql://127.0.0.1:3306/cashflow_db
```

## ▶️ How to Run

### Step 1: Open the project directory

```powershell
cd "C:\Users\ASUS\New folder (2)\CsshFlowMinimizer"
```

### Step 2: Compile Java files

```powershell
javac --add-modules jdk.httpserver -cp "lib/*" -d out src/*.java
```

### Step 3: Configure database credentials

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = Read-Host "Enter your MySQL root password"
```

### Step 4: Start the backend server

```powershell
java --add-modules jdk.httpserver -cp "out;lib/*" CashFlowApi
```

### Step 5: Open the application

Visit:

http://localhost:8080

The web application should load in your browser while the Java server is running.

## 🔗 API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/friends` | Retrieve friends |
| POST | `/api/friends` | Add a friend |
| GET | `/api/expenses` | Retrieve expenses |
| POST | `/api/expenses` | Add an expense |
| GET | `/api/balances` | View balances |
| POST | `/api/settlements` | Calculate settlements |

## 🧠 Core Concept: Transaction Minimization

The application calculates the net balance of each participant.

- Positive balance: Person should receive money.
- Negative balance: Person owes money.
- Zero balance: Person has no pending amount.

The settlement process matches people who owe money with people who should receive money to reduce the number of transactions.

## 🎯 Real-World Applications

- Splitting rent among roommates.
- Managing group trips.
- Sharing restaurant bills.
- Tracking household expenses.
- Managing expenses among friends and classmates.

## 🚀 Future Enhancements

- User authentication and individual accounts.
- Expense history and reporting.
- Export settlements as PDF.
- Mobile-friendly interface.
- Charts and spending analytics.
- Online deployment.

## 👩‍💻 Developer

**Diya Bokade**

Computer Engineering Student

GitHub: [diyabokade139-ui](https://github.com/diyabokade139-ui)

---

**CashFlow Minimizer – Making Shared Expenses Simple!**