package com.kirti.jobsearch.tracker;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class TrackerDtos {

    private TrackerDtos() {
    }

    public record ApplicationRequest(
            @NotBlank String company,
            @NotBlank String role,
            String jobUrl,
            String location,
            String salaryRange,
            String source,
            Stage stage,
            LocalDate appliedDate,
            String notes,
            String jobDescription) {
    }

    public record StageChangeRequest(Stage stage, String note) {
    }

    public record StageEventView(Long id, Stage fromStage, Stage toStage, Instant occurredAt, String note) {
        static StageEventView of(StageEvent e) {
            return new StageEventView(e.getId(), e.getFromStage(), e.getToStage(), e.getOccurredAt(), e.getNote());
        }
    }

    public record ApplicationView(
            Long id, String company, String role, String jobUrl, String location,
            String salaryRange, String source, Stage stage, LocalDate appliedDate,
            Instant firstCallbackAt, String notes, String jobDescription,
            Instant createdAt, Instant updatedAt, List<StageEventView> stageEvents) {

        static ApplicationView of(JobApplication a, boolean includeEvents) {
            return new ApplicationView(a.getId(), a.getCompany(), a.getRole(), a.getJobUrl(),
                    a.getLocation(), a.getSalaryRange(), a.getSource(), a.getStage(), a.getAppliedDate(),
                    a.getFirstCallbackAt(), a.getNotes(), a.getJobDescription(),
                    a.getCreatedAt(), a.getUpdatedAt(),
                    includeEvents ? a.getStageEvents().stream().map(StageEventView::of).toList() : List.of());
        }
    }

    public record SourceMetrics(String source, long applied, long callbacks, double callbackRate) {
    }

    public record CallbackMetrics(
            long totalApplications,
            long applied,
            long callbacks,
            double callbackRate,
            Double avgDaysToCallback,
            long activePipeline,
            long offers,
            long rejections,
            Map<String, Long> funnel,
            List<SourceMetrics> bySource) {
    }
}
