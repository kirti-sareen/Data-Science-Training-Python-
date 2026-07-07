package com.kirti.jobsearch.resume;

import java.util.List;

/**
 * Produces tailoring suggestions for a resume against a job description.
 * Two implementations: a live Anthropic-backed engine via Spring AI, and a
 * deterministic offline engine used when no API key is configured.
 */
public interface TailoringEngine {

    record Draft(String section, String originalText, String suggestedText, String rationale) {
    }

    List<Draft> tailor(String resumeContent, String jobDescription);

    TailoringSession.Engine kind();
}
