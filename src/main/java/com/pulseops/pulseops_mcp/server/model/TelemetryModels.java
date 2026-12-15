package com.pulseops.pulseops_mcp.server.model;
import java.util.List;

public class TelemetryModels {
    public record LogEntry(
            String timestamp,
            String service,
            String level,
            String traceId,
            String message
    ) {}

    public record ServiceHealth(
            String service,
            String status,          // HEALTHY, DEGRADED, DOWN
            double errorRatePct,
            int p99LatencyMs,
            String resourceBottleneck
    ) {}

    public record DeploymentRecord(
            String deploymentId,
            String service,
            String version,
            String deployedAt,
            String deployedBy,
            List<String> configChanges
    ) {}

    public record IncidentTicket(
            String ticketId,
            String title,
            String severity,
            String suspectedService,
            String rootCauseSummary,
            String status
    ) {}
}
