package com.pulseops.pulseops_mcp.server.controller;

import com.pulseops.pulseops_mcp.server.data.MockTelemetryStore;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.DeploymentRecord;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.LogEntry;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.ServiceHealth;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/telemetry")
public class TelemetryController {

    private final MockTelemetryStore store;

    public TelemetryController(MockTelemetryStore store) {
        this.store = store;
    }

    public record IngestLogRequest(
            String timestamp,
            String service,
            String level,
            String traceId,
            String message,
            ServiceHealth updatedHealth
    ) {}

    public record RecordDeploymentRequest(
            String deploymentId,
            String service,
            String version,
            String deployedAt,
            String deployedBy,
            List<String> configChanges,
            ServiceHealth updatedHealth
    ) {}

    @PostMapping("/logs")
    @ResponseStatus(HttpStatus.CREATED)
    public LogEntry ingestLog(@RequestBody IngestLogRequest request) {
        if (request.updatedHealth() != null) {
            store.updateHealth(request.updatedHealth());
        }
        return store.appendLog(
                request.timestamp(),
                request.service(),
                request.level(),
                request.traceId(),
                request.message()
        );
    }

    @PostMapping("/deployments")
    @ResponseStatus(HttpStatus.CREATED)
    public DeploymentRecord recordDeployment(@RequestBody RecordDeploymentRequest request) {
        if (request.updatedHealth() != null) {
            store.updateHealth(request.updatedHealth());
        }
        return store.addDeployment(
                request.deploymentId(),
                request.service(),
                request.version(),
                request.deployedAt(),
                request.deployedBy(),
                request.configChanges()
        );
    }
}