# End-to-end demo through the gateway (Windows PowerShell 5+ / PowerShell 7).
# Usage (from the project folder):  powershell -ExecutionPolicy Bypass -File scripts\demo.ps1
$ErrorActionPreference = "Continue"
$GW  = "http://localhost:8080/api/v1"
$KEY = "solar-secret-key"
$H   = @{ "X-API-KEY" = $KEY }

function Step($t) { Write-Host "`n=== $t ===" -ForegroundColor Yellow }
function Call($method, $path, $body = $null, $headers = $H) {
    try {
        $params = @{ Method = $method; Uri = "$GW$path"; Headers = $headers; ContentType = "application/json" }
        if ($body) { $params.Body = ($body | ConvertTo-Json -Depth 5) }
        $r = Invoke-RestMethod @params
        $r | ConvertTo-Json -Depth 5 | Write-Host
        return $r
    } catch {
        $status = $_.Exception.Response.StatusCode.value__
        Write-Host "HTTP $status : $($_.ErrorDetails.Message)" -ForegroundColor Red
        return $null
    }
}

Step "0. Is the gateway up?"
try { Invoke-RestMethod "http://localhost:8080/actuator/health" | Out-Null; Write-Host "Gateway UP" -ForegroundColor Green }
catch { Write-Host "Gateway not reachable on :8080 - run 'docker compose ps' and wait until all services are healthy." -ForegroundColor Red; exit 1 }

Step "1. Register producers (REST -> SOAP CheckConnection)"
$p1 = Call POST "/producers" @{ name="Household Ben Ali"; address="12 Rue des Jasmins, Ariana"; gridConnectionId="GC-1001"; meterId="MTR-1001"; panelCapacityKw=6 }
$p2 = Call POST "/producers" @{ name="Household Trabelsi"; address="5 Av. Habib Bourguiba, La Marsa"; gridConnectionId="GC-1002"; meterId="MTR-1002"; panelCapacityKw=9 }
if (-not $p1) { $p1 = (Call GET "/producers")[0] }

Step "2. Suspended household is refused (expected 422)"
Call POST "/producers" @{ name="Household Hammami"; address="Rue X"; gridConnectionId="GC-2001"; meterId="MTR-9"; panelCapacityKw=3 } | Out-Null

Step "3. Publish an offer"
$start = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")
$end   = (Get-Date).ToUniversalTime().AddHours(6).ToString("yyyy-MM-ddTHH:mm:ssZ")
$offer = Call POST "/producers/$($p1.id)/offers" @{ quantityKwh=20; slotStart=$start; slotEnd=$end }

Step "4. Open offers (public)"
Call GET "/offers" $null @{} | Out-Null

Step "5. Current price (REST -> gRPC)"
Call GET "/prices/current" $null @{} | Out-Null

Step "6. Purchase: price(gRPC) -> reservation -> grid(SOAP) -> invoice -> certificate"
$ex = Call POST "/exchanges" @{ offerId=$offer.id; buyerName="Neighbor Sami"; quantityKwh=5 }

if ($ex) {
    Step "7. Invoice"
    Call GET "/exchanges/$($ex.id)/invoice" | Out-Null

    Step "8. Public certificate verification ($($ex.certificateCode))"
    Call GET "/certificates/$($ex.certificateCode)/verify" $null @{} | Out-Null
}

Step "9. Over-buying is refused (expected 409)"
Call POST "/exchanges" @{ offerId=$offer.id; buyerName="Greedy"; quantityKwh=500 } | Out-Null

Step "10. No API key (expected 401)"
Call POST "/exchanges" @{ offerId=$offer.id; buyerName="x"; quantityKwh=1 } @{} | Out-Null

Write-Host "`nDashboard: http://localhost:8080" -ForegroundColor Green
