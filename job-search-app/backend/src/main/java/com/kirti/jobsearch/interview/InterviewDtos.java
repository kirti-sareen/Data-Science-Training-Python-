package com.kirti.jobsearch.interview;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class InterviewDtos {

    private InterviewDtos() {
    }

    public record QuestionRequest(PrepQuestion.Category category, @NotBlank String question,
                                  String answerNotes, Long applicationId, String tags) {
    }

    public record PracticeRequest(@Min(1) @Max(5) int selfRating, String reflection) {
    }

    public record PracticeLogView(Long id, Instant practicedAt, int selfRating, String reflection) {
        static PracticeLogView of(PracticeLog l) {
            return new PracticeLogView(l.getId(), l.getPracticedAt(), l.getSelfRating(), l.getReflection());
        }
    }

    public record QuestionView(Long id, PrepQuestion.Category category, String question,
                               String answerNotes, Long applicationId, String tags,
                               int confidence, int timesPracticed, Instant lastPracticedAt,
                               Instant createdAt, List<PracticeLogView> practiceLogs) {
        static QuestionView of(PrepQuestion q, boolean includeLogs) {
            return new QuestionView(q.getId(), q.getCategory(), q.getQuestion(), q.getAnswerNotes(),
                    q.getApplicationId(), q.getTags(), q.getConfidence(), q.getTimesPracticed(),
                    q.getLastPracticedAt(), q.getCreatedAt(),
                    includeLogs ? q.getPracticeLogs().stream().map(PracticeLogView::of).toList() : List.of());
        }
    }

    public record PrepStats(long totalQuestions, long practiced, long neverPracticed,
                            Double avgConfidence, long sessionsLast7Days,
                            Map<String, Long> byCategory) {
    }
}
