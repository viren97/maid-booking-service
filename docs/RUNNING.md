# Running the service

Two ways to run it: with a JDK, or with only Docker. Either way the API is on `http://localhost:8080`.
Data lives in memory, so a restart starts empty.

## Option 1: with Java

Needs JDK 17 or newer (`java -version`). The Gradle wrapper downloads Gradle itself.

```bash
./gradlew bootRun          # start the app
./gradlew test             # run all tests
./gradlew build            # tests + jar in build/libs/maid-booking-service.jar
java -jar build/libs/maid-booking-service.jar
```

## Option 2: with Docker only

Needs Docker (Docker Desktop on macOS/Windows). No JDK needed: the image builds the jar inside a JDK stage and runs
it on a slim Java 17 runtime as a non-root user.

```bash
docker compose up --build  # build and start
docker compose down        # stop
```

Without Compose:

```bash
docker build -t maid-booking-service .
docker run --rm -p 8080:8080 maid-booking-service
```

## Check it's up

```bash
curl -s http://localhost:8080/actuator/health        # {"status":"UP"}
```

Then open `http://localhost:8080/swagger-ui.html` to try endpoints in the browser, or follow the copy-paste
walkthrough in [API.md](API.md#try-it-end-to-end).

## Configuration

Set as environment variables (or `-e` with `docker run`, or `environment:` in `docker-compose.yml`).

| Variable | Default | Meaning |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `PRICING_STRATEGY` | `standard` | `standard` = hourly rate × duration; `peak` = adds the peak-hour surcharge |
| `PRICING_PEAK_START` / `PRICING_PEAK_END` | `07:00` / `10:00` | Peak window (only with `peak`) |
| `PRICING_PEAK_SURCHARGE_PERCENT` | `20` | Surcharge inside the peak window |

Example: `PRICING_STRATEGY=peak ./gradlew bootRun`

## Troubleshooting

| Problem | Fix |
|---|---|
| Port 8080 in use | `SERVER_PORT=9090 ./gradlew bootRun`, or `docker run -p 9090:8080 …` |
| `400` on search with a time | Encode `+` in the offset as `%2B` in the query string |
| Instant booking returns `409` | Instant starts *now*; it only succeeds inside the maid's working hours |
| Data disappeared | Storage is in memory; it resets on every restart |
