# Smart Building Water Usage Monitoring System

A secure, web-based system for monitoring water consumption in smart buildings, featuring real-time simulation, spike detection, and automated billing.

## Features
-   **Secure Login**: Role-based access control with audit logging for unauthorized attempts.
-   **Real-Time Dashboard**: Live water usage tracking with simulated meter data.
-   **Spike Detection**: Automated alerts for unusual consumption patterns (e.g., leaks).
-   **Billing System**: Monthly bill generation based on consumption logs.
-   **Premium UI**: Responsive, building-themed interface with dynamic status indicators.

## Project Structure
```
SmartWaterManagement/
├── src/
│   ├── main/
│   │   ├── java/com/smartwater/
│   │   │   ├── controller/       # Servlets (Login, Usage, Billing, Dashboard)
│   │   │   └── util/             # DB Connectivity
│   │   └── webapp/
│   │       ├── css/              # Premium Styles
│   │       ├── js/               # Simulation Engine
│   │       └── *.html            # Frontend Views
├── database/
│   └── schema.sql                # Database Setup Script
└── pom.xml                       # Maven Dependencies
```

## Setup & Deployment

### 1. Database Setup
1.  Ensure you have **MySQL** installed.
2.  Create a database named `smartwaterdb`.
3.  Run the script located at `database/schema.sql`.
4.  Update credentials in `src/main/java/com/smartwater/util/DbConnection.java`.

### 2. Build & Run
**Prerequisite**: You must have [Apache Maven](https://maven.apache.org/download.cgi) installed and added to your PATH.

1.  Open terminal in project root.
2.  Run `mvn clean package` to generate the WAR file.
3.  **Option A (Run with Jetty Plugin)**:
    -   Run `mvn jetty:run`
    -   Access at `http://localhost:8080/SmartWaterMonitor/`
4.  **Option B (Deploy to Tomcat)**:
    -   Copy `target/SmartWaterMonitor.war` to your Tomcat `webapps` folder.
    -   Start Tomcat.

### 3. Usage
-   **Login**: Access `http://localhost:8080/SmartWaterMonitor/login.html`.
    -   User: `john_doe` / Password: `hashed_pass_1`
-   **Simulation**:
    -   Go to **Dashboard**.
    -   Click **Start** in the "Simulation" panel.
    -   Watch the "Current Usage" increase live!
    -   Check "Recent Alerts" if a spike is simulated.

## Security Features
-   **SQL Injection Prevention**: All DB queries use `PreparedStatement`.
-   **Tamper Evidence**: Usage logs are immutable (append-only logic).
-   **Audit Trails**: Failed logins are recorded in `Alerts` table.
