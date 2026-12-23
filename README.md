# Chess Tactics REST API

A Spring Boot backend for practising chess tactics. Users can retrieve puzzles and check their moves against stored solutions.

## Tech stack

- Java 21
- Spring Boot 3.5
- Spring Web, Spring Data JPA, Bean Validation
- PostgreSQL
- Maven
- Docker and Docker Compose
- JUnit 5, MockMvc and H2

## Getting started

### Quick demo

The easiest way to try the application is to run it with the `demo` profile:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

This uses an in-memory H2 database with four sample puzzles, including a mate in two. No PostgreSQL installation is required.

In IntelliJ IDEA, run `ChessTacticsApplication` with `--spring.profiles.active=demo` in the program arguments.

### Docker

```bash
docker compose up --build -d
```

To view application logs:

```bash
docker compose logs -f app
```

Once the application starts, the API is available at:

http://localhost:8080/api/v1/puzzles

PostgreSQL data is stored in a persistent volume. The application initializes the database and inserts sample puzzles on startup without duplicating existing positions.

The default credentials are intended for local development. To use a different database password, set `DB_PASSWORD` before the volume is initialized for the first time.

To stop the application:

```bash
docker compose down
```

### Local PostgreSQL

Create a PostgreSQL user and database:

```sql
CREATE ROLE chess LOGIN PASSWORD 'chess';
CREATE DATABASE chess_tactics OWNER chess;
```

Configure the connection and start the application:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/chess_tactics
export DB_USER=chess
export DB_PASSWORD=chess

mvn spring-boot:run
```

Use your own database credentials if you already have a PostgreSQL instance configured.

## API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/puzzles` | List puzzles with optional filters and pagination |
| GET | `/api/v1/puzzles/{id}` | Get a specific puzzle |
| POST | `/api/v1/puzzles/{id}/check` | Check a move |
| POST | `/api/v1/puzzles/{id}/check-line` | Check the player's move sequence |

### List and filter puzzles

```bash
curl http://localhost:8080/api/v1/puzzles
curl "http://localhost:8080/api/v1/puzzles?difficulty=EASY"
curl "http://localhost:8080/api/v1/puzzles?category=KNIGHT_FORK"
curl "http://localhost:8080/api/v1/puzzles?difficulty=EASY&category=BACK_RANK_MATE"
```

Both query parameters are optional and can be combined with AND logic.

- `difficulty`: `EASY`, `MEDIUM`, `HARD`
- `category`: `MATE_IN_ONE`, `MATE_IN_TWO`, `BACK_RANK_MATE`, `KNIGHT_FORK`

Use the uppercase enum values. Omitted or empty parameters do not filter the
list. Unsupported values return `400 Bad Request` with the allowed values.
Results are ordered by ID, contain no solutions and return an empty array
when no puzzles match.

### Paginate puzzles

```bash
curl -i "http://localhost:8080/api/v1/puzzles?page=0&size=2"
curl -i "http://localhost:8080/api/v1/puzzles?difficulty=EASY&page=1&size=1"
```

- `page`: zero-based page index (default: 0).
- `size`: page size from 1 to 100 (default: 10).

Pagination is enabled when at least one of these parameters has a value.
Requests without pagination still return the complete matching list.
Paginated responses retain the JSON array format and include these headers:

- `X-Total-Count`: number of puzzles matching the filters across all pages.
- `X-Total-Pages`: number of pages at the requested page size.

A page beyond the available results returns an empty array with the total
counts. Invalid pagination parameters, including offsets exceeding the JPA
integer limit, return `400 Bad Request`.

### Get a puzzle

```bash
curl http://localhost:8080/api/v1/puzzles/1
```

Example response:

```json
{
  "id": 1,
  "fen": "7k/8/5KQ1/8/8/8/8/8 w - - 0 1",
  "difficulty": "EASY",
  "category": "MATE_IN_ONE",
  "playerMoveCount": 1
}
```

### Check a move

```bash
curl -X POST http://localhost:8080/api/v1/puzzles/1/check \
  -H 'Content-Type: application/json' \
  -d '{"move":"g6g7"}'
```

Response:

```json
{
  "correct": true
}
```

Positions are stored in FEN format and moves use UCI notation (e.g. `e2e4` or `e7e8q` for promotion).

The `check` endpoint compares the move with the first move of the stored line.
For multi-move puzzles, use `check-line` to determine whether the puzzle is solved.

Invalid requests return `400 Bad Request`, while unknown puzzles return `404 Not Found`.

### Solve a multi-move puzzle

The `playerMoveCount` field indicates how many moves the solving player must
submit. Retrieve the puzzle with category `MATE_IN_TWO` first and use its ID
(4 on a fresh database).

```bash
curl "http://localhost:8080/api/v1/puzzles?category=MATE_IN_TWO"
curl -X POST http://localhost:8080/api/v1/puzzles/4/check-line \
  -H 'Content-Type: application/json' \
  -d '{"moves":["e2e8"]}'
```

```json
{"correct":true,"solved":false,"opponentMove":"a8e8"}
```

Submit the player's full move history, excluding the opponent's moves:

```bash
curl -X POST http://localhost:8080/api/v1/puzzles/4/check-line \
  -H 'Content-Type: application/json' \
  -d '{"moves":["e2e8","e1e8"]}'
```

```json
{"correct":true,"solved":true,"opponentMove":null}
```

An incorrect or excessively long sequence relative to the puzzle returns
`{"correct":false,"solved":false,"opponentMove":null}`.
The request must contain 1–20 syntactically valid UCI player moves.
Each request is independent and checks the submitted history against a single
curated line. A correct incomplete history reveals only the opponent's next
reply. The API does not calculate chess moves, accept alternative solutions
or persist user progress.

Existing single-move puzzles remain valid. On startup, the SQL schema
initialization widens the existing solution column to store complete lines
without deleting existing puzzles.

## Build and test

```bash
mvn clean verify
```

Integration tests cover the REST API, service layer and database operations using H2 in PostgreSQL compatibility mode.

The test suite does not require an external database.

## Future plans

- Expand the puzzle collection.
- Introduce user accounts and progress tracking.
