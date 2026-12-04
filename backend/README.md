# SthreeConnect — Backend & Full Setup Guide

**Tagline:** *Together We Grow. Together We Succeed.*

SthreeConnect is a full-stack Women Self-Help Group (SHG) Product Collaboration Platform built with **Java 17**, **Spring Boot 3.3.5**, **Spring Security (Session + BCrypt + CSRF)**, **Spring Data JPA**, and **MySQL (`sthreeconnect_db`)**, paired with a responsive **HTML5 / CSS3 / Bootstrap 5 / JavaScript Fetch API** frontend.

---

## 1. Required Software

- **Java Development Kit (JDK) 17** or newer
- **Apache Maven 3.9+**
- **MySQL Server 8.0+** (or MariaDB 10.6+ / 11.x) & **MySQL Workbench**
- Any modern web browser (Chrome, Edge, Firefox)
- Optional for separate frontend serving: VS Code **Live Server** extension, Python `http.server`, or `npx serve` (the Spring Boot backend also serves `../sthreeconnect` directly on port `8080`)

## 2. Java & Maven Setup

Verify installations in a terminal:

```bash
java -version
mvn -version
```

Make sure `JAVA_HOME` points to your JDK 17 installation and `%JAVA_HOME%\bin` and Maven's `bin` folder are added to your system `PATH`.

## 3. MySQL Setup

1. Install **MySQL Server 8.x** and **MySQL Workbench**.
2. Start the MySQL service (default port `3306`).
3. Ensure you have a MySQL user (e.g., `sthreeconnect` or `root`) with privileges to create and manage `sthreeconnect_db`.

## 4. Database Creation & Sample Data

Open **MySQL Workbench** (or MySQL CLI) and run the two SQL scripts in order:

1. `backend/database/schema.sql` — Creates `sthreeconnect_db` and all 17 relational tables with foreign keys, check constraints, and indexes.
2. `backend/database/sample_data.sql` — Loads 3 SHG groups, 11 SHG members, 3 group leaders, 3 customers, 7 categories, 14 products, sample orders (including a 100-unit collaborative order), tasks, raw materials, earnings, and expenses.

Using MySQL CLI:

```bash
mysql -u root -p < backend/database/schema.sql
mysql -u root -p < backend/database/sample_data.sql
```

## 5. Database Configuration

`backend/src/main/resources/application.properties` reads database credentials from environment variables so no database passwords are hardcoded in source code:

- `DB_URL` (default: `jdbc:mysql://localhost:3306/sthreeconnect_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (your MySQL password)

Set them in your terminal before starting the backend:

**PowerShell:**
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

**Command Prompt (cmd):**
```cmd
set DB_USERNAME=root
set DB_PASSWORD=your_mysql_password
```

## 6. How to Run the Spring Boot Backend

```bash
cd C:\STREECONNECT\backend
mvn spring-boot:run
```

The backend API starts on **http://localhost:8080**.

## 7. How to Open the Frontend

You can open the frontend in either of two ways:

1. **Separate local development server (recommended for development):**
   - Open `C:\STREECONNECT\sthreeconnect` in VS Code and launch **Live Server** (runs on `http://localhost:5500`), **or**
   - Run `python -m http.server 5500` inside `C:\STREECONNECT\sthreeconnect`.
2. **Served directly by Spring Boot:**
   - Open **http://localhost:8080/index.html** directly in your browser.

## 8. How Frontend Connects to Backend

- `sthreeconnect/js/api.js` automatically targets `http://localhost:8080` (matching the current hostname) when served from a separate dev server port, or same-origin when opened on port `8080`.
- All requests use `credentials: 'include'` for Spring Security session cookies (`STHREE_SESSION`) and automatically fetch/send the `X-XSRF-TOKEN` CSRF header from `/api/auth/csrf`.

## 9. How to Access the Application

- **Home Page:** `index.html`
- **Marketplace:** `marketplace.html`
- **Register:** `register.html`
- **Login:** `login.html`
- **Dashboards (auto-redirected by role after login):**
  - `leader-dashboard.html` (Group Leader)
  - `member-dashboard.html` (SHG Member)
  - `customer-dashboard.html` (Customer)

## 10. Safe Demo Login Instructions (Local Development Only)

The sample data script seeds development-only demonstration accounts (all using demo password **`Demo@1234`** — never use these credentials in production):

| Role | Email | Demo Password | Group |
| --- | --- | --- | --- |
| **Group Leader** | `leader.pragati@sthreeconnect.demo` | `Demo@1234` | Pragati Women SHG |
| **Group Leader** | `leader.sahyadri@sthreeconnect.demo` | `Demo@1234` | Sahyadri Mahila Sangha |
| **SHG Member** | `bhavani@sthreeconnect.demo` | `Demo@1234` | Pragati Women SHG |
| **SHG Member** | `ananya@sthreeconnect.demo` | `Demo@1234` | Pragati Women SHG |
| **Customer** | `customer@sthreeconnect.demo` | `Demo@1234` | — |

On `login.html`, you can click any of the quick-fill demo buttons to test each role immediately.

## 11. Common Errors & Solutions

1. **`Access denied for user 'root'@'localhost'`**:
   - Ensure `DB_USERNAME` and `DB_PASSWORD` environment variables match your local MySQL credentials before running `mvn spring-boot:run`.
2. **`Schema-validation: missing table [...]`**:
   - Run `backend/database/schema.sql` first in MySQL Workbench so all 17 tables exist before starting Spring Boot (`spring.jpa.hibernate.ddl-auto=validate`).
3. **Session / Login not persisting across ports (`localhost` vs `127.0.0.1`)**:
   - Use the exact same hostname (`localhost` for both frontend and backend, e.g., `http://localhost:5500` -> `http://localhost:8080`). Do not mix `127.0.0.1` on one and `localhost` on the other.
4. **Port 8080 already in use**:
   - Stop any previous Spring Boot process or change `server.port` in `application.properties`.
5. **Image upload fails**:
   - Only `.jpg`, `.jpeg`, `.png`, `.webp`, and `.gif` files up to `5MB` are permitted.
