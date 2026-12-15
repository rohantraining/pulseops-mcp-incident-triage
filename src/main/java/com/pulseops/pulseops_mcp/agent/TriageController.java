package com.pulseops.pulseops_mcp.agent;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class TriageController {

    private static final Pattern TICKET_ID_PATTERN = Pattern.compile("\\b(INC-[A-Z0-9]{6})\\b");
    private static final Pattern SERVICE_PATTERN = Pattern.compile(
            "\\b(payment-gateway-service|fraud-check-service|ledger-service)\\b",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SEVERITY_PATTERN = Pattern.compile("\\b(P[1-3])\\b");

    private final IncidentTriageService triageService;

    public TriageController(IncidentTriageService triageService) {
        this.triageService = triageService;
    }

    public record TriageRequest(String prompt) {}

    public record TriageResponse(
            String requestId,
            long durationMs,
            String suspectedService,
            String severity,
            boolean ticketCreated,
            String ticketId,
            String response
    ) {}

    @PostMapping("/triage")
    public ResponseEntity<?> triage(@RequestBody TriageRequest request) {
        if (request == null || request.prompt() == null || request.prompt().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Field 'prompt' must not be blank"));
        }

        IncidentTriageService.TriageResult result = triageService.ask(request.prompt());
        String text = result.response() == null ? "" : result.response();

        String ticketId = extractFirst(TICKET_ID_PATTERN, text);
        boolean ticketCreated = ticketId != null;
        String suspectedService = extractFirst(SERVICE_PATTERN, text);
        String severity = extractFirst(SEVERITY_PATTERN, text);

        return ResponseEntity.ok(new TriageResponse(
                result.requestId(),
                result.durationMs(),
                suspectedService != null ? suspectedService.toLowerCase() : "unknown",
                severity != null ? severity : "UNKNOWN",
                ticketCreated,
                ticketId,
                text
        ));
    }

    private String extractFirst(Pattern pattern, String input) {
        Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group(1) : null;
    }
}