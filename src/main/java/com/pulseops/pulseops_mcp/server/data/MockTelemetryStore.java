package com.pulseops.pulseops_mcp.server.data;

import com.pulseops.pulseops_mcp.server.model.TelemetryModels.DeploymentRecord;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.IncidentTicket;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.LogEntry;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.ServiceHealth;
import org.springframework.stereotype.Component;
import java.util.Optional;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Component
public class MockTelemetryStore {

    private static final DateTimeFormatter HH_MM_SS = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ConcurrentLinkedDeque<LogEntry> logs = new ConcurrentLinkedDeque<>(List.of(
            new LogEntry("09:45:12", "payment-gateway-service", "INFO", "tr-101", "Settlement batch #441 processed in 112ms"),
            new LogEntry("09:58:03", "payment-gateway-service", "INFO", "tr-102", "UPI intent settlement succeeded in 135ms"),
            new LogEntry("10:00:14", "payment-gateway-service", "WARN", "tr-201", "HikariPool-1 - Thread starvation or clock leap detected"),
            new LogEntry("10:01:09", "payment-gateway-service", "ERROR", "tr-202", "SQLTransientConnectionException: HikariPool-1 - Connection is not available, request timed out after 500ms"),
            new LogEntry("10:02:44", "payment-gateway-service", "ERROR", "tr-203", "PaymentSettlementException: Failed to acquire DB connection for txn_id=TXN99821"),
            new LogEntry("10:04:19", "payment-gateway-service", "ERROR", "tr-204", "SQLTransientConnectionException: HikariPool-1 - Connection is not available, request timed out after 500ms"),
            new LogEntry("10:03:00", "fraud-check-service", "INFO", "tr-203", "Risk score evaluated (0.04) in 18ms"),
            new LogEntry("10:03:05", "ledger-service", "INFO", "tr-203", "Double-entry ledger heartbeat OK")
    ));

    private final ConcurrentHashMap<String, ServiceHealth> healthMap = new ConcurrentHashMap<>(Map.of(
            "payment-gateway-service", new ServiceHealth(
                    "payment-gateway-service", "DEGRADED", 42.6, 4820,
                    "HikariCP DB pool exhausted (5/5 active connections, 64 threads waiting)"
            ),
            "fraud-check-service", new ServiceHealth(
                    "fraud-check-service", "HEALTHY", 0.01, 22, "None"
            ),
            "ledger-service", new ServiceHealth(
                    "ledger-service", "HEALTHY", 0.00, 35, "None"
            )
    ));

    private final ConcurrentLinkedDeque<DeploymentRecord> deployments = new ConcurrentLinkedDeque<>(List.of(
            new DeploymentRecord(
                    "DEP-8841",
                    "payment-gateway-service",
                    "v2.14.0",
                    "09:52:00",
                    "ci-cd-bot (PR #419)",
                    List.of(
                            "db.hikari.maximum-pool-size: 50 -> 5 (accidental staging override)",
                            "db.hikari.connection-timeout-ms: 3000 -> 500"
                    )
            ),
            new DeploymentRecord(
                    "DEP-8839",
                    "fraud-check-service",
                    "v1.9.2",
                    "07:15:00",
                    "ci-cd-bot (PR #412)",
                    List.of("Updated ML model threshold from 0.85 to 0.87")
            )
    ));

    private final ConcurrentLinkedDeque<IncidentTicket> createdTickets = new ConcurrentLinkedDeque<>();

    public List<LogEntry> findLogs(String service, String fromTime) {
        return logs.stream()
                .filter(l -> service == null || service.isBlank() || l.service().equalsIgnoreCase(service))
                .filter(l -> fromTime == null || fromTime.isBlank() || l.timestamp().compareTo(fromTime) >= 0)
                .toList();
    }

    public LogEntry appendLog(String timestamp, String service, String level, String traceId, String message) {
        String ts = (timestamp == null || timestamp.isBlank())
                ? LocalTime.now().format(HH_MM_SS)
                : timestamp;
        String resolvedTrace = (traceId == null || traceId.isBlank())
                ? "tr-" + UUID.randomUUID().toString().substring(0, 6)
                : traceId;
        LogEntry entry = new LogEntry(ts, service, level, resolvedTrace, message);
        logs.addLast(entry);
        return entry;
    }

    public ServiceHealth findHealth(String service) {
        if (service == null || service.isBlank()) {
            return new ServiceHealth("unknown", "UNKNOWN", 0.0, 0, "Service name not provided");
        }
        return healthMap.getOrDefault(
                service.toLowerCase(),
                new ServiceHealth(service, "UNKNOWN", 0.0, 0, "Service not registered in telemetry")
        );
    }

    public ServiceHealth updateHealth(ServiceHealth health) {
        healthMap.put(health.service().toLowerCase(), health);
        return health;
    }

    public List<DeploymentRecord> findDeployments(String service) {
        return deployments.stream()
                .filter(d -> service == null || service.isBlank() || d.service().equalsIgnoreCase(service))
                .toList();
    }

    public DeploymentRecord addDeployment(
            String deploymentId,
            String service,
            String version,
            String deployedAt,
            String deployedBy,
            List<String> configChanges
    ) {
        String id = (deploymentId == null || deploymentId.isBlank())
                ? "DEP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
                : deploymentId;
        String ts = (deployedAt == null || deployedAt.isBlank())
                ? LocalTime.now().format(HH_MM_SS)
                : deployedAt;
        DeploymentRecord record = new DeploymentRecord(
                id,
                service,
                version,
                ts,
                deployedBy,
                configChanges == null ? List.of() : List.copyOf(configChanges)
        );
        deployments.addFirst(record);
        return record;
    }

    public IncidentTicket saveTicket(String title, String severity, String service, String summary) {
        String id = "INC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        IncidentTicket ticket = new IncidentTicket(id, title, severity, service, summary, "OPEN");
        createdTickets.addLast(ticket);
        return ticket;
    }

    public List<IncidentTicket> getAllTickets() {
        return List.copyOf(createdTickets);
    }

    public Optional<IncidentTicket> findTicketById(String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            return Optional.empty();
        }
        return createdTickets.stream()
                .filter(t -> t.ticketId().equalsIgnoreCase(ticketId.trim()))
                .findFirst();
    }

    public Optional<IncidentTicket> updateTicketStatus(String ticketId, String status) {
        if (ticketId == null || ticketId.isBlank() || status == null || status.isBlank()) {
            return Optional.empty();
        }
        String normalizedStatus = status.trim().toUpperCase();
        for (IncidentTicket current : createdTickets) {
            if (current.ticketId().equalsIgnoreCase(ticketId.trim())) {
                IncidentTicket updated = new IncidentTicket(
                        current.ticketId(),
                        current.title(),
                        current.severity(),
                        current.suspectedService(),
                        current.rootCauseSummary(),
                        normalizedStatus
                );
                createdTickets.remove(current);
                createdTickets.addLast(updated);
                return Optional.of(updated);
            }
        }
        return Optional.empty();
    }
}