#!/usr/bin/env bash
# End-to-end demo through the gateway. Requires: curl (+ jq optional). Works in Git Bash on Windows.
GW=${GW:-http://localhost:8080/api/v1}
KEY=${KEY:-solar-secret-key}
J='Content-Type: application/json'
# -sS: silent but show errors; print HTTP status after each body
curl() { command curl -sS -w '\n[HTTP %{http_code}]\n' "$@"; }
pretty() { cat; }
step() { echo; echo "=== $* ==="; }

step "0. Is the gateway up?"
if ! command curl -s -o /dev/null http://localhost:8080/actuator/health; then
  echo "Gateway not reachable on http://localhost:8080"
  echo "-> run: docker compose ps   (all services must be 'healthy')"
  echo "-> logs of a failing service: docker compose logs <service-name> --tail 80"
  exit 1
fi
echo "Gateway UP"

step "1. Register producers (REST -> SOAP CheckConnection)"
curl -s -X POST "$GW/producers" -H "$J" -H "X-API-KEY: $KEY" \
  -d '{"name":"Household Ben Ali","address":"12 Rue des Jasmins, Ariana","gridConnectionId":"GC-1001","meterId":"MTR-1001","panelCapacityKw":6}' | pretty
curl -s -X POST "$GW/producers" -H "$J" -H "X-API-KEY: $KEY" \
  -d '{"name":"Household Trabelsi","address":"5 Av. Habib Bourguiba, La Marsa","gridConnectionId":"GC-1002","meterId":"MTR-1002","panelCapacityKw":9}' | pretty

step "2. Suspended household is refused (SOAP connected=false)"
curl -s -X POST "$GW/producers" -H "$J" -H "X-API-KEY: $KEY" \
  -d '{"name":"Household Hammami","address":"Rue X","gridConnectionId":"GC-2001","meterId":"MTR-9","panelCapacityKw":3}' | pretty

step "3. Publish offers"
START=$(date -u +%Y-%m-%dT%H:%M:%SZ)
END=$(date -u -d '+6 hours' +%Y-%m-%dT%H:%M:%SZ 2>/dev/null || date -u -v+6H +%Y-%m-%dT%H:%M:%SZ)
curl -s -X POST "$GW/producers/1/offers" -H "$J" -H "X-API-KEY: $KEY" \
  -d "{\"quantityKwh\":20,\"slotStart\":\"$START\",\"slotEnd\":\"$END\"}" | pretty
curl -s -X POST "$GW/producers/2/offers" -H "$J" -H "X-API-KEY: $KEY" \
  -d "{\"quantityKwh\":35,\"slotStart\":\"$START\",\"slotEnd\":\"$END\"}" | pretty

step "4. Open offers (public)"
curl -s "$GW/offers" | pretty

step "5. Current price (REST -> gRPC)"
curl -s "$GW/prices/current" | pretty

step "6. Purchase: price(gRPC) -> reservation -> grid(SOAP) -> invoice -> certificate"
curl -s -X POST "$GW/exchanges" -H "$J" -H "X-API-KEY: $KEY" \
  -d '{"offerId":1,"buyerName":"Neighbor Sami","quantityKwh":5}' | tee /tmp/solar-ex.json | pretty
CODE=$(sed -n 's/.*"certificateCode":"\([^"]*\)".*/\1/p' /tmp/solar-ex.json)

step "7. Invoice"
curl -s "$GW/exchanges/1/invoice" -H "X-API-KEY: $KEY" | pretty

step "8. Public certificate verification ($CODE)"
curl -s "$GW/certificates/$CODE/verify" | pretty

step "9. Over-buying is refused (409)"
curl -s -X POST "$GW/exchanges" -H "$J" -H "X-API-KEY: $KEY" \
  -d '{"offerId":1,"buyerName":"Greedy","quantityKwh":500}' | pretty

step "10. No API key -> 401"
curl -s -X POST "$GW/exchanges" -H "$J" -d '{"offerId":1,"buyerName":"x","quantityKwh":1}' | pretty

echo; echo "Dashboard: http://localhost:8080"
