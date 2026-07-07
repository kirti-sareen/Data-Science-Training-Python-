package com.kirti.jobsearch.network;

import com.kirti.jobsearch.common.NotFoundException;
import com.kirti.jobsearch.config.DemoContext;
import com.kirti.jobsearch.network.NetworkDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@Transactional
public class NetworkService {

    private final ContactRepository contacts;
    private final OutreachTemplateRepository templates;
    private final OutreachRepository outreach;

    public NetworkService(ContactRepository contacts, OutreachTemplateRepository templates,
                          OutreachRepository outreach) {
        this.contacts = contacts;
        this.templates = templates;
        this.outreach = outreach;
    }

    // ---- contacts ----

    @Transactional(readOnly = true)
    public List<ContactView> listContacts() {
        List<Outreach> log = outreach.findByDemoOrderBySentAtDesc(DemoContext.isDemo());
        Map<Long, long[]> stats = new HashMap<>(); // contactId -> [sent, replied]
        for (Outreach o : log) {
            long[] s = stats.computeIfAbsent(o.getContact().getId(), k -> new long[2]);
            s[0]++;
            if (o.getRepliedAt() != null) {
                s[1]++;
            }
        }
        return contacts.findByDemoOrderByNameAsc(DemoContext.isDemo()).stream()
                .map(c -> {
                    long[] s = stats.getOrDefault(c.getId(), new long[2]);
                    return new ContactView(c.getId(), c.getName(), c.getCompany(), c.getRole(),
                            c.getEmail(), c.getLinkedinUrl(), c.getRelationship(), c.getNotes(),
                            c.getCreatedAt(), s[0], s[1]);
                })
                .toList();
    }

    public ContactView createContact(ContactRequest req) {
        Contact c = new Contact();
        c.setDemo(DemoContext.isDemo());
        applyContact(c, req);
        c = contacts.save(c);
        return new ContactView(c.getId(), c.getName(), c.getCompany(), c.getRole(), c.getEmail(),
                c.getLinkedinUrl(), c.getRelationship(), c.getNotes(), c.getCreatedAt(), 0, 0);
    }

    public ContactView updateContact(Long id, ContactRequest req) {
        Contact c = findContact(id);
        applyContact(c, req);
        c = contacts.save(c);
        return new ContactView(c.getId(), c.getName(), c.getCompany(), c.getRole(), c.getEmail(),
                c.getLinkedinUrl(), c.getRelationship(), c.getNotes(), c.getCreatedAt(), 0, 0);
    }

    public void deleteContact(Long id) {
        Contact c = findContact(id);
        outreach.deleteAll(outreach.findByContactId(c.getId()));
        contacts.delete(c);
    }

    private void applyContact(Contact c, ContactRequest req) {
        c.setName(req.name());
        c.setCompany(req.company());
        c.setRole(req.role());
        c.setEmail(req.email());
        c.setLinkedinUrl(req.linkedinUrl());
        c.setRelationship(req.relationship());
        c.setNotes(req.notes());
    }

    private Contact findContact(Long id) {
        return contacts.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Contact", id));
    }

    // ---- templates ----

    @Transactional(readOnly = true)
    public List<TemplateView> listTemplates() {
        return templates.findByDemoOrderByNameAsc(DemoContext.isDemo()).stream()
                .map(TemplateView::of).toList();
    }

    public TemplateView createTemplate(TemplateRequest req) {
        OutreachTemplate t = new OutreachTemplate();
        t.setDemo(DemoContext.isDemo());
        applyTemplate(t, req);
        return TemplateView.of(templates.save(t));
    }

    public TemplateView updateTemplate(Long id, TemplateRequest req) {
        OutreachTemplate t = findTemplate(id);
        applyTemplate(t, req);
        return TemplateView.of(templates.save(t));
    }

    public void deleteTemplate(Long id) {
        templates.delete(findTemplate(id));
    }

    private void applyTemplate(OutreachTemplate t, TemplateRequest req) {
        t.setName(req.name());
        if (req.channel() != null) {
            t.setChannel(req.channel());
        }
        t.setSubject(req.subject());
        t.setBody(req.body());
    }

    private OutreachTemplate findTemplate(Long id) {
        return templates.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Template", id));
    }

    // ---- outreach log ----

    @Transactional(readOnly = true)
    public List<OutreachView> listOutreach() {
        return outreach.findByDemoOrderBySentAtDesc(DemoContext.isDemo()).stream()
                .map(OutreachView::of).toList();
    }

    public OutreachView logOutreach(OutreachRequest req) {
        Outreach o = new Outreach();
        o.setDemo(DemoContext.isDemo());
        o.setContact(findContact(req.contactId()));
        if (req.templateId() != null) {
            OutreachTemplate t = findTemplate(req.templateId());
            o.setTemplateId(t.getId());
            o.setTemplateName(t.getName());
            o.setChannel(t.getChannel());
        }
        if (req.channel() != null) {
            o.setChannel(req.channel());
        }
        if (req.sentAt() != null) {
            o.setSentAt(req.sentAt());
        }
        o.setApplicationId(req.applicationId());
        o.setNotes(req.notes());
        return OutreachView.of(outreach.save(o));
    }

    public OutreachView markReplied(Long id) {
        Outreach o = outreach.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Outreach", id));
        if (o.getRepliedAt() == null) {
            o.setRepliedAt(Instant.now());
        }
        return OutreachView.of(outreach.save(o));
    }

    public void deleteOutreach(Long id) {
        Outreach o = outreach.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Outreach", id));
        outreach.delete(o);
    }

    // ---- metrics ----

    @Transactional(readOnly = true)
    public OutreachMetrics metrics() {
        List<Outreach> log = outreach.findByDemoOrderBySentAtDesc(DemoContext.isDemo());
        long sent = log.size();
        long replied = log.stream().filter(o -> o.getRepliedAt() != null).count();

        Map<String, long[]> byTemplate = new TreeMap<>();
        for (Outreach o : log) {
            String name = o.getTemplateName() != null ? o.getTemplateName() : "No template";
            long[] s = byTemplate.computeIfAbsent(name, k -> new long[2]);
            s[0]++;
            if (o.getRepliedAt() != null) {
                s[1]++;
            }
        }
        List<TemplateReplyRate> rates = byTemplate.entrySet().stream()
                .map(e -> new TemplateReplyRate(e.getKey(), e.getValue()[0], e.getValue()[1],
                        rate(e.getValue()[1], e.getValue()[0])))
                .sorted(Comparator.comparingDouble(TemplateReplyRate::replyRate).reversed())
                .toList();

        return new OutreachMetrics(sent, replied, rate(replied, sent), rates);
    }

    private static double rate(long numerator, long denominator) {
        if (denominator == 0) {
            return 0.0;
        }
        return Math.round((numerator * 1000.0) / denominator) / 10.0;
    }
}
