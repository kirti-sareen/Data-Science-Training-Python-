package com.kirti.jobsearch.interview;

import com.kirti.jobsearch.common.NotFoundException;
import com.kirti.jobsearch.config.DemoContext;
import com.kirti.jobsearch.interview.InterviewDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class InterviewService {

    private final PrepQuestionRepository questions;

    public InterviewService(PrepQuestionRepository questions) {
        this.questions = questions;
    }

    @Transactional(readOnly = true)
    public List<QuestionView> list() {
        return questions.findByDemoOrderByCreatedAtDesc(DemoContext.isDemo()).stream()
                .map(q -> QuestionView.of(q, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public QuestionView get(Long id) {
        return QuestionView.of(find(id), true);
    }

    /**
     * Practice queue: lowest confidence first (never-rated at the top), then
     * least recently practiced, so weak and stale answers surface first.
     */
    @Transactional(readOnly = true)
    public List<QuestionView> queue(int limit) {
        return questions.findByDemoOrderByCreatedAtDesc(DemoContext.isDemo()).stream()
                .sorted(Comparator
                        .comparingInt(PrepQuestion::getConfidence)
                        .thenComparing(PrepQuestion::getLastPracticedAt,
                                Comparator.nullsFirst(Comparator.naturalOrder())))
                .limit(limit)
                .map(q -> QuestionView.of(q, false))
                .toList();
    }

    public QuestionView create(QuestionRequest req) {
        PrepQuestion q = new PrepQuestion();
        q.setDemo(DemoContext.isDemo());
        apply(q, req);
        return QuestionView.of(questions.save(q), true);
    }

    public QuestionView update(Long id, QuestionRequest req) {
        PrepQuestion q = find(id);
        apply(q, req);
        return QuestionView.of(questions.save(q), true);
    }

    public void delete(Long id) {
        questions.delete(find(id));
    }

    public QuestionView practice(Long id, PracticeRequest req) {
        PrepQuestion q = find(id);
        q.getPracticeLogs().add(0, new PracticeLog(q, req.selfRating(), req.reflection()));
        q.setConfidence(req.selfRating());
        q.setTimesPracticed(q.getTimesPracticed() + 1);
        q.setLastPracticedAt(Instant.now());
        return QuestionView.of(questions.save(q), true);
    }

    @Transactional(readOnly = true)
    public PrepStats stats() {
        List<PrepQuestion> all = questions.findByDemoOrderByCreatedAtDesc(DemoContext.isDemo());
        long practiced = all.stream().filter(q -> q.getTimesPracticed() > 0).count();
        Double avgConfidence = all.stream()
                .filter(q -> q.getConfidence() > 0)
                .mapToInt(PrepQuestion::getConfidence)
                .average().stream().boxed().findFirst().orElse(null);
        if (avgConfidence != null) {
            avgConfidence = Math.round(avgConfidence * 10.0) / 10.0;
        }
        Instant weekAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        long recentSessions = all.stream()
                .flatMap(q -> q.getPracticeLogs().stream())
                .filter(l -> l.getPracticedAt().isAfter(weekAgo))
                .count();
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (PrepQuestion.Category c : PrepQuestion.Category.values()) {
            byCategory.put(c.name(), all.stream().filter(q -> q.getCategory() == c).count());
        }
        return new PrepStats(all.size(), practiced, all.size() - practiced,
                avgConfidence, recentSessions, byCategory);
    }

    private void apply(PrepQuestion q, QuestionRequest req) {
        if (req.category() != null) {
            q.setCategory(req.category());
        }
        q.setQuestion(req.question());
        q.setAnswerNotes(req.answerNotes());
        q.setApplicationId(req.applicationId());
        q.setTags(req.tags());
    }

    private PrepQuestion find(Long id) {
        return questions.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Question", id));
    }
}
