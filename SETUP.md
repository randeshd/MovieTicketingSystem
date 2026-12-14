# Setup Guide - ABC Cinema Movie Ticketing System

## Requirements

- JDK 21 (or compatible NetBeans Java platform)
- Apache NetBeans (with built-in Maven)
- MySQL Server 8.0.16+ and MySQL Workbench

## Step 1: Open in NetBeans

1. Extract the ZIP folder to a local folder (avoid OneDrive/iCloud synced folders).
2. In NetBeans, go to **File > Open Project**, select the `MovieTicketingSystem` folder (containing `pom.xml`), and click **Open Project**.

## Step 2: Set Up the Database

1. Make sure your MySQL Server service is running.
2. Open **MySQL Workbench** and connect to your local instance.
3. Open `database/schema.sql` and execute the full script.
4. Open `database/sample-data.sql` and execute it. This adds the manager, cashier, and customer logins only.
5. Refresh Schemas and verify `movie_ticketing` has 12 tables.
6. Only for an older database: run `database/add-movie-credits.sql` once. That adds director, IMDb, and cast, and lines demo show dates up with today. If the database is even older, run `database/add-release-date.sql` first. Use `database/patch-existing-db.sql` instead if the booking tables are missing entirely.

## Step 3: Configure `db.properties`

Open `db.properties` in the project root (next to `pom.xml`) and enter your local MySQL credentials:

```properties
url=jdbc:mysql://localhost:3306/movie_ticketing
user=root
password=YOUR_MYSQL_PASSWORD
```

## Step 4: Test and Run

1. Right-click the project in NetBeans and select **Clean and Build** (Maven downloads `mysql-connector-j` automatically).
2. Optional: Right-click `TestConnection.java` and choose **Run File** to verify MySQL connectivity.
3. Press **F6** (or click Run) to launch `MovieTicketingSystem`.
4. Log in with `manager@abccinema.lk` / `Password@123`. The cashier is `cashier@abccinema.lk` and the customer is `sanduni@gmail.com`, with the same password.
