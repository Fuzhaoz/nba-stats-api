# COURTSIDE — NBA Stats API

COURTSIDE is a full-stack NBA statistics and analytics platform
designed for basketball fans who want to follow games, explore
player and team performance, and analyse matchups.

This repository contains the backend application, built with
Java 17, Spring Boot and PostgreSQL. It integrates data from
the BALLDONTLIE API, maintains a local database through
scheduled synchronisation, and provides REST APIs consumed
by a React and TypeScript frontend.

Frontend repository:
https://github.com/Fuzhaoz/nba-stats-frontend

## Features

### Games

- Daily game schedules and live scores
- Historical game results
- Game details and box scores
- Quarter-by-quarter scoring
- Team matchup comparisons
- Game odds and prediction challenges

### Teams

- Conference standings
- Team season statistics
- Team rosters
- Offensive and defensive performance comparisons

### Players

- Player directory with pagination, search and team filtering
- Player profiles and season statistics
- Individual game logs
- Statistical leaderboards
- Player injury reports and availability information

### User Features

- User registration and authentication
- JWT-based authentication
- User profiles
- Favourite teams and players
- Game predictions and prediction leaderboards

### Data Management

- Scheduled synchronisation with external NBA data sources
- Historical data backfilling
- Game-status-aware synchronisation
- Paginated external API requests
- Injury report synchronisation and stale record removal

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Application development |
| Spring Boot 4.0.5 | Backend application framework |
| Spring Web MVC | REST API development |
| Spring Data JPA | Repository and data access layer |
| Hibernate | Object-relational mapping |
| PostgreSQL 17 | Relational data storage |
| Spring Security | Authentication and authorisation |
| JWT | Stateless user authentication |
| RestClient | External HTTP API integration |
| Spring Scheduler | Automated data synchronisation |
| Spring Boot Actuator | Application health checks |
| JUnit 5 | Unit testing |
| Mockito | Dependency mocking and isolated testing |
| Maven | Dependency management and application build |
| Docker | Application containerisation |
| Docker Compose | Multi-container application management |
| Flyway | Versioned database schema migrations |
| OpenAPI / Swagger | API documentation |

## Application Architecture

The backend follows a layered architecture that separates
HTTP request handling, business logic, data access and
external API integration.

```mermaid
flowchart TD
    A[React Frontend] --> B[REST Controllers]
    B --> C[Service Layer]
    C --> D[Repository Layer]
    D --> E[(PostgreSQL)]

    F[Scheduled Tasks] --> G[Synchronisation Services]
    G --> H[BALLDONTLIE API]
    G --> D
```

### Controller Layer

Handles incoming HTTP requests, delegates business operations
to services and returns structured API responses.

### Service Layer

Contains business logic, data transformation, synchronisation
workflows, prediction processing and matchup analysis.

### Repository Layer

Uses Spring Data JPA to retrieve and persist application data
through repository interfaces and custom queries.

### Entity Layer

Defines the application's relational data model and
relationships between games, teams, players, users,
predictions and other domain objects.

### DTO Layer

Separates external API payloads and frontend response
structures from database entities.

External API DTOs are used to deserialize third-party
responses, while response DTOs define the data returned
to frontend clients.

## Engineering Decisions

### Local Data Persistence

Rather than forwarding every frontend request directly to
the external NBA API, the application stores synchronised
data in PostgreSQL.

This allows the backend to serve supported queries from
its own database, reducing unnecessary external requests
and providing greater control over filtering, pagination
and data relationships.

### Scheduled Data Synchronisation

Different datasets have different update requirements.

Team information, season statistics, player leaderboards
and injury reports are synchronised through scheduled tasks.

Game synchronisation is more frequent when games are in
progress. High-frequency polling stops when all games for
the relevant day have finished.

This approach balances data freshness against external API
usage and avoids unnecessary requests.

### Time Zone Handling

NBA schedules and date-based synchronisation use
`America/New_York` as the reference time zone.

This prevents the application from relying on the server's
local time zone when determining NBA game dates, particularly
when the application is developed or hosted outside the
United States.

### External API Pagination

External endpoints that return paginated datasets are
processed across multiple requests.

Cursor-based pagination is used where supported by the
data provider. Synchronisation continues until the
available pages have been processed.

Repeated cursor detection is used in injury synchronisation
to prevent an unexpected pagination loop.

### Injury Data Synchronisation

Player injury records are associated with existing player
entities rather than duplicating player and team information.

The synchronisation service retrieves all available pages
before applying database changes.

Existing records are updated, new records are inserted,
and records no longer present in the retrieved dataset
are removed.

Database changes are performed within a transaction.
An empty-response safeguard prevents an unexpectedly empty
dataset from clearing the existing injury records.

Injury information represents the latest available report
from the external provider. It does not represent a
confirmed game-specific starting lineup or participation
decision.

### API Response Design

Database entities are not used as the public response
model for all endpoints.

Dedicated response DTOs provide greater control over
exposed fields and reduce coupling between the frontend
and the database schema.

Paginated player responses use a dedicated response
structure to maintain a consistent JSON format.

### Authentication and Authorisation

The application uses Spring Security and JWT-based
authentication.

Public basketball data can be accessed without
authentication, while user-specific operations require
an authenticated account.

Administrative synchronisation endpoints are restricted
to authorised administrative users.

Passwords are hashed using BCrypt.

CORS origins are configurable through environment
variables to support different deployment environments.

### Environment Configuration

Environment-specific configuration is managed through
Spring Profiles and environment variables.

Database credentials, JWT secrets and external API keys
are supplied at runtime rather than hardcoded into the
application configuration.

Development and production profiles allow logging and
other environment-specific settings to be managed
independently.

### Application Health

Spring Boot Actuator provides a health endpoint that
can be used by deployment scripts and monitoring tools.

Only the required health endpoint is exposed through
the management endpoint configuration.

Detailed internal health information is not publicly
exposed.

### Database Schema Management

Flyway manages schema changes through versioned SQL migrations. Hibernate validates the schema against entity mappings instead of automatically modifying it at runtime.

The initial migration was tested against a new database. Existing development data was backed up before the original database was baselined at version 1.

### Containerisation and Data Persistence

A multi-stage Docker build separates the Maven build environment from the Java runtime. Docker Compose manages the backend and PostgreSQL containers on a dedicated network. The database port is not published to the host.

An external Docker volume preserves PostgreSQL data across container recreations.

### Data Migration

Existing NBA data was exported using pg_dump and restored into the containerised PostgreSQL database using pg_restore. The migration transferred 15,515 records across ten tables, retaining foreign key constraints and restoring sequence states. Row counts, sequence states and Flyway history were checked after restoration.

Existing user accounts, predictions, favourites and the source Flyway history were excluded from the migration.

## Database

PostgreSQL is used as the primary relational database.

The main application domains include:

- Teams
- Games
- Players
- Player game statistics
- Team season statistics
- Player statistical leaders
- Player injuries
- Game odds
- Users
- Predictions
- Favourite teams and players

Entity relationships are managed through JPA and Hibernate.

Database schema changes are managed through Flyway migrations in
`src/main/resources/db/migration`.

`V1__initial_schema.sql` establishes the initial schema, including tables and database constraints. Hibernate validates the schema at startup. Future schema changes should be introduced through new versioned migrations rather than editing an applied migration.

For an existing database without Flyway history, verify schema compatibility and create a backup before performing a deliberate baseline. Automatic baselining is disabled.

## Getting Started

### Prerequisites

- Java 17
- PostgreSQL 17
- Git
- A BALLDONTLIE API key with access to the required endpoints

The project includes Maven Wrapper scripts, so a separate
Maven installation is not required.

### 1. Clone the Repository

```bash
git clone https://github.com/Fuzhaoz/nba-stats-api.git
cd nba-stats-api
```

### 2. Create the Database

Create a local PostgreSQL database named `nba_stats`.

```sql
CREATE DATABASE nba_stats;
```

Alternatively, use an existing PostgreSQL database and
update the database connection configuration accordingly.

### 3. Configure Environment Variables

Refer to `.env.example` for the required environment
variables.

| Variable | Description |
|---|---|
| DB_URL | PostgreSQL JDBC connection URL |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| JWT_SECRET | Secret used for JWT signing |
| API_KEY | BALLDONTLIE API key |
| CORS_ALLOWED_ORIGINS | Allowed frontend origins |
| SPRING_PROFILES_ACTIVE | Active Spring profile |
| APP_SCHEDULING_ENABLED | Enable scheduled data synchronisation |
| APP_STARTUP_SYNC_ENABLED | Enable startup data synchronisation |

Example database URL:

```text
jdbc:postgresql://localhost:5432/nba_stats
```

For local development, configure the active profile as:

```text
SPRING_PROFILES_ACTIVE=dev
```

Environment variables can be configured through the IDE
run configuration or the operating system shell.

The `.env.example` file is a configuration reference.
Spring Boot does not automatically load this file.

Actual credentials and secret values must not be committed
to version control.

### 4. Start the Application

macOS / Linux:

```bash
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The application runs on port 8080 by default.

```text
http://localhost:8080
```

Flyway initializes the schema of a newly created database at startup. Initial NBA data synchronisation or a compatible data restore is required before all basketball data endpoints can return meaningful results.

## Running with Docker Compose

The backend and PostgreSQL can be run together without installing Java or PostgreSQL locally.

### Prerequisites

- Docker Desktop or Docker Engine with Docker Compose
- Git
- BALLDONTLIE API key with access to the required endpoints

Clone the backend repository and run the following commands from its root directory.

### 1. Configure Environment Variables

Windows PowerShell:

```powershell
Copy-Item .env.docker.example .env.docker
Copy-Item .env.postgres.example .env.postgres
```

macOS / Linux:

```bash
cp .env.docker.example .env.docker
cp .env.postgres.example .env.postgres
```

Replace the placeholder credentials with your own values. Ensure `DB_PASSWORD` matches `POSTGRES_PASSWORD`, and configure a secure JWT signing secret and valid API key. Do not commit the actual environment files.

The default Docker database connection is:

```text
jdbc:postgresql://courtside-db:5432/nba_stats_docker
```

### 2. Create Docker Resources

Create the external network and volume once, if they do not already exist:

```bash
docker network create courtside-network
docker volume create courtside-postgres-data
```

### 3. Build and Start

```bash
docker compose up -d --build
docker compose ps
docker compose logs --tail 100 backend
```

The backend is available at `http://localhost:9090`.

### 4. Verify Application Health

```http
GET http://localhost:9090/actuator/health
```

Expected response:

```json
{
  "status": "UP"
}
```

### 5. Database Initialisation

Flyway initializes the schema when the backend starts against a new database. A fresh installation does not include the existing NBA dataset or user accounts.

Scheduled synchronisation and startup synchronisation are disabled in the Docker environment templates to avoid unnecessary external API usage. NBA data can be populated through supported synchronisation operations or restored from a compatible backup. Review API access and usage limits before enabling synchronisation.

PostgreSQL initialization variables apply when the data directory is first initialized. Changing these variables does not reset credentials or recreate an existing database in the volume.

### 6. Connect the Frontend

Clone the frontend repository separately:

```bash
git clone https://github.com/Fuzhaoz/nba-stats-frontend.git
cd nba-stats-frontend
```

Create or update `.env.local`:

```properties
VITE_API_BASE_URL=http://localhost:9090
```

Install dependencies and start Vite:

```bash
npm install
npm run dev
```

Open `http://localhost:5173`. Restart Vite after changing its environment variables.

### 7. Stop or Remove Containers

Stop the services:

```bash
docker compose stop
```

Remove the containers while retaining the external network and volume:

```bash
docker compose down
```

Recreate the containers using the existing image:

```bash
docker compose up -d --no-build
```

Do not manually remove the database volume unless permanent data deletion is intended. A volume provides persistence, not a substitute for database backups.

### Docker Architecture

```mermaid
flowchart TD
    A["React Frontend :5173"]
    subgraph Docker Compose
        B["Spring Boot Backend :8080"]
        C[("PostgreSQL :5432")]
        D[("Persistent Volume")]
        B -->|JDBC| C
        C --- D
    end
    A -->|HTTP localhost:9090| B
    B --> E[BALLDONTLIE API]
```

| Component | Configuration |
|---|---|
| Backend container | courtside-backend |
| Database container | courtside-db |
| Backend host port | 9090 (loopback only) |
| Backend container port | 8080 |
| PostgreSQL internal port | 5432 |
| Database | nba_stats_docker |
| Docker network | courtside-network |
| Persistent volume | courtside-postgres-data |

## API Examples

### Retrieve Teams

```http
GET /api/teams
```

### Retrieve Active Players

```http
GET /api/players/active?page=0&size=24
```

### Retrieve Team Injury Reports

```http
GET /api/injuries/team/{teamId}
```

### Retrieve Player Injury Information

```http
GET /api/injuries/player/{playerId}
```

### Retrieve Statistical Leaders

```http
GET /api/leaders/{statType}
```

Supported statistical categories include points, rebounds,
assists, steals and blocks.

### Application Health

```http
GET /actuator/health
```

Example response:

```json
{
  "status": "UP"
}
```

## Testing

The project uses JUnit 5 and Mockito to test selected
service-layer behaviour and business logic.

Mocked dependencies allow individual components to be
tested without making unnecessary requests to the
external NBA API.

Run the test suite using Maven Wrapper.

macOS / Linux:

```bash
./mvnw test
```

Windows PowerShell:

```powershell
.\mvnw.cmd test
```

Tests that initialise the application context may require
additional database and environment configuration.

## Build

Build the application using Maven Wrapper.

macOS / Linux:

```bash
./mvnw clean package
```

Windows PowerShell:

```powershell
.\mvnw.cmd clean package
```

The packaged application is generated in the `target`
directory.

A Dockerfile is also included in the repository for
building a container image of the backend application.

## Deployment Status

Local Docker integration has been completed. Cloud deployment is in preparation.

### Completed

- Spring Profiles and externalised environment configuration
- Spring Boot Actuator health endpoint
- Flyway migrations and Hibernate schema validation
- Multi-stage Docker image build and Docker Compose integration
- Docker networking and persistent database storage
- Database backup, restoration and migration verification
- Local frontend and backend integration
- Manual API, authentication and application functionality testing

### Planned

- Container image registry
- AWS infrastructure and cost management
- Production backend deployment
- HTTPS and reverse proxy configuration
- Frontend hosting
- GitHub Actions CI/CD
- Production monitoring, backups and security configuration

## Roadmap

- AWS production deployment
- Automated CI/CD pipeline
- Production monitoring and logging
- Advanced player and team analytics
- Recent player and team performance analysis
- MVP power rankings
- Database query optimisation
- Application caching
- AI-assisted basketball analysis

## Data Source

Basketball data is provided by the BALLDONTLIE API.

https://www.balldontlie.io/

Data availability, update frequency and endpoint access
depend on the external provider and subscription plan.

COURTSIDE is an independent personal project and is not
affiliated with the NBA.

## Author

Tony Fu

GitHub: https://github.com/Fuzhaoz
