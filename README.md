# ResidenceCare

Desktop application for university residences to report, assign, track and resolve maintenance and IT support issues.

**Stack:** Java 17 · Swing · JDBC · Apache Derby (embedded) · Maven

## Features
- **Students** – submit issues, view only their own requests and full status history
- **Residence Administrator** – view all requests, filter by status, assign to the correct department staff, or reject with a reason
- **Maintenance / IT Support** – see only requests assigned to them, start work, mark resolved
- **System Administrator** – manage users (create, activate/deactivate, reset password) and issue categories

Reference numbers follow the pattern `RC-YYYY-NNNNN`. Every status change and assignment is recorded in an audit history.

## Requirements
- JDK 17 or newer
- Maven 3.8+

## How to run
```bash
git clone https://github.com/YOUR_USERNAME/ResidenceCare.git
cd ResidenceCare
mvn compile
mvn exec:java