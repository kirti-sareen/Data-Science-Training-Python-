package com.kirti.jobsearch.resume;

import com.kirti.jobsearch.resume.ResumeDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ResumeController {

    private final ResumeService service;

    public ResumeController(ResumeService service) {
        this.service = service;
    }

    // ---- base resumes ----

    @GetMapping("/resumes")
    public List<ResumeView> listResumes() {
        return service.listResumes();
    }

    @PostMapping("/resumes")
    @ResponseStatus(HttpStatus.CREATED)
    public ResumeView createResume(@Valid @RequestBody ResumeRequest req) {
        return service.createResume(req);
    }

    @PutMapping("/resumes/{id}")
    public ResumeView updateResume(@PathVariable Long id, @Valid @RequestBody ResumeRequest req) {
        return service.updateResume(id, req);
    }

    @DeleteMapping("/resumes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteResume(@PathVariable Long id) {
        service.deleteResume(id);
    }

    // ---- tailoring ----

    @GetMapping("/tailoring")
    public List<SessionView> listSessions(@RequestParam(required = false) Long applicationId) {
        return service.listSessions(applicationId);
    }

    @GetMapping("/tailoring/{id}")
    public SessionView getSession(@PathVariable Long id) {
        return service.getSession(id);
    }

    @PostMapping("/tailoring")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionView createSession(@Valid @RequestBody TailoringRequest req) {
        return service.createSession(req);
    }

    @PostMapping("/tailoring/{id}/suggestions/{suggestionId}/accept")
    public SessionView accept(@PathVariable Long id, @PathVariable Long suggestionId) {
        return service.decide(id, suggestionId, Suggestion.Status.ACCEPTED);
    }

    @PostMapping("/tailoring/{id}/suggestions/{suggestionId}/reject")
    public SessionView reject(@PathVariable Long id, @PathVariable Long suggestionId) {
        return service.decide(id, suggestionId, Suggestion.Status.REJECTED);
    }

    @GetMapping("/tailoring/{id}/preview")
    public PreviewView preview(@PathVariable Long id) {
        return service.preview(id);
    }

    @GetMapping("/tailoring/{id}/export.docx")
    public ResponseEntity<byte[]> export(@PathVariable Long id) {
        byte[] bytes = service.exportDocx(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + service.exportFilename(id) + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(bytes);
    }
}
