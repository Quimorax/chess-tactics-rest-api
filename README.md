# Chess Tactics REST API

A Spring Boot API for practising chess tactics. Find puzzles by difficulty or theme, submit a move and get the opponent's reply as you work through a solution.

**Stack:** Java 21, Spring Boot 3.5, Spring Data JPA, PostgreSQL, Maven, Docker.

## Quick start

With JDK 21 and Maven installed, run this from the project root:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

The demo loads four puzzles into an in-memory H2 database. Open [the puzzle list](http://localhost:8080/api/v1/puzzles) or try the examples below in a second terminal.

<details>
<summary>Run with PostgreSQL and Docker Compose</summary>

```bash
docker compose up --build -d
docker compose logs -f app
```

The API uses the same URL. PostgreSQL stores data in a persistent volume.
The default credentials are for local development. To change the password,
set `DB_PASSWORD` before the first run.

Stop the services with `docker compose down`.

</details>

## Try a mate in two

In the demo, puzzle 4 takes two moves to solve. Send your first move in UCI notation:

```bash
curl http://localhost:8080/api/v1/puzzles/4
curl http://localhost:8080/api/v1/puzzles/4/check-line \
  -H 'Content-Type: application/json' \
  -d '{"moves":["e2e8"]}'
```

```json
{"correct":true,"solved":false,"opponentMove":"a8e8"}
```

The API keeps no session state. Send both of your moves on the next request, leaving out the opponent's reply:

```bash
curl http://localhost:8080/api/v1/puzzles/4/check-line \
  -H 'Content-Type: application/json' \
  -d '{"moves":["e2e8","e1e8"]}'
```

```json
{"correct":true,"solved":true,"opponentMove":null}
```

Each puzzle has one stored solution. The API does not evaluate alternative lines or save player progress.

## Endpoints

All paths are relative to `/api/v1/puzzles`.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | (base path) | List puzzles without solutions |
| GET | `/{id}` | Get a position in FEN, difficulty, category and player move count |
| POST | `/{id}/check` | Check the first move only, e.g. `{"move":"g6g7"}` |
| POST | `/{id}/check-line` | Check 1–20 player moves and return the next reply or the solved status |

### Filters and pagination

```bash
curl -i "http://localhost:8080/api/v1/puzzles?difficulty=EASY&page=0&size=2"
```

- `difficulty`: `EASY`, `MEDIUM`, `HARD`
- `category`: `MATE_IN_ONE`, `MATE_IN_TWO`, `BACK_RANK_MATE`, `KNIGHT_FORK`

Both filters can be combined. Omit `page` and `size` to get all matches.
Setting either enables pagination, starting at page 0 with a default size of 10 (range 1–100).
Totals appear in the `X-Total-Count` and `X-Total-Pages` headers.

Invalid input returns `400 Bad Request`. Unknown puzzle IDs return `404 Not Found`.

## Tests

```bash
mvn clean verify
```

Integration tests use JUnit 5, MockMvc and H2 in PostgreSQL compatibility mode.
