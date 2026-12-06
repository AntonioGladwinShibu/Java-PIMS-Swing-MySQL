# PIMS — Personal Inventory Manager

A desktop app for keeping track of your belongings: what you own, who you lent things to, and when each item needs maintenance.

## What you can do
- **Inventory**: add, edit and delete items, with category, purchase date, optional expiry date, quantity and condition.
- **Lending**: record who borrowed an item and when it's due back, then mark it as returned.
- **Maintenance**: log past and upcoming maintenance, and see which items are due within 30 days or overdue.
- **Analytics**: a live chart of total, lent, expired and maintenance-due items. It updates when your data changes.
- **Accounts**: each user sees only their own data. Passwords are stored as salted hashes, never as plain text.

## What you need
| Tool | Version |
| --- | --- |
| Java (JDK) | 21 |
| Maven | 3.9 or newer |
| MySQL | 8.x, installed locally **or** run with Docker |

## Quick start

### 1. Get a database (choose one)

**Option A: Docker (easiest).** Create a `.env` file in the project folder:

```
MYSQL_ROOT_PASSWORD=choose-a-root-password
PIMS_DB_USER=pims
PIMS_DB_PASSWORD=choose-a-password
```

Then run:

```
docker compose up -d
```

This creates the `personal_inventory` database and its tables automatically. Docker uses port 3306, so stop any local MySQL first.

**Option B: your own MySQL.** Import the schema:

```
mysql -u root -p < schema.sql
```

### 2. Tell PIMS how to connect

| Variable | Default | Required? |
| --- | --- | --- |
| `PIMS_DB_URL` | `jdbc:mysql://localhost:3306/personal_inventory` | No |
| `PIMS_DB_USER` | `root` | No |
| `PIMS_DB_PASSWORD` | none | **Yes** (can be empty) |

Windows PowerShell:

```
$env:PIMS_DB_USER="pims"; $env:PIMS_DB_PASSWORD="choose-a-password"
```

macOS/Linux:

```
export PIMS_DB_USER=pims PIMS_DB_PASSWORD=choose-a-password
```

### 3. Run it

```
mvn javafx:run
```

On Windows you can double-click `run.bat` instead. Click **Create account**, choose a password of at least 12 characters, then sign in.

## Running the tests

```
mvn clean verify
```

This runs the unit tests and writes a coverage report to `target/site/jacoco/index.html`. The database and GUI tests are skipped by default. To include them, point PIMS at a **throwaway** database and set `PIMS_DB_IT=true` and `PIMS_FX_IT=true`. GitHub Actions does all of this on every push.

## How the code is organised

```
src/main/java
├── auth/          login, signup, password hashing, session
├── inventory/     items: controller, service, repository
├── lending/       loans: controller, service, repository
├── maintenance/   maintenance records and reminders
├── analytics/     statistics and chart
├── ui/            navigation, dashboard, login/signup screens
└── common/        shared model (Item), dialogs, date helpers, change notifications
src/main/resources  FXML screens + modules.css
```

Each feature follows the same path: **screen (FXML + controller) → service (rules) → repository (SQL) → MySQL**. `AppContext` creates all these objects and connects them.

## Troubleshooting
| Problem | Fix |
| --- | --- |
| "Set PIMS_DB_PASSWORD before connecting" | Set the variable from step 2, even if it's empty. |
| "Database error" when logging in | Check that MySQL or Docker is running and the URL, user and password are correct. |
| Docker won't start: port 3306 in use | Stop your local MySQL, or change the port in `compose.yaml` and in `PIMS_DB_URL`. |
| "Password must contain 12 to 128 characters" | New accounts need a longer password. Older accounts still log in with their old password. |


