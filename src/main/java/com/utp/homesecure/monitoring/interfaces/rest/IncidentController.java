package com.utp.homesecure.monitoring.interfaces.rest;

import com.utp.homesecure.monitoring.application.services.SecurityOperationsService;
import com.utp.homesecure.security.application.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final SecurityOperationsService operations;
    private final CurrentUser current;

    public IncidentController(SecurityOperationsService operations, CurrentUser current) {
        this.operations = operations;
        this.current = current;
    }

    @PostMapping("/{id}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@PathVariable Long id) {
        operations.confirmIncident(current.requireController(), id);
    }

    @PostMapping("/{id}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(@PathVariable Long id) {
        operations.closeIncident(current.requireController(), id);
    }
}
