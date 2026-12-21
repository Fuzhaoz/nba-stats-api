
# COURTSIDE — NBA Analytics Platform

[![Backend CI](https://github.com/Fuzhaoz/nba-stats-api/actions/workflows/ci.yml/badge.svg)](https://github.com/Fuzhaoz/nba-stats-api/actions/workflows/ci.yml)
[![Backend CD](https://github.com/Fuzhaoz/nba-stats-api/actions/workflows/cd.yml/badge.svg)](https://github.com/Fuzhaoz/nba-stats-api/actions/workflows/cd.yml)

**Live Demo:** https://d29v7mdojqhia2.cloudfront.net/

**Frontend Repository:** [nba-stats-frontend](https://github.com/Fuzhaoz/nba-stats-frontend)

## Overview

COURTSIDE is a full-stack NBA analytics platform that combines
game tracking, player statistics, team performance analysis
and interactive prediction challenges.

I built this project as a basketball fan interested in
understanding the game through data, while extending my
backend engineering experience into modern cloud
infrastructure and automated software delivery.

The application integrates with the BALLDONTLIE API,
maintains its own PostgreSQL database through scheduled
data synchronisation, and provides REST APIs consumed
by a React and TypeScript frontend.

Both applications are deployed on AWS with automated
CI/CD pipelines using GitHub Actions.


## Screenshots

### Dashboard

![Dashboard](docs/screenshots/dashboard.png)

### Game and Team Analytics

| Game Analysis | Conference Standings |
|---|---|
| ![Game Detail](docs/screenshots/game%20detail.png) | ![Standings](docs/screenshots/standings.png) |

### Team and Player Exploration

| Teams | Players |
|---|---|
| ![Teams](docs/screenshots/teams.png) | ![Players](docs/screenshots/players.png) |

### Player Statistics and Predictions

| Player Profile | Prediction Challenge |
|---|---|
| ![Player Profile](docs/screenshots/player.png) | ![Prediction](docs/screenshots/prediction.png) |



## Key Features

### Game Analytics

- Daily game schedules and live scores
- Historical results and detailed box scores
- Quarter-by-quarter scoring
- Team matchup and performance comparisons
- Game odds and prediction challenges

### Team and Player Analytics

- Conference standings and team season statistics
- Team rosters and historical game results
- Player search, pagination and team filtering
- Player profiles, season statistics and game logs
- Statistical leaderboards
- Player injury reports

### User Features

- User registration and JWT-based authentication
- Personal profiles
- Favourite teams and players
- Game predictions and prediction leaderboards
- Responsive desktop and mobile interfaces

## Technology Stack

| Category | Technologies |
|---|---|
| Backend | Java 17, Spring Boot 4.0.5, Spring MVC |
| Frontend | React, TypeScript, Vite, Tailwind CSS |
| Database | PostgreSQL 17, Spring Data JPA, Hibernate |
| Database Migration | Flyway |
| Security | Spring Security, JWT, BCrypt, CORS |
| Data Integration | RestClient, Spring Scheduler |
| Testing | JUnit 5, Mockito, Postman |
| API Documentation | OpenAPI / Swagger |
| Build Tools | Maven, npm |
| Containerisation | Docker, Docker Compose, Docker Hub |
| Cloud Infrastructure | AWS EC2, RDS, S3, CloudFront |
| Networking | Nginx, HTTPS, Let's Encrypt, DNS |
| Cloud Security | AWS IAM, OIDC, SSM, Parameter Store |
| CI/CD | GitHub Actions |
| Health Checks | Spring Boot Actuator |

## System Architecture

```mermaid
flowchart TD
    U[User Browser]

    subgraph Frontend
        CF[Amazon CloudFront]
        S3[Private S3 Bucket]
        CF --> S3
    end

    subgraph EC2[Amazon EC2]
        NG[Nginx Reverse Proxy]
        APP[Spring Boot Docker Container]
        NG -->|Port 8080| APP
    end

    DB[(Amazon RDS PostgreSQL)]
    API[BALLDONTLIE API]

    U -->|HTTPS| CF
    U -->|HTTPS REST API| NG
    APP -->|JDBC / Port 5432| DB
    APP -->|Scheduled Synchronisation| API
```

The frontend is hosted in a private S3 bucket and delivered
through CloudFront using Origin Access Control.

The backend runs inside a Docker container on EC2.
Nginx handles HTTPS termination and forwards requests
to the Spring Boot application.

PostgreSQL is hosted on Amazon RDS and is not publicly
accessible. Database access is restricted to the
backend infrastructure through AWS security groups.

## Backend Architecture

The application follows a layered architecture to
separate request handling, business logic, persistence
and external API integration.

```mermaid
flowchart TD
    CLIENT[React Frontend]
    SECURITY[Spring Security / JWT]
    CTRL[REST Controllers]
    SERVICE[Service Layer]
    REPO[Repository Layer]
    DB[(PostgreSQL)]
    SCHED[Scheduled Tasks]
    SYNC[Synchronisation Services]
    EXT[External NBA API]

    CLIENT --> SECURITY
    SECURITY --> CTRL
    CTRL --> SERVICE
    SERVICE --> REPO
    REPO --> DB
    SCHED --> SYNC
    SYNC --> EXT
    SYNC --> REPO
```

| Layer | Responsibility |
|---|---|
| Controller | HTTP requests and API responses |
| Service | Business logic and data processing |
| Repository | Database queries and persistence |
| Entity | Relational domain models |
| DTO | External payloads and API response structures |
| Security | Authentication and access control |
| Scheduler | Automated data synchronisation |

## Engineering Decisions

### Local Data Persistence

Rather than forwarding every frontend request to the
external NBA API, COURTSIDE stores synchronised data
in PostgreSQL.

This reduces unnecessary external requests and provides
greater control over pagination, filtering, historical
queries and relationships between datasets.

### Automated Data Synchronisation

Different datasets have different update requirements.

Teams, standings, season statistics, player leaders
and injury reports are updated through scheduled tasks.

Game synchronisation adapts to game status, with more
frequent updates during live games and reduced polling
when games have finished.

Historical backfilling supports the recovery of missing
game data.

NBA date-based operations use `America/New_York` as the
reference time zone rather than the server's local time.

### External API Integration

External API payloads are mapped into dedicated DTOs
before being processed by synchronisation services.

Cursor-based pagination is used where supported by
the data provider.

Injury synchronisation includes repeated-cursor
detection, transactional updates, stale record removal
and an empty-response safeguard to prevent accidental
data loss.

### API Design

Dedicated response DTOs reduce coupling between
database entities and frontend clients.

Player endpoints support pagination, name search
and team filtering.

A consistent pagination response structure is used
instead of directly exposing Spring Data's internal
page representation.

### Authentication and Authorisation

Spring Security provides JWT-based authentication
for user-specific operations.

Public basketball data is accessible without an account,
while profiles, favourites and personal predictions
require authentication.

Administrative synchronisation endpoints are restricted
to authorised users.

Passwords are hashed using BCrypt, and allowed CORS
origins are configured through environment variables.

### Database Schema Management

Flyway manages versioned SQL migrations, while Hibernate
validates entity mappings against the database schema.

The initial migration establishes tables, relationships
and database constraints.

Future schema changes are introduced through new
migration files rather than modifying applied migrations.

### Database Migration

Existing NBA data was migrated from a local PostgreSQL
database to containerised PostgreSQL and Amazon RDS
using `pg_dump` and `pg_restore`.

The migration transferred 15,515 records across ten
tables. Row counts, foreign key constraints and sequence
states were checked after restoration.

User accounts, personal predictions, favourites and
source Flyway history were excluded from the migration.

## Database Design

The relational database contains 14 application tables
covering the following domains:

| Domain | Tables |
|---|---|
| Teams | teams, team_standings, team_season_stats |
| Players | players, player_game_stats, player_leaders, player_injuries |
| Games | games, game_odds |
| Users | users, predictions, favorite_teams, favorite_players |
| Synchronisation | sync_status |

Database migrations are located in:

`src/main/resources/db/migration`

## CI/CD Pipeline

Both repositories use GitHub Actions for automated
testing, builds and production deployments.

### Backend Pipeline

```mermaid
flowchart TD
    A[Push / Pull Request]
    B[Backend CI]
    C[Maven Verify and Unit Tests]
    D[Upload JAR Artifact]
    E[Successful Master Branch CI]
    F[Build Docker Image]
    G[Push Versioned Image to Docker Hub]
    H[AWS OIDC Authentication]
    I[SSM Run Command]
    J[EC2 Deployment Script]
    K[Pull Image and Replace Container]
    L{Health Check}
    M[Verify Public API]
    N[Attempt Application Rollback]

    A --> B --> C --> D
    D --> E --> F --> G
    G --> H --> I --> J --> K --> L
    L -->|Healthy| M
    L -->|Failed| N
```

The CI workflow runs Maven verification and publishes
the packaged JAR as a build artifact.

The CD workflow downloads the artifact from the
successful CI run and builds a Docker image tagged
with the corresponding Git commit SHA.

GitHub Actions authenticates with AWS through OIDC,
without storing long-lived AWS access keys in GitHub.

AWS Systems Manager executes the deployment script
on EC2 without requiring public SSH access for
GitHub-hosted runners.

The deployment script:

- Validates the requested image version
- Prevents concurrent deployments
- Records the previous application image
- Retrieves Docker Hub credentials from Parameter Store
- Downloads the new image before stopping the application
- Replaces the backend container
- Checks application health through Spring Boot Actuator
- Attempts to restore the previous image if deployment fails

The pipeline also verifies the public HTTPS health
endpoint after deployment.

### Frontend Pipeline

```mermaid
flowchart LR
    A[GitHub Actions] --> B[npm ci]
    B --> C[Audit and Lint]
    C --> D[TypeScript and Vite Build]
    D --> E[Build Artifact]
    E --> F[AWS OIDC]
    F --> G[Upload to S3]
    G --> H[CloudFront Invalidation]
    H --> I[Deployment Verification]
```

The frontend deployment publishes the verified build
artifact to S3, uploads static assets before the entry
HTML file, invalidates CloudFront cache and verifies
the deployed entry file.

### Deployment Verification

The first successful automated backend deployment
completed with:

| Stage | Duration |
|---|---|
| Backend CI | 35 seconds |
| Backend CD | 99 seconds |
| Container startup and health verification | Approximately 25 seconds |

These measurements represent an observed deployment run,
rather than guaranteed deployment performance.

## Local Development

### Prerequisites

- Java 17
- PostgreSQL 17
- Git
- BALLDONTLIE API key with access to the required endpoints

Maven Wrapper is included in the repository.

### Clone the Repository

```bash
git clone https://github.com/Fuzhaoz/nba-stats-api.git
cd nba-stats-api
```

### Create the Database

```sql
CREATE DATABASE nba_stats;
```

### Environment Configuration

Refer to `.env.example` for configuration values.

| Variable | Description |
|---|---|
| DB_URL | PostgreSQL JDBC URL |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| JWT_SECRET | JWT signing secret |
| API_KEY | BALLDONTLIE API key |
| CORS_ALLOWED_ORIGINS | Allowed frontend origins |
| SPRING_PROFILES_ACTIVE | Active Spring profile |
| APP_SCHEDULING_ENABLED | Enable scheduled synchronisation |
| APP_STARTUP_SYNC_ENABLED | Enable startup synchronisation |

Example local database URL:

```text
jdbc:postgresql://localhost:5432/nba_stats
```

Set the active Spring profile to `dev`.

Environment variables can be configured through the IDE
run configuration or operating system shell.

Spring Boot does not automatically load `.env.example`.
Actual credentials must not be committed to Git.

### Run the Application

macOS / Linux:

```bash
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Backend URL:

`http://localhost:8080`

Flyway initialises the database schema at startup.
NBA data must be synchronised or restored from a
compatible backup before data endpoints return
meaningful results.

## Running with Docker Compose

Docker Compose provides a local backend and PostgreSQL
environment without requiring a local Java or
PostgreSQL installation.

### Configure Environment Files

macOS / Linux:

```bash
cp .env.docker.example .env.docker
cp .env.postgres.example .env.postgres
```

Windows PowerShell:

```powershell
Copy-Item .env.docker.example .env.docker
Copy-Item .env.postgres.example .env.postgres
```

Replace placeholder credentials with valid values.

Ensure `DB_PASSWORD` matches `POSTGRES_PASSWORD`.

### Create Docker Resources

Create the external network and volume once,
if they do not already exist.

```bash
docker network create courtside-network
docker volume create courtside-postgres-data
```

### Build and Start

```bash
docker compose up -d --build
docker compose ps
```

### Local Docker Configuration

| Component | Configuration |
|---|---|
| Backend container | courtside-backend |
| Database container | courtside-db |
| Backend host port | 9090 |
| Backend container port | 8080 |
| Database internal port | 5432 |
| Database name | nba_stats_docker |
| Docker network | courtside-network |
| Persistent volume | courtside-postgres-data |

The database port is not published to the host.

Scheduled and startup synchronisation are disabled
in the Docker environment templates to avoid
unnecessary external API usage.

### Verify Health

```bash
curl http://localhost:9090/actuator/health
```

Expected status:

```json
{
  "status": "UP"
}
```

### Stop Containers

```bash
docker compose stop
```

Remove containers while retaining the external volume:

```bash
docker compose down
```

The persistent volume retains database data across
container recreations. It is not a replacement
for database backups.

## API Examples

Production API:

`https://courtside-api.duckdns.org`

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/teams | Retrieve teams |
| GET | /api/players/active?page=0&size=24 | Paginated active players |
| GET | /api/injuries/team/{teamId} | Team injury reports |
| GET | /api/injuries/player/{playerId} | Player injury information |
| GET | /api/leaders/{statType} | Statistical leaders |
| GET | /actuator/health | Application health |

Supported leader categories include points, rebounds,
assists, steals and blocks.

Injury reports reflect the latest available provider
data and do not represent confirmed game-specific
starting lineups.

## Testing

JUnit 5 and Mockito are used to test selected
service-layer behaviour, including authentication,
game details, player identification, team operations
and prediction logic.

Mocked dependencies allow these tests to run without
requiring a live database or external NBA API.

Run tests on macOS / Linux:

```bash
./mvnw test
```

Windows PowerShell:

```powershell
.\mvnw.cmd test
```

Build and verify:

```bash
./mvnw clean verify
```

Postman is used for manual API verification, including
authentication, public endpoints and application health.

## Project Structure

```text
nba-stats-api/
├── .github/
│   └── workflows/
│       ├── ci.yml
│       └── cd.yml
├── src/
│   ├── main/
│   │   ├── java/
│   │   └── resources/
│   │       └── db/migration/
│   └── test/
├── Dockerfile
├── Dockerfile.cd
├── pom.xml
├── .env.example
└── README.md
```

`Dockerfile` provides a multi-stage build for local
container development.

`Dockerfile.cd` packages the JAR already verified by CI,
avoiding a separate application build during deployment.

## Project Status

The production MVP is deployed and operational.

Completed:

- Full-stack application development
- External NBA data integration
- Automated data synchronisation
- Authentication and user features
- Responsive frontend
- Database migrations and data restoration
- Docker containerisation
- AWS production deployment
- HTTPS configuration
- Automated frontend and backend CI/CD
- Deployment health verification

### Known Limitations

- Single-container deployments involve brief downtime.
- Application rollback logic is implemented but has not
  been verified through an isolated failure scenario.
- Application rollback does not reverse database migrations.
- The EC2 deployment script is currently managed on the host.
- Data availability depends on external API access and
  subscription limits.
- Advanced monitoring, load testing and performance
  optimisation remain future improvements.

## Data Source

Basketball data is provided by the
[BALLDONTLIE API](https://www.balldontlie.io/).

COURTSIDE is an independent personal project and is not
affiliated with or endorsed by the NBA.

## Author

**Tony Fu**

Backend Developer | Java | Spring Boot | AWS

[GitHub](https://github.com/Fuzhaoz)
