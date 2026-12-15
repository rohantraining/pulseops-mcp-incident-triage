package com.pulseops.pulseops_mcp.server.tool;

import com.pulseops.pulseops_mcp.server.data.MockTelemetryStore;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.DeploymentRecord;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.IncidentTicket;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.LogEntry;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.ServiceHealth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class IncidentMcpTools {

    private static final Logger log = LoggerFactory.getLogger(IncidentMcpTools.class);

    private final MockTelemetryStore store;

    public IncidentMcpTools(MockTelemetryStore store) {
        this.store = store;
    }

    @McpTool(
            name = "searchLogs",
            description = "Search application logs for a microservice starting from a given HH:mm timestamp (e.g. '10:00'). Use this to inspect error stack traces and timeouts."
    )
    public List<LogEntry> searchLogs(
            @McpToolParam(description = "Service name such as payment-gateway-service, fraud-check-service, or ledger-service") String service,
            @McpToolParam(description = "Start time in HH:mm 24-hour format, e.g., 10:00") String fromTime
    ) {
        List<LogEntry> matches = store.findLogs(service, fromTime);
        log.info("[MCP Tool: searchLogs] service={}, fromTime={} -> {} entries", service, fromTime, matches.size());
        return matches;
    }

    @McpTool(
            name = "getServiceHealth",
            description = "Fetch current health status, error rate percentage, p99 latency, and resource bottlenecks for a microservice."
    )
    public ServiceHealth getServiceHealth(
            @McpToolParam(description = "Exact microservice name, e.g., payment-gateway-service") String service
    ) {
        ServiceHealth health = store.findHealth(service);
        log.info("[MCP Tool: getServiceHealth] service={} -> status={}, errorRate={}%",
                service, health.status(), health.errorRatePct());
        return health;
    }

    @McpTool(
            name = "getRecentDeployments",
            description = "Retrieve recent deployments and configuration diffs for a microservice to check if a release caused an incident."
    )
    public List<DeploymentRecord> getRecentDeployments(
            @McpToolParam(description = "Microservice name, or empty string to list all recent deployments") String service
    ) {
        List<DeploymentRecord> records = store.findDeployments(service);
        log.info("[MCP Tool: getRecentDeployments] service={} -> {} deployments", service, records.size());
        return records;
    }

    @McpTool(
            name = "createIncidentTicket",
            description = "Create an official incident ticket in the tracking system. Only invoke this tool after the human operator has explicitly confirmed and approved ticket creation."
    )
    public IncidentTicket createIncidentTicket(
            @McpToolParam(description = "Short incident title") String title,
            @McpToolParam(description = "Severity level: P1, P2, or P3") String severity,
            @McpToolParam(description = "Primary impacted microservice") String suspectedService,
            @McpToolParam(description = "Concise root-cause summary backed by logs and deployment evidence") String rootCauseSummary
    ) {
        IncidentTicket ticket = store.saveTicket(title, severity, suspectedService, rootCauseSummary);
        log.info("[MCP Tool: createIncidentTicket] created ticketId={}, severity={}, service={}",
                ticket.ticketId(), ticket.severity(), ticket.suspectedService());
        return ticket;
    }
}