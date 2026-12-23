# Chess Tactics REST API

A Java backend portfolio project for practising chess tactics. The API lists
curated puzzles, returns individual positions and checks a submitted move against
the stored solution.

## Stack

- Java 21, Maven, Spring Boot 3.5
- Spring Web, Spring Data JPA, Bean Validation
- PostgreSQL, Docker Compose
- JUnit 5, Spring MockMvc and H2 for integration tests and local demos

## Quick demo without PostgreSQL

With JDK 21 and Maven:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

In IntelliJ IDEA, reload the Maven project and run `ChessTacticsApplication`
with `--spring.profiles.active=demo` in the run configuration's Program arguments.

Alternatively, build and run the executable JAR:

```bash
mvn clean package
java -jar target/chess-tactics-rest-api-1.0-SNAPSHOT.jar --spring.profiles.active=demo
```

The demo profile uses an in-memory H2 database and recreates the three sample
puzzles on each launch. PostgreSQL remains the default database.

## Run with Docker

With Docker and the Compose plugin installed, run:

```bash
docker compose up --build -d
docker compose logs -f app
```

Once the application has started, the API is available at
`http://localhost:8080/api/v1/puzzles`. PostgreSQL stores its data in a named
volume. On startup, the application creates the schema and inserts three demo
puzzles without duplicating existing positions.

The HTTP port is published on the loopback interface. The PostgreSQL port is
private to the Compose network. The default database password is a public
demo value, and it can be overridden with the `DB_PASSWORD` environment variable
before the database volume is first initialized.

Stop the containers with `docker compose down`.

## Run locally

Use JDK 21, Maven and a running PostgreSQL instance. Create a database called
`chess_tactics` and a user with permission to create tables and read/write data.
For a fresh local setup, connect as a PostgreSQL administrator and run these
statements separately:

```sql
CREATE ROLE chess LOGIN PASSWORD 'chess';
CREATE DATABASE chess_tactics OWNER chess;
```

If the role or database already exists, use its existing credentials and
ensure the role has the necessary database and schema permissions.

Configure the connection via environment variables:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/chess_tactics
export DB_USER=chess
export DB_PASSWORD=chess
mvn spring-boot:run
```

The Compose credentials and these defaults are for local demonstrations.
Use the actual database credentials if your local PostgreSQL instance has
different users or passwords. A PostgreSQL password authentication failure
means the configured account or password must be corrected before startup.

## API

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/puzzles` | List puzzles ordered by ID |
| GET | `/api/v1/puzzles/{id}` | Retrieve a puzzle |
| POST | `/api/v1/puzzles/{id}/check` | Check a submitted UCI move |

```bash
curl http://localhost:8080/api/v1/puzzles
curl http://localhost:8080/api/v1/puzzles/1
curl -X POST http://localhost:8080/api/v1/puzzles/1/check \
  -H 'Content-Type: application/json' \
  -d '{"move":"g6g7"}'
```

Example puzzle from a fresh database:

```json
{
  "id": 1,
  "fen": "7k/8/5KQ1/8/8/8/8/8 w - - 0 1",
  "difficulty": "EASY",
  "category": "MATE_IN_ONE"
}
```

The check endpoint returns `{"correct":true}` for the expected move or
`{"correct":false}` for another syntactically valid move. Use the actual IDs
returned by the list endpoint if the database already contains data.

Invalid IDs or request bodies return HTTP 400, and unknown positive IDs return
HTTP 404. Errors include a Problem Details JSON response.

UCI moves use lowercase coordinates (e.g. `e2e4` or `e7e8q` for promotion).
The API validates this format and compares the move with the single stored
solution. Chess legality checks and alternative correct moves are outside the MVP.

## Build and test

```bash
mvn clean verify
```

The integration tests exercise the HTTP layer, service, repository and SQL
initialization using the demo profile with H2 in PostgreSQL compatibility mode.
No external database is needed for the test suite. Maven also produces an
executable Spring Boot JAR in `target/`.
