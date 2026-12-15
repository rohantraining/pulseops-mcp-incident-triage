package com.pulseops.pulseops_mcp.server.controller;

import com.pulseops.pulseops_mcp.server.data.MockTelemetryStore;
import com.pulseops.pulseops_mcp.server.model.TelemetryModels.IncidentTicket;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final MockTelemetryStore store;

    public TicketController(MockTelemetryStore store) {
        this.store = store;
    }

    public record UpdateStatusRequest(String status) {}

    @GetMapping
    public List<IncidentTicket> listTickets() {
        return store.getAllTickets();
    }

    @GetMapping("/{ticketId}")
    public IncidentTicket getTicket(@PathVariable String ticketId) {
        return store.findTicketById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found: " + ticketId));
    }

    @PatchMapping("/{ticketId}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable String ticketId,
            @RequestBody UpdateStatusRequest request
    ) {
        if (request == null || request.status() == null || request.status().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Field 'status' is required"));
        }
        return store.updateTicketStatus(ticketId, request.status())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Ticket not found: " + ticketId)));
    }
}