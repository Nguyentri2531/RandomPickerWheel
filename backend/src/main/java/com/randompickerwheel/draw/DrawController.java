package com.randompickerwheel.draw;

import com.randompickerwheel.draw.DrawRequest.Player;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/draws")
class DrawController {
    private final DrawService service;

    DrawController(DrawService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    DrawResult create(@Valid @RequestBody DrawRequest request) {
        return service.create(request);
    }

    @GetMapping("/active-players")
    List<Player> activePlayers() {
        return service.activePlayers();
    }

    @GetMapping("/{id}")
    DrawResult find(@PathVariable UUID id) {
        return service.find(id);
    }

    @ExceptionHandler(DrawProblem.class)
    ProblemDetail handle(DrawProblem error) {
        HttpStatus status =
                switch (error.code()) {
                    case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
                    case NOT_FOUND -> HttpStatus.NOT_FOUND;
                };
        return ProblemDetail.forStatusAndDetail(status, error.getMessage());
    }
}
