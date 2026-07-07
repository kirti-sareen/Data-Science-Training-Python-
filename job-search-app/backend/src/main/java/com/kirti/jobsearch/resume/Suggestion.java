package com.kirti.jobsearch.resume;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

/** A single proposed edit: original resume text vs suggested replacement. */
@Entity
@Table(name = "tailoring_suggestions")
public class Suggestion {

    public enum Status { PENDING, ACCEPTED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id")
    @JsonIgnore
    private TailoringSession session;

    private String section;

    @Column(nullable = false, length = 8000)
    private String originalText;

    @Column(nullable = false, length = 8000)
    private String suggestedText;

    @Column(length = 2000)
    private String rationale;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    public Suggestion() {
    }

    public Suggestion(TailoringSession session, String section, String originalText,
                      String suggestedText, String rationale) {
        this.session = session;
        this.section = section;
        this.originalText = originalText;
        this.suggestedText = suggestedText;
        this.rationale = rationale;
    }

    public Long getId() {
        return id;
    }

    public TailoringSession getSession() {
        return session;
    }

    public String getSection() {
        return section;
    }

    public String getOriginalText() {
        return originalText;
    }

    public String getSuggestedText() {
        return suggestedText;
    }

    public String getRationale() {
        return rationale;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
