package com.kirti.jobsearch.network;

import com.kirti.jobsearch.network.NetworkDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class NetworkController {

    private final NetworkService service;

    public NetworkController(NetworkService service) {
        this.service = service;
    }

    // ---- contacts ----

    @GetMapping("/contacts")
    public List<ContactView> listContacts() {
        return service.listContacts();
    }

    @PostMapping("/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    public ContactView createContact(@Valid @RequestBody ContactRequest req) {
        return service.createContact(req);
    }

    @PutMapping("/contacts/{id}")
    public ContactView updateContact(@PathVariable Long id, @Valid @RequestBody ContactRequest req) {
        return service.updateContact(id, req);
    }

    @DeleteMapping("/contacts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteContact(@PathVariable Long id) {
        service.deleteContact(id);
    }

    // ---- templates ----

    @GetMapping("/templates")
    public List<TemplateView> listTemplates() {
        return service.listTemplates();
    }

    @PostMapping("/templates")
    @ResponseStatus(HttpStatus.CREATED)
    public TemplateView createTemplate(@Valid @RequestBody TemplateRequest req) {
        return service.createTemplate(req);
    }

    @PutMapping("/templates/{id}")
    public TemplateView updateTemplate(@PathVariable Long id, @Valid @RequestBody TemplateRequest req) {
        return service.updateTemplate(id, req);
    }

    @DeleteMapping("/templates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTemplate(@PathVariable Long id) {
        service.deleteTemplate(id);
    }

    // ---- outreach ----

    @GetMapping("/outreach")
    public List<OutreachView> listOutreach() {
        return service.listOutreach();
    }

    @PostMapping("/outreach")
    @ResponseStatus(HttpStatus.CREATED)
    public OutreachView logOutreach(@Valid @RequestBody OutreachRequest req) {
        return service.logOutreach(req);
    }

    @PostMapping("/outreach/{id}/reply")
    public OutreachView markReplied(@PathVariable Long id) {
        return service.markReplied(id);
    }

    @DeleteMapping("/outreach/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOutreach(@PathVariable Long id) {
        service.deleteOutreach(id);
    }

    @GetMapping("/outreach/metrics")
    public OutreachMetrics metrics() {
        return service.metrics();
    }
}
