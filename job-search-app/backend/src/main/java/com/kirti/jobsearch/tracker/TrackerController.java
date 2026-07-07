package com.kirti.jobsearch.tracker;

import com.kirti.jobsearch.tracker.TrackerDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class TrackerController {

    private final TrackerService service;

    public TrackerController(TrackerService service) {
        this.service = service;
    }

    @GetMapping
    public List<ApplicationView> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public ApplicationView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationView create(@Valid @RequestBody ApplicationRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public ApplicationView update(@PathVariable Long id, @Valid @RequestBody ApplicationRequest req) {
        return service.update(id, req);
    }

    @PostMapping("/{id}/stage")
    public ApplicationView changeStage(@PathVariable Long id, @RequestBody StageChangeRequest req) {
        return service.changeStage(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/metrics")
    public CallbackMetrics metrics() {
        return service.metrics();
    }
}
