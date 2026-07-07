package com.kirti.jobsearch.resume;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class ResumeDtos {

    private ResumeDtos() {
    }

    public record ResumeRequest(@NotBlank String name, @NotBlank String content) {
    }

    public record ResumeView(Long id, String name, String content, Instant createdAt, Instant updatedAt) {
        static ResumeView of(ResumeDocument r) {
            return new ResumeView(r.getId(), r.getName(), r.getContent(), r.getCreatedAt(), r.getUpdatedAt());
        }
    }

    public record TailoringRequest(@NotNull Long resumeId, Long applicationId, String jobDescription) {
    }

    public record SuggestionView(Long id, String section, String originalText, String suggestedText,
                                 String rationale, Suggestion.Status status) {
        static SuggestionView of(Suggestion s) {
            return new SuggestionView(s.getId(), s.getSection(), s.getOriginalText(),
                    s.getSuggestedText(), s.getRationale(), s.getStatus());
        }
    }

    public record SessionView(Long id, Long applicationId, String applicationLabel,
                              Long resumeId, String resumeName, String jobDescription,
                              TailoringSession.Engine engine, Instant createdAt,
                              List<SuggestionView> suggestions) {
        static SessionView of(TailoringSession s) {
            return new SessionView(s.getId(), s.getApplicationId(), s.getApplicationLabel(),
                    s.getResume().getId(), s.getResume().getName(), s.getJobDescription(),
                    s.getEngine(), s.getCreatedAt(),
                    s.getSuggestions().stream().map(SuggestionView::of).toList());
        }
    }

    public record PreviewView(Long sessionId, String content, long accepted, long rejected, long pending) {
    }
}
