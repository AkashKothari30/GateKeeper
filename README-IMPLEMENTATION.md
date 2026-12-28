# GateKeeper implementation handoff

The updated archive adds the request-proxy path to SmartGatewayService and a first working Kafka-to-MongoDB analytics pipeline. API Management Service source files are preserved as supplied.

## Local startup order
1. From `ApiManagementService`, run `docker compose up -d` (Redis, Kafka, MongoDB).
2. Start API Management Service on port `8081`.
3. Start AnalyticsService on port `8082`.
4. Start SmartGatewayService on port `8080`.

The gateway fetches active route configuration from API Management at startup and refreshes on the existing configuration Kafka topic. A request to a configured route should be sent to port `8080`, not directly to the target server.

See `IMPLEMENTATION-NOTES.md` for endpoint contracts, environment variables, limitations, and Postman checks.
