# GateKeeper Gateway + Analytics implementation

## Ports
- API Management Service: 8081 (existing; left unchanged)
- SmartGatewayService: 8080
- AnalyticsService: 8082

## Infrastructure
Start the shared infrastructure (Redis, Kafka and MongoDB) using the existing compose file:

```powershell
cd ApiManagementService
docker compose up -d
```

Kafka must be reachable at `localhost:9092`. The existing API Management service must be running at `http://localhost:8081` and must expose `GET /api/gateway/routes` to the gateway service account.

## Run services (Windows)
```powershell
cd SmartGatewayService\SmartGatewayService
.\mvnw.cmd spring-boot:run

cd ..\..\AnalyticsService\AnalyticsService
.\mvnw.cmd spring-boot:run
```

## Analytics endpoints
- `GET http://localhost:8082/api/analytics/health`
- `GET http://localhost:8082/api/analytics/summary`
- `GET http://localhost:8082/api/analytics/summary?from=2026-12-27T00:00:00Z&to=2026-12-28T00:00:00Z`
- `GET http://localhost:8082/api/analytics/timeseries?interval=hour`
- `GET http://localhost:8082/api/analytics/tenants/{tenantId}`
- `GET http://localhost:8082/api/analytics/routes/{routeId}`

## Gateway request flow
The gateway matches incoming request paths against active routes returned by API Management. It enforces allowed HTTP methods and Redis-backed requests-per-minute limits, forwards the request to `targetBaseUrl + targetPathPrefix + remainingPath`, applies configured request/response header rules, and returns the upstream status/body/headers with an `X-Correlation-ID`.

For POST routes with idempotency enabled, send an `Idempotency-Key` header. Successful/non-5xx upstream responses are cached in Redis for 24 hours.

## Analytics event
The gateway publishes one `gateway-analytics-events` Kafka event per handled request. The event contains event/route/organization identifiers, method/path, status, response time, timestamp, success flag and correlation ID. Client IP is included for operational troubleshooting; remove or hash it if your privacy policy requires that. Authorization headers, JWTs, request bodies and response bodies are never sent to analytics.

## Important limitations / next hardening
- Gateway route traffic is currently permit-all because the gateway is the public data-plane entry point. Before deployment, implement route-level JWT/API-key policy enforcement based on the policy fields exposed by API Management. Analytics endpoints are also permit-all for local integration; add JWT resource-server validation and tenant/role authorization before deployment.
- CORS defaults to `*` for local development. Set `GATEKEEPER_CORS_ALLOWED_ORIGINS` to a comma-separated allowlist of trusted frontend origins in deployment.
- Gateway route loading uses the existing management service credentials. Keep those credentials in environment variables and rotate the demo password.
- Configure trusted-proxy handling before relying on `X-Forwarded-For`; otherwise spoofed client IPs could affect rate limits.
- Idempotency storage currently caches response status/content type/body; for concurrent duplicate POSTs, add an atomic in-progress lock and request-body fingerprint before production.
- Add retention/TTL policy and Mongo indexes after deciding the required analytics retention window.
- The implementation has not been executed against your local Kafka/Redis/Mongo/API Management runtime in this environment.
