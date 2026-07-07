package com.kirti.jobsearch.resume;

import com.kirti.jobsearch.common.NotFoundException;
import com.kirti.jobsearch.config.DemoContext;
import com.kirti.jobsearch.resume.ResumeDtos.*;
import com.kirti.jobsearch.tracker.JobApplication;
import com.kirti.jobsearch.tracker.TrackerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ResumeService {

    private final ResumeDocumentRepository resumes;
    private final TailoringSessionRepository sessions;
    private final TailoringEngine engine;
    private final TrackerService tracker;
    private final DocxExporter docxExporter;

    public ResumeService(ResumeDocumentRepository resumes, TailoringSessionRepository sessions,
                         TailoringEngine engine, TrackerService tracker, DocxExporter docxExporter) {
        this.resumes = resumes;
        this.sessions = sessions;
        this.engine = engine;
        this.tracker = tracker;
        this.docxExporter = docxExporter;
    }

    // ---- base resumes ----

    @Transactional(readOnly = true)
    public List<ResumeView> listResumes() {
        return resumes.findByDemoOrderByUpdatedAtDesc(DemoContext.isDemo()).stream()
                .map(ResumeView::of).toList();
    }

    public ResumeView createResume(ResumeRequest req) {
        ResumeDocument r = new ResumeDocument();
        r.setDemo(DemoContext.isDemo());
        r.setName(req.name());
        r.setContent(req.content());
        return ResumeView.of(resumes.save(r));
    }

    public ResumeView updateResume(Long id, ResumeRequest req) {
        ResumeDocument r = findResume(id);
        r.setName(req.name());
        r.setContent(req.content());
        return ResumeView.of(resumes.save(r));
    }

    public void deleteResume(Long id) {
        resumes.delete(findResume(id));
    }

    private ResumeDocument findResume(Long id) {
        return resumes.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Resume", id));
    }

    // ---- tailoring sessions ----

    @Transactional(readOnly = true)
    public List<SessionView> listSessions(Long applicationId) {
        boolean demo = DemoContext.isDemo();
        var list = applicationId == null
                ? sessions.findByDemoOrderByCreatedAtDesc(demo)
                : sessions.findByDemoAndApplicationIdOrderByCreatedAtDesc(demo, applicationId);
        return list.stream().map(SessionView::of).toList();
    }

    @Transactional(readOnly = true)
    public SessionView getSession(Long id) {
        return SessionView.of(findSession(id));
    }

    public SessionView createSession(TailoringRequest req) {
        ResumeDocument resume = findResume(req.resumeId());

        String jobDescription = req.jobDescription();
        String label = null;
        if (req.applicationId() != null) {
            JobApplication app = tracker.find(req.applicationId());
            label = app.getCompany() + " — " + app.getRole();
            if (jobDescription == null || jobDescription.isBlank()) {
                jobDescription = app.getJobDescription();
            }
        }
        if (jobDescription == null || jobDescription.isBlank()) {
            throw new IllegalArgumentException(
                    "A job description is required (paste one or pick an application that has one)");
        }

        TailoringSession session = new TailoringSession();
        session.setDemo(DemoContext.isDemo());
        session.setResume(resume);
        session.setApplicationId(req.applicationId());
        session.setApplicationLabel(label);
        session.setJobDescription(jobDescription);
        session.setEngine(engine.kind());

        for (TailoringEngine.Draft d : engine.tailor(resume.getContent(), jobDescription)) {
            session.getSuggestions().add(new Suggestion(session, d.section(),
                    d.originalText(), d.suggestedText(), d.rationale()));
        }
        return SessionView.of(sessions.save(session));
    }

    public SessionView decide(Long sessionId, Long suggestionId, Suggestion.Status decision) {
        if (decision != Suggestion.Status.ACCEPTED && decision != Suggestion.Status.REJECTED) {
            throw new IllegalArgumentException("Decision must be ACCEPTED or REJECTED");
        }
        TailoringSession session = findSession(sessionId);
        Suggestion suggestion = session.getSuggestions().stream()
                .filter(s -> s.getId().equals(suggestionId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Suggestion", suggestionId));
        suggestion.setStatus(decision);
        return SessionView.of(sessions.save(session));
    }

    @Transactional(readOnly = true)
    public PreviewView preview(Long sessionId) {
        TailoringSession session = findSession(sessionId);
        String content = tailoredContent(session);
        long accepted = count(session, Suggestion.Status.ACCEPTED);
        long rejected = count(session, Suggestion.Status.REJECTED);
        long pending = count(session, Suggestion.Status.PENDING);
        return new PreviewView(session.getId(), content, accepted, rejected, pending);
    }

    @Transactional(readOnly = true)
    public byte[] exportDocx(Long sessionId) {
        return docxExporter.export(tailoredContent(findSession(sessionId)));
    }

    @Transactional(readOnly = true)
    public String exportFilename(Long sessionId) {
        TailoringSession s = findSession(sessionId);
        String base = s.getApplicationLabel() != null ? s.getApplicationLabel() : s.getResume().getName();
        return base.replaceAll("[^A-Za-z0-9 _-]", "").trim().replace(' ', '_') + "_resume.docx";
    }

    /** Base resume content with all ACCEPTED suggestions applied (first occurrence each). */
    private String tailoredContent(TailoringSession session) {
        String content = session.getResume().getContent();
        for (Suggestion s : session.getSuggestions()) {
            if (s.getStatus() == Suggestion.Status.ACCEPTED) {
                int idx = content.indexOf(s.getOriginalText());
                if (idx >= 0) {
                    content = content.substring(0, idx)
                            + s.getSuggestedText()
                            + content.substring(idx + s.getOriginalText().length());
                }
            }
        }
        return content;
    }

    private long count(TailoringSession session, Suggestion.Status status) {
        return session.getSuggestions().stream().filter(s -> s.getStatus() == status).count();
    }

    private TailoringSession findSession(Long id) {
        return sessions.findByIdAndDemo(id, DemoContext.isDemo())
                .orElseThrow(() -> new NotFoundException("Tailoring session", id));
    }
}
