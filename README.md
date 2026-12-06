📚 Java Personal Inventory Management System (PIMS)
A full-featured, secure desktop application designed for individual users to manage their personal assets, track lending/borrowing records, schedule maintenance, and monitor item expiry dates.
🚀 Key Features
Secure Authentication: User signup and login functionality integrated with the database.

Inventory CRUD: Complete management (Create, Read, Update, Delete) of items, including quantity, condition, purchase date, and expiry dates.

Maintenance Tracker: Log recent and schedule upcoming maintenance for items. Includes built-in reminders.

Lending Management: Track which items have been lent, to whom, the due date, and their return status.

Real-Time Analytics: Graphical display of key statistics (total items, borrowed count, expired items, maintenance due) using a custom Swing Bar Chart.

Date Pickers: User-friendly JSpinner dialogs for easy date entry.
Category,Technology,Purpose
Frontend/GUI,Java Swing,"Used for building all desktop frames, buttons, tables (JTable), and input components."
Backend/Logic,Core Java (JDK),"Handles validation, data processing, and application flow."
Database,MySQL,The external data persistence layer.
Connectivity,JDBC (Java Database Connectivity),Used by the DBConnection class to manage database connections and execute prepared SQL statements.
⚙️ Setup and Installation
Follow these steps to get the PIMS application running locally.

Prerequisites
Java Development Kit (JDK): Use JDK 21 and Maven (Java sources target Java 17).

MySQL Server: A running instance of MySQL (local or remote).

MySQL JDBC Driver: You must include the MySQL Connector/J JAR file in your project's build path.

Step 1: Database Configuration
You need to create the database and the necessary tables.

Log in to your MySQL environment (e.g., using MySQL Workbench or the command line).

Create the database:
CREATE DATABASE personal_inventory;
USE personal_inventory;
Configure the environment variables `PIMS_DB_URL` (defaults to localhost), `PIMS_DB_USER` (defaults to root), and `PIMS_DB_PASSWORD` (required; may be empty for local development). Do not commit passwords.
Execute the following SQL schema creation commands:
-- 1. Users Table (for Authentication)
CREATE TABLE users (
user_id INT AUTO_INCREMENT PRIMARY KEY,
username VARCHAR(50) NOT NULL UNIQUE,
password VARCHAR(255) NOT NULL -- Salted password hash; legacy accounts upgrade on login.
);

-- 2. Items Table (Main Inventory Data)
CREATE TABLE items (
item_id INT AUTO_INCREMENT PRIMARY KEY,
user_id INT NOT NULL,
item_name VARCHAR(255) NOT NULL,
category VARCHAR(100),
purchase_date DATE,
expiry_date DATE NULL, -- Allows N/A
quantity INT DEFAULT 1,
condition_status VARCHAR(50),
FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. Maintenance Table
CREATE TABLE maintenance (
maintenance_id INT AUTO_INCREMENT PRIMARY KEY,
item_id INT NOT NULL,
last_maintenance DATE,
next_maintenance DATE,
notes TEXT,
FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE CASCADE
);

-- 4. Lending Table
CREATE TABLE lending (
lending_id INT AUTO_INCREMENT PRIMARY KEY,
item_id INT NOT NULL,
person_name VARCHAR(255),
date_lent DATE,
due_date DATE,
return_status VARCHAR(20) DEFAULT 'Pending',
FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE CASCADE
);
Step 2: Running the Application
Run `mvn clean test` and then `mvn javafx:run` from the project root. The application is temporarily hybrid Swing/JavaFX while Member A migrates the remaining screens.

The Login Frame will appear. If you are a new user, click "✍️ Sign Up" first.
🤝 Project Structure
The project follows a modular structure where each major function has its own Java Swing Frame:

Main.java: Contains the main method to start the LoginFrame.

LoginFrame.java / SignupFrame.java: Handles user authentication and registration.

DashboardFrame.java: The central navigation hub.

DBConnection.java: Opens a fresh JDBC connection for each repository operation.

AppConstants.java: Defines application-wide UI constants (colors, fonts).

InventoryFrame.java, LendingFrame.java, MaintenanceFrame.java, AnalyticsFrame.java: The core functional modules.


## Advanced CI (Batch 1.5)

Run `mvn clean verify` to produce `target/site/jacoco/index.html` and `jacoco.xml`. Local database tests are opt-in; CI runs all five against an isolated MySQL 8.4 service initialized from `schema.sql`. CI publishes `test-reports` and `coverage-report`.

Optional SonarQube Server: create a project on a server reachable from GitHub-hosted runners, set repository secret `SONAR_TOKEN` and variables `SONAR_HOST_URL`, `SONAR_PROJECT_KEY`, and `SONAR_ENABLED=true`. Analysis runs on pushes to the default branch and waits for the configured quality gate. Do not use a localhost URL for hosted runners. Leave disabled until the server is configured. See `docs/devops/batch1.5.md`.

## Authentication (Batch 2)

New signups require a nonblank username (1–50 Java characters) and a nonblank password (12–128 Java characters). Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes. Existing plaintext accounts are upgraded on successful login; users whose old passwords begin with the reserved `$pims$` prefix require a reset. Accounts that have never logged in after this upgrade still need migration or reset before release. Do not roll back to the old plaintext application after migrating credentials. No schema change is needed. The old DevLauncher now starts ordinary login; the user-ID bypass is removed. See `docs/authentication-batch2.md` for verification and migration caveats.
