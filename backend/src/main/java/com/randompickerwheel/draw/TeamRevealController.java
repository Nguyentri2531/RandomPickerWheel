package com.randompickerwheel.draw;

import com.randompickerwheel.draw.DrawRequest.Rank;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/reveals")
class TeamRevealController {
    private final TeamRevealService service;

    TeamRevealController(TeamRevealService service) {
        this.service = service;
    }

    @PostMapping
    TeamRevealService.Start start(@Valid @RequestBody StartRequest request) {
        return service.start(request.pin());
    }

    @PostMapping("/{id}/next")
    TeamRevealService.Selection next(@PathVariable UUID id, @Valid @RequestBody NextRequest request) {
        return service.next(id, request.rank());
    }

    @PostMapping("/{id}/confirm")
    TeamRevealService.Progress confirm(@PathVariable UUID id, @Valid @RequestBody ConfirmRequest request) {
        return service.confirm(id, request.name(), request.selectionId());
    }

    @PostMapping("/{id}/cancel")
    TeamRevealService.Progress cancel(@PathVariable UUID id, @Valid @RequestBody CancelRequest request) {
        return service.cancel(id, request.selectionId());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail handle(ResponseStatusException error) {
        return error.getBody();
    }

    record StartRequest(
            @NotBlank @Pattern(regexp = "[0-9]{4}") String pin) {}

    record NextRequest(@NotNull Rank rank) {}

    record ConfirmRequest(@NotBlank @Size(max = 80) String name, UUID selectionId) {}

    record CancelRequest(@NotNull UUID selectionId) {}
}
