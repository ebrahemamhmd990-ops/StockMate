# StockMate

**StockMate** is a desktop inventory management application built with **Java Swing** and **SQLite**. It helps users manage product records, monitor stock levels, and keep inventory data stored locally.

## Application Preview

![StockMate Dashboard](assets/stockmate-dashboard.png)

## Features

- **Product Management (CRUD):** Add, view, update, and delete products.
- **Search:** Search products by ID, name, or category.
- **Sorting:** Sort by ID, name, quantity, or price in ascending or descending order.
- **Dashboard:** View total products, total quantity, total stock value, and low-stock product count.
- **Stock Alert Banner:** Displays a warning when products need restocking.
- **Stock Status Colors:** Out-of-stock products (quantity = 0) are highlighted in red; low-stock products (quantity 1–5) are highlighted in yellow.
- **Quick Filters:** Use **Low Stock Only** to show products that need attention, or **Show All** to restore the full inventory view.
- **Local Database:** Product data is stored in SQLite at `data/stockmate.db`.
- **Legacy Data Import:** Imports existing records from `data/products.txt` once, when available and not previously imported.

## Technology Stack

- Java 17 or later
- Java Swing
- SQLite
- SQLite JDBC Driver: `lib/sqlite-jdbc-3.54.1.0.jar`

The project is compiled with Java 17 compatibility, so it can run on a Java 17 or later runtime.

## Project Structure

```text
StockMate/
├── .github/
│   └── workflows/
│       └── java-ci.yml
├── assets/
│   └── stockmate-dashboard.png
├── lib/
│   └── sqlite-jdbc-3.54.1.0.jar
├── src/
│   ├── Main.java
│   ├── TestProductManager.java
│   ├── controller/
│   │   └── ProductManager.java
│   ├── database/
│   │   ├── DatabaseConnection.java
│   │   └── ProductStorage.java
│   ├── model/
│   │   └── Product.java
│   └── view/
│       └── MainFrame.java
├── data/                 # Created locally at runtime
├── out/                  # Generated compiled classes
├── run-stockmate.bat     # Windows launcher
└── README.md
```

## Requirements

- Windows, macOS, or Linux
- JDK 17 or later
- SQLite JDBC driver (included in the `lib` directory)

## Run on Windows

1. Open the StockMate project folder.
2. Make sure JDK 17 or later is installed and `javac` is available in PATH.
3. Double-click `run-stockmate.bat`.

The launcher compiles the Java source files and starts the application. The SQLite database is initialized automatically at `data/stockmate.db`.

You can also run the launcher from the VS Code integrated terminal:

```powershell
.\run-stockmate.bat
```

## Run the Automated Tests

From the project root, compile the source files and run the isolated test class:

```powershell
$files = Get-ChildItem -Path src -Recurse -Filter *.java
$files.FullName | ForEach-Object { '"' + $_ + '"' } | Set-Content sources.txt
javac --release 17 -encoding UTF-8 -cp "lib\sqlite-jdbc-3.54.1.0.jar" -d out @sources.txt
java -cp "out;lib\sqlite-jdbc-3.54.1.0.jar" TestProductManager
Remove-Item sources.txt
```

The test class creates a temporary SQLite database and removes it after the tests. It does not use or modify the normal inventory database.

## Continuous Integration and Windows Package

GitHub Actions automatically:
- Compiles the application with Java 17 compatibility on Linux.
- Builds the project using the included Windows launcher on a Windows runner with JDK 17.
- Runs the isolated ProductManager regression tests on both operating systems.
- Creates a `StockMate-Windows-Package` ZIP artifact containing the source files, SQLite JDBC driver, launcher, and README.

To get the latest Windows package, open the repository's **Actions** tab, select the latest successful **Java CI** run, and download the `StockMate-Windows-Package` artifact.

The package does not include your local `data/` directory or inventory database. Extract the ZIP, then double-click `run-stockmate.bat`.

## Data and Privacy

The local `data/` directory and generated `out/` directory are excluded from Git. Your local database and inventory records are not uploaded to this repository by default.

The automated tests use a separate temporary database path, keeping the real inventory database isolated.

## Author

**Ibrahim Ahmed**
