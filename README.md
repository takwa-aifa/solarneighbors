# ☀️ SolarNeighbors

**Local solar energy market between neighbors, with dynamic pricing and certification of origin.**
Mini-project – SOA Architecture and Web Services · Group TP10 · Nesrin MAKHLOUF, Takwa AIFA

Households with solar panels publish their surplus, smart meters stream their readings, the price is
recomputed live from supply and demand, and every exchange is declared to the grid operator and certified.

## Architecture

```mermaid
flowchart LR
    client([Web dashboard / curl]) -->|HTTP /api/v1 + X-API-KEY| gw[API Gateway<br/>Spring Cloud Gateway :8080]
    gw -->|REST| prod[Producers & Offers :8081]
    gw -->|REST| exch[Exchanges & Invoices :8082]
    gw -->|REST| cert[Green Certificates :8083]

    prod -->|SOAP CheckConnection| grid[Grid Operator :8086<br/>Spring-WS]
    exch -->|REST get/reserve/release offer| prod
    exch -->|gRPC GetCurrentPrice<br/>circuit breaker| price[Price :9095]
    exch -->|SOAP DeclareInjection<br/>retry + backoff| grid
    exch -->|REST issue certificate| cert
    price -->|gRPC GetAggregatedProduction| meters[Meters :9094]
    sim[Meter simulator] -->|gRPC client streaming SendReadings| meters
    price -.->|gRPC server streaming StreamPrices| exch
    price -.->|gRPC server streaming| sim

    prod --- db1[(PostgreSQL producers_db)]
    exch --- db2[(PostgreSQL exchanges_db)]
    cert --- db3[(PostgreSQL certificates_db)]
    meters --- db4[(PostgreSQL meters_db)]
    price --- db5[(PostgreSQL price_db)]
    grid --- db6[(H2 file)]
```

| Service | Style | Port(s) | Storage | Responsibility |
|---|---|---|---|---|
| api-gateway | HTTP gateway | 8080 | — | Single entry point `/api/v1`, routing, API-key auth, demo dashboard |
| producers-service | REST | 8081 | PostgreSQL | Producer households, installations, surplus offers |
| exchanges-service | REST | 8082 | PostgreSQL | Purchases, contracts, invoices; orchestrates the other services |
| certificates-service | REST | 8083 | PostgreSQL | Issue + public verification of certificates of solar origin |
| meters-service | gRPC | 9094 (+8084 health) | PostgreSQL | Receives meter readings (client streaming), aggregates production |
| price-service | gRPC | 9095 (+8085 health) | PostgreSQL | Supply/demand price, unary + server streaming |
| grid-operator-service | SOAP | 8086 (`/ws`) | H2 file | Simulated grid operator: connection check, injection declaration, SOAP Faults |
| meter-simulator | gRPC client | — | — | Simulated smart meters + live-price subscriber |

Shared contracts: `grpc-contract` (`.proto` → generated stubs) and `grid-contract` (JAXB classes matching `grid.xsd`).

## Run everything (Docker – recommended)

Requirements: Docker Desktop only (no local Java/Maven needed).

```bash
docker compose up --build        # first build: ~5–10 min (downloads Maven dependencies)
```

Then open:

- **Dashboard**: http://localhost:8080 (live price, register producer, publish offer, buy, verify certificate)
- Swagger UI: http://localhost:8081/swagger-ui.html · http://localhost:8082/swagger-ui.html · http://localhost:8083/swagger-ui.html
- WSDL: http://localhost:8086/ws/grid.wsdl
- End-to-end script: `bash scripts/demo.sh` (Git Bash on Windows) or `scripts/demo.http` in IntelliJ / VS Code

Grid connection points seeded in the Grid Operator: `GC-1001` … `GC-1005` (ACTIVE), `GC-2001` (SUSPENDED).
The simulator streams meters `MTR-1001` … `MTR-1005`. API key: `solar-secret-key`.

## Run from the IDE (development)

```bash
docker compose up -d postgres          # only the database
mvn clean install -DskipTests          # generates gRPC stubs + builds all modules
```

Then start, in this order: `GridOperatorApplication`, `MetersApplication`, `PriceApplication`, `ProducersApplication`,
`CertificatesApplication`, `ExchangesApplication`, `GatewayApplication`, `MeterSimulatorApplication`.
All defaults point to `localhost`, so no configuration is needed.

> IntelliJ: after `mvn install`, if the generated gRPC classes are red, right-click `grpc-contract` → Maven → *Generate Sources and Update Folders*.

## Purchase flow (orchestration in exchanges-service)

1. `GET /offers/{id}` on Producers (REST) – offer still open, enough kWh
2. `GetCurrentPrice()` on Price (gRPC unary, 2 s deadline, **circuit breaker** → fallback *last known price*)
3. `POST /offers/{id}/reservations` on Producers (REST, optimistic locking)
4. `DeclareInjection` on Grid Operator (SOAP, **retry with exponential backoff**, idempotent per exchange)
   – on failure: reservation released (**compensation**), exchange `FAILED`
5. Invoice created (VAT 19 %)
6. `POST /certificates` on Green Certificates (REST) → exchange `CERTIFIED`

Price formula: `price = base × (demand + 1) / (supply + 1)`, clamped to [0.08, 0.45] TND/kWh, recomputed every 5 s
from the last 60 s of readings.

## Resilience demo

```bash
docker compose stop price-service      # buy something: priceSource = FALLBACK_LAST_KNOWN
curl http://localhost:8082/actuator/circuitbreakers   # state OPEN after a few calls
docker compose start price-service

docker compose stop grid-operator-service   # buy: 3 attempts (see logs), then FAILED + reservation released
docker compose start grid-operator-service
```

## Main endpoints (through the gateway, prefix `/api/v1`)

| Method | Path | Auth |
|---|---|---|
| POST/GET/PUT/DELETE | `/producers`, `/producers/{id}` | key |
| POST/GET | `/producers/{id}/offers` | key |
| GET | `/offers`, `/offers/{id}` | public |
| POST | `/exchanges` | key |
| GET | `/exchanges`, `/exchanges/{id}`, `/exchanges/{id}/invoice`, `/invoices` | key |
| GET | `/prices/current`, `/prices/stream` (SSE) | public |
| GET | `/certificates`, `/certificates/{code}`, `/certificates/{code}/verify` | public |
