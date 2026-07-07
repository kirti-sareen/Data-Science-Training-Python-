package com.kirti.jobsearch.tracker;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "stage_events")
public class StageEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    @JsonIgnore
    private JobApplication application;

    @Enumerated(EnumType.STRING)
    private Stage fromStage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Stage toStage;

    @Column(nullable = false)
    private Instant occurredAt = Instant.now();

    @Column(length = 2000)
    private String note;

    public StageEvent() {
    }

    public StageEvent(JobApplication application, Stage fromStage, Stage toStage, String note) {
        this.application = application;
        this.fromStage = fromStage;
        this.toStage = toStage;
        this.note = note;
    }

    public Long getId() {
        return id;
    }

    public JobApplication getApplication() {
        return application;
    }

    public Stage getFromStage() {
        return fromStage;
    }

    public Stage getToStage() {
        return toStage;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
