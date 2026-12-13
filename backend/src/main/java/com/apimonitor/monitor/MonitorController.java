package com.apimonitor.monitor;

import com.apimonitor.auth.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/monitors")
public class MonitorController {

    private final MonitorService service;

    public MonitorController(MonitorService service) {
        this.service = service;
    }

    @GetMapping
    public List<MonitorResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.findAll(CurrentUser.id(jwt)).stream().map(MonitorResponse::from).toList();
    }

    @GetMapping("/{id}")
    public MonitorResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return MonitorResponse.from(service.findById(id, CurrentUser.id(jwt)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MonitorResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MonitorRequest request) {
        return MonitorResponse.from(service.create(CurrentUser.id(jwt), CurrentUser.isGuest(jwt), request));
    }

    @PutMapping("/{id}")
    public MonitorResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                  @Valid @RequestBody MonitorRequest request) {
        return MonitorResponse.from(
                service.update(CurrentUser.id(jwt), CurrentUser.isGuest(jwt), id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(CurrentUser.id(jwt), id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badUrl(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}