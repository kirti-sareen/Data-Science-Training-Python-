package com.kirti.jobsearch.tracker;

import com.kirti.jobsearch.common.NotFoundException;
import com.kirti.jobsearch.config.DemoContext;
import com.kirti.jobsearch.tracker.TrackerDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
@Transactional
public class TrackerService {

    private final JobApplicationRepository applications;

    public TrackerService(JobApplicationRepository applications) {
        this.applications = applications;
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> list() {
        return applications.findByDemoOrderByUpdatedAtDesc(DemoContext.isDemo()).stream()
                .map(a -> ApplicationView.of(a, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationView get(Long id) {
        return ApplicationView.of(find(id), true);
    }

    public JobApplication find(Long id) {
        return applications.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Application", id));
    }

    public ApplicationView create(ApplicationRequest req) {
        JobApplication app = new JobApplication();
        app.setDemo(DemoContext.isDemo());
        apply(app, req);
        Stage initial = req.stage() != null ? req.stage() : Stage.SAVED;
        app.setStage(initial);
        if (initial == Stage.APPLIED && app.getAppliedDate() == null) {
            app.setAppliedDate(LocalDate.now());
        }
        app.getStageEvents().add(new StageEvent(app, null, initial, "Created"));
        if (initial.isCallbackOrBeyond()) {
            app.setFirstCallbackAt(Instant.now());
        }
        return ApplicationView.of(applications.save(app), true);
    }

    public ApplicationView update(Long id, ApplicationRequest req) {
        JobApplication app = find(id);
        apply(app, req);
        if (req.stage() != null && req.stage() != app.getStage()) {
            recordStageChange(app, req.stage(), null);
        }
        return ApplicationView.of(applications.save(app), true);
    }

    public ApplicationView changeStage(Long id, StageChangeRequest req) {
        if (req.stage() == null) {
            throw new IllegalArgumentException("stage is required");
        }
        JobApplication app = find(id);
        recordStageChange(app, req.stage(), req.note());
        return ApplicationView.of(applications.save(app), true);
    }

    public void delete(Long id) {
        applications.delete(find(id));
    }

    private void apply(JobApplication app, ApplicationRequest req) {
        app.setCompany(req.company());
        app.setRole(req.role());
        app.setJobUrl(req.jobUrl());
        app.setLocation(req.location());
        app.setSalaryRange(req.salaryRange());
        app.setSource(req.source());
        if (req.appliedDate() != null) {
            app.setAppliedDate(req.appliedDate());
        }
        app.setNotes(req.notes());
        if (req.jobDescription() != null) {
            app.setJobDescription(req.jobDescription());
        }
    }

    private void recordStageChange(JobApplication app, Stage to, String note) {
        Stage from = app.getStage();
        if (from == to) {
            return;
        }
        app.getStageEvents().add(new StageEvent(app, from, to, note));
        app.setStage(to);
        if (to == Stage.APPLIED && app.getAppliedDate() == null) {
            app.setAppliedDate(LocalDate.now());
        }
        if (to.isCallbackOrBeyond() && app.getFirstCallbackAt() == null) {
            app.setFirstCallbackAt(Instant.now());
        }
    }

    @Transactional(readOnly = true)
    public CallbackMetrics metrics() {
        List<JobApplication> all = applications.findByDemoOrderByUpdatedAtDesc(DemoContext.isDemo());

        long total = all.size();
        // "Applied" = anything that actually went out the door (not just saved).
        List<JobApplication> applied = all.stream()
                .filter(a -> a.getStage() != Stage.SAVED || a.getAppliedDate() != null)
                .toList();
        List<JobApplication> callbacks = applied.stream()
                .filter(a -> a.getFirstCallbackAt() != null)
                .toList();

        Double avgDays = callbacks.stream()
                .filter(a -> a.getAppliedDate() != null)
                .mapToDouble(a -> {
                    Instant appliedAt = a.getAppliedDate().atStartOfDay(ZoneOffset.UTC).toInstant();
                    return Math.max(0, Duration.between(appliedAt, a.getFirstCallbackAt()).toHours() / 24.0);
                })
                .average().stream().boxed().findFirst().orElse(null);
        if (avgDays != null) {
            avgDays = Math.round(avgDays * 10.0) / 10.0;
        }

        Map<String, Long> funnel = new LinkedHashMap<>();
        for (Stage s : Stage.values()) {
            funnel.put(s.name(), all.stream().filter(a -> a.getStage() == s).count());
        }

        Map<String, List<JobApplication>> bySource = new TreeMap<>();
        for (JobApplication a : applied) {
            String source = (a.getSource() == null || a.getSource().isBlank()) ? "Unknown" : a.getSource();
            bySource.computeIfAbsent(source, k -> new ArrayList<>()).add(a);
        }
        List<SourceMetrics> sourceMetrics = bySource.entrySet().stream()
                .map(e -> {
                    long sApplied = e.getValue().size();
                    long sCallbacks = e.getValue().stream().filter(a -> a.getFirstCallbackAt() != null).count();
                    return new SourceMetrics(e.getKey(), sApplied, sCallbacks, rate(sCallbacks, sApplied));
                })
                .sorted(Comparator.comparingLong(SourceMetrics::applied).reversed())
                .toList();

        long active = all.stream()
                .filter(a -> !a.getStage().isTerminal() && a.getStage() != Stage.SAVED)
                .count();
        long offers = all.stream()
                .filter(a -> a.getStage() == Stage.OFFER || a.getStage() == Stage.ACCEPTED)
                .count();
        long rejections = all.stream()
                .filter(a -> a.getStage() == Stage.REJECTED || a.getStage() == Stage.GHOSTED)
                .count();

        return new CallbackMetrics(total, applied.size(), callbacks.size(),
                rate(callbacks.size(), applied.size()), avgDays, active, offers, rejections,
                funnel, sourceMetrics);
    }

    private static double rate(long numerator, long denominator) {
        if (denominator == 0) {
            return 0.0;
        }
        return Math.round((numerator * 1000.0) / denominator) / 10.0;
    }
}
