package com.kirti.jobsearch.interview;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;

/** One practice run of a question, with a self-rating and reflection. */
@Entity
@Table(name = "practice_logs")
public class PracticeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    @JsonIgnore
    private PrepQuestion question;

    @Column(nullable = false)
    private Instant practicedAt = Instant.now();

    /** Self-rating 1..5 after the run. */
    @Column(nullable = false)
    private int selfRating;

    @Column(length = 4000)
    private String reflection;

    public PracticeLog() {
    }

    public PracticeLog(PrepQuestion question, int selfRating, String reflection) {
        this.question = question;
        this.selfRating = selfRating;
        this.reflection = reflection;
    }

    public Long getId() {
        return id;
    }

    public PrepQuestion getQuestion() {
        return question;
    }

    public Instant getPracticedAt() {
        return practicedAt;
    }

    public void setPracticedAt(Instant practicedAt) {
        this.practicedAt = practicedAt;
    }

    public int getSelfRating() {
        return selfRating;
    }

    public String getReflection() {
        return reflection;
    }
}
