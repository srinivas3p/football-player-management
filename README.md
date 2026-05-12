# Football Player Management System

Football Player Management System is a Spring Boot web application for managing football player records with a static HTML, CSS, and JavaScript frontend. It supports CRUD operations, filtering, sorting, pagination, dashboard totals, player detail views, validation, JSON APIs, and optional admin email notifications after create, update, and delete activity.

## Features

- Add, view, update, and delete football players
- Search players by name
- Filter players by team and position
- Sort players by goals scored
- Dashboard showing the total number of players
- View individual player stats including goals and assists
- Pagination for the player list
- JSON request and response handling
- Structured validation and error responses
- Optional email notifications for create, update, and delete actions

## Technology Stack

- Backend: Java 17, Spring Boot 3, Spring Data JPA, Spring Mail
- Frontend: HTML, CSS, JavaScript
- Database: MySQL for runtime, H2 for automated tests
- API testing: Postman or any REST client

## Prerequisites

- Java 17 or higher
- Maven 3.6 or higher
- MySQL 8 or higher running locally or reachable from the application

## Runtime Configuration

The application reads runtime settings from environment variables. If you do not override them, it defaults to a local MySQL database at `jdbc:mysql://localhost:3306/football_db` with `root/password`.

Required database variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

Optional JPA variable:

- `JPA_DATABASE_PLATFORM` default: `org.hibernate.dialect.MySQLDialect`

Optional mail variables:

- `MAIL_HOST`
- `MAIL_PORT`
- `MAIL_USERNAME`
- `MAIL_PASSWORD`
- `MAIL_SMTP_AUTH`
- `MAIL_SMTP_STARTTLS`

Optional notification variables:

- `APP_NOTIFICATION_ENABLED` default: `false`
- `APP_NOTIFICATION_RECIPIENT`
- `APP_NOTIFICATION_FROM`

## Setup

1. Create the MySQL database:

```sql
CREATE DATABASE football_db;
```

2. Export your database variables.

Windows PowerShell example:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/football_db"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-password"
```

3. If you want email notifications, also export your mail and notification variables.

4. Build and run the application:

```bash
mvn clean install
mvn spring-boot:run
```

5. Open `http://localhost:8080` in your browser.

## API Overview

### Player endpoints

- `GET /api/players` returns a paginated player list
- `GET /api/players/{id}` returns a single player
- `POST /api/players` creates a player
- `PUT /api/players/{id}` updates a player
- `DELETE /api/players/{id}` deletes a player
- `GET /api/players/teams` returns distinct team names
- `GET /api/players/dashboard/total` returns the total player count

### Query parameters for `GET /api/players`

- `page` default: `0`
- `size` default: `10`
- `name` optional partial name search
- `team` optional exact team filter
- `position` optional enum filter: `FORWARD`, `MIDFIELDER`, `DEFENDER`, `GOALKEEPER`
- `sortBy` optional: `id`, `name`, `team`, `position`, `goalsScored`, `assists`
- `sortDirection` optional: `asc`, `desc`

Example:

```http
GET /api/players?page=0&size=5&team=Arsenal&position=FORWARD&sortBy=goalsScored&sortDirection=desc
```

### Example create payload

```json
{
   "name": "Lionel Messi",
   "team": "Inter Miami",
   "position": "FORWARD",
   "goalsScored": 25,
   "assists": 15
}
```

## Error Handling

Invalid requests return structured JSON with fields such as:

- `timestamp`
- `status`
- `error`
- `message`
- `path`
- `validationErrors` when field validation fails

## Automated Validation

Run the automated test suite with:

```bash
mvn test
```

The test suite uses an in-memory H2 database and verifies:

- CRUD API behavior
- filtering, sorting, and pagination
- dashboard totals
- validation and not-found responses
- email notification dispatch and non-blocking mail failure behavior

## Postman Testing

Postman can be used to verify all REST endpoints. The most useful requests are:

- create a player with `POST /api/players`
- list players with `GET /api/players` and query parameters
- fetch one player with `GET /api/players/{id}`
- update a player with `PUT /api/players/{id}`
- delete a player with `DELETE /api/players/{id}`

## Project Structure

```text
src/
├── main/
│   ├── java/com/example/footballplayermanagement/
│   └── resources/
│       └── static/
└── test/
      ├── java/com/example/footballplayermanagement/
      └── resources/
```