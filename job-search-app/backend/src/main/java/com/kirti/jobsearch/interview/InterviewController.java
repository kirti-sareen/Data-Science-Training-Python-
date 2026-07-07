package com.kirti.jobsearch.interview;

import com.kirti.jobsearch.interview.InterviewDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
public class InterviewController {

    private final InterviewService service;

    public InterviewController(InterviewService service) {
        this.service = service;
    }

    @GetMapping
    public List<QuestionView> list() {
        return service.list();
    }

    @GetMapping("/queue")
    public List<QuestionView> queue(@RequestParam(defaultValue = "5") int limit) {
        return service.queue(limit);
    }

    @GetMapping("/stats")
    public PrepStats stats() {
        return service.stats();
    }

    @GetMapping("/{id}")
    public QuestionView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionView create(@Valid @RequestBody QuestionRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public QuestionView update(@PathVariable Long id, @Valid @RequestBody QuestionRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/practice")
    public QuestionView practice(@PathVariable Long id, @Valid @RequestBody PracticeRequest req) {
        return service.practice(id, req);
    }
}
