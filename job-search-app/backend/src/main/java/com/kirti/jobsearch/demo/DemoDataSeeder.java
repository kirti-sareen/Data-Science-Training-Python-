package com.kirti.jobsearch.demo;

import com.kirti.jobsearch.interview.PracticeLog;
import com.kirti.jobsearch.interview.PrepQuestion;
import com.kirti.jobsearch.interview.PrepQuestionRepository;
import com.kirti.jobsearch.network.*;
import com.kirti.jobsearch.resume.*;
import com.kirti.jobsearch.tracker.JobApplication;
import com.kirti.jobsearch.tracker.JobApplicationRepository;
import com.kirti.jobsearch.tracker.Stage;
import com.kirti.jobsearch.tracker.StageEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Seeds the Demo Mode dataset (rows with demo = true) once, so the app can be
 * shown in interviews with a realistic, healthy-looking pipeline. Real user
 * data (demo = false) is untouched.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final boolean enabled;
    private final JobApplicationRepository applications;
    private final ResumeDocumentRepository resumes;
    private final TailoringSessionRepository sessions;
    private final OfflineTailoringEngine offlineEngine;
    private final ContactRepository contacts;
    private final OutreachTemplateRepository templates;
    private final OutreachRepository outreach;
    private final PrepQuestionRepository questions;

    public DemoDataSeeder(@Value("${app.demo.seed:true}") boolean enabled,
                          JobApplicationRepository applications, ResumeDocumentRepository resumes,
                          TailoringSessionRepository sessions, OfflineTailoringEngine offlineEngine,
                          ContactRepository contacts, OutreachTemplateRepository templates,
                          OutreachRepository outreach, PrepQuestionRepository questions) {
        this.enabled = enabled;
        this.applications = applications;
        this.resumes = resumes;
        this.sessions = sessions;
        this.offlineEngine = offlineEngine;
        this.contacts = contacts;
        this.templates = templates;
        this.outreach = outreach;
        this.questions = questions;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!enabled || applications.countByDemo(true) > 0) {
            return;
        }
        log.info("Seeding Demo Mode dataset...");
        seedApplications();
        seedResumeAndSession();
        seedNetwork();
        seedQuestions();
        log.info("Demo Mode dataset ready.");
    }

    // ---- tracker ----

    private JobApplication app(String company, String role, String source, String location,
                               Stage current, int appliedDaysAgo, Stage... path) {
        JobApplication a = new JobApplication();
        a.setDemo(true);
        a.setCompany(company);
        a.setRole(role);
        a.setSource(source);
        a.setLocation(location);
        a.setStage(current);
        if (appliedDaysAgo >= 0) {
            a.setAppliedDate(LocalDate.now().minusDays(appliedDaysAgo));
        }
        Stage prev = null;
        int steps = path.length;
        for (int i = 0; i < steps; i++) {
            StageEvent e = new StageEvent(a, prev, path[i], i == 0 ? "Created" : null);
            long daysAgo = Math.max(0, appliedDaysAgo - (long) i * Math.max(1, appliedDaysAgo / Math.max(1, steps)));
            e.setOccurredAt(Instant.now().minus(daysAgo, ChronoUnit.DAYS));
            a.getStageEvents().add(e);
            if (path[i].isCallbackOrBeyond() && a.getFirstCallbackAt() == null) {
                a.setFirstCallbackAt(e.getOccurredAt());
            }
            prev = path[i];
        }
        return a;
    }

    private void seedApplications() {
        applications.saveAll(List.of(
                app("Nimbus Analytics", "Senior Data Scientist", "LinkedIn", "Remote",
                        Stage.OFFER, 42, Stage.APPLIED, Stage.CALLBACK, Stage.PHONE_SCREEN,
                        Stage.TECHNICAL, Stage.ONSITE, Stage.OFFER),
                app("Vertex Labs", "Machine Learning Engineer", "Referral", "New York, NY",
                        Stage.ONSITE, 28, Stage.APPLIED, Stage.CALLBACK, Stage.PHONE_SCREEN,
                        Stage.TECHNICAL, Stage.ONSITE),
                app("BlueRiver Fintech", "Data Scientist", "Referral", "Boston, MA",
                        Stage.TECHNICAL, 21, Stage.APPLIED, Stage.CALLBACK, Stage.PHONE_SCREEN, Stage.TECHNICAL),
                app("Orbit Health", "Senior ML Engineer", "Company site", "Remote",
                        Stage.PHONE_SCREEN, 14, Stage.APPLIED, Stage.CALLBACK, Stage.PHONE_SCREEN),
                app("Cascade Cloud", "Data Science Lead", "Recruiter", "Seattle, WA",
                        Stage.CALLBACK, 10, Stage.APPLIED, Stage.CALLBACK),
                app("Helios Retail", "Data Scientist", "LinkedIn", "Chicago, IL",
                        Stage.APPLIED, 7, Stage.APPLIED),
                app("Quanta Systems", "Applied Scientist", "Company site", "Austin, TX",
                        Stage.APPLIED, 4, Stage.APPLIED),
                app("Northstar AI", "ML Platform Engineer", "Job board", "Remote",
                        Stage.REJECTED, 35, Stage.APPLIED, Stage.CALLBACK, Stage.PHONE_SCREEN, Stage.REJECTED),
                app("Pinewood Media", "Data Analyst", "Job board", "Los Angeles, CA",
                        Stage.GHOSTED, 30, Stage.APPLIED, Stage.GHOSTED),
                app("Summit Robotics", "Research Engineer", "LinkedIn", "Pittsburgh, PA",
                        Stage.SAVED, -1, Stage.SAVED)));
    }

    // ---- resume + tailoring session ----

    private static final String DEMO_RESUME = """
            Kirti Sareen
            Data Scientist · kirti@example.com · linkedin.com/in/example

            SUMMARY
            Data scientist with 6 years of experience building machine learning models and analytics pipelines that drive product and business decisions.

            SKILLS
            Python, SQL, scikit-learn, pandas, TensorFlow, Spark, Tableau

            EXPERIENCE
            Senior Data Scientist — Acme Corp (2021-present)
            - Built churn prediction models improving retention campaigns by 18%
            - Led A/B testing framework used across 4 product teams
            - Deployed real-time scoring service handling 2M requests/day

            Data Scientist — Beta Inc (2018-2021)
            - Developed demand forecasting models reducing stockouts by 12%
            - Automated reporting pipelines saving 20 hours/week

            EDUCATION
            M.S. Statistics
            """;

    private static final String DEMO_JD = """
            Senior Data Scientist — Nimbus Analytics
            We are looking for a senior data scientist to build forecasting and experimentation
            systems at scale. You will design machine learning pipelines on AWS, productionize
            models with MLOps best practices, partner with engineering on Kubernetes deployments,
            and communicate insights to executives. Experience with Python, SQL, Spark, Airflow
            and dashboarding required. Bonus: LLM applications and recommendation systems.
            """;

    private void seedResumeAndSession() {
        ResumeDocument resume = new ResumeDocument();
        resume.setDemo(true);
        resume.setName("Base resume — Data Science");
        resume.setContent(DEMO_RESUME);
        resume = resumes.save(resume);

        TailoringSession session = new TailoringSession();
        session.setDemo(true);
        session.setResume(resume);
        session.setApplicationLabel("Nimbus Analytics — Senior Data Scientist");
        session.setJobDescription(DEMO_JD);
        session.setEngine(TailoringSession.Engine.OFFLINE);
        List<TailoringEngine.Draft> drafts = offlineEngine.tailor(DEMO_RESUME, DEMO_JD);
        for (TailoringEngine.Draft d : drafts) {
            session.getSuggestions().add(new Suggestion(session, d.section(),
                    d.originalText(), d.suggestedText(), d.rationale()));
        }
        if (!session.getSuggestions().isEmpty()) {
            session.getSuggestions().get(0).setStatus(Suggestion.Status.ACCEPTED);
        }
        sessions.save(session);
    }

    // ---- network ----

    private Contact contact(String name, String company, String role, String relationship, String email) {
        Contact c = new Contact();
        c.setDemo(true);
        c.setName(name);
        c.setCompany(company);
        c.setRole(role);
        c.setRelationship(relationship);
        c.setEmail(email);
        return c;
    }

    private OutreachTemplate template(String name, OutreachTemplate.Channel channel, String subject, String body) {
        OutreachTemplate t = new OutreachTemplate();
        t.setDemo(true);
        t.setName(name);
        t.setChannel(channel);
        t.setSubject(subject);
        t.setBody(body);
        return t;
    }

    private Outreach send(Contact c, OutreachTemplate t, int daysAgo, Integer repliedDaysAgo) {
        Outreach o = new Outreach();
        o.setDemo(true);
        o.setContact(c);
        if (t != null) {
            o.setTemplateId(t.getId());
            o.setTemplateName(t.getName());
            o.setChannel(t.getChannel());
        }
        o.setSentAt(Instant.now().minus(daysAgo, ChronoUnit.DAYS));
        if (repliedDaysAgo != null) {
            o.setRepliedAt(Instant.now().minus(repliedDaysAgo, ChronoUnit.DAYS));
        }
        return o;
    }

    private void seedNetwork() {
        Contact maya = contacts.save(contact("Maya Chen", "Nimbus Analytics", "Engineering Manager",
                "Hiring manager", "maya@example.com"));
        Contact dev = contacts.save(contact("Dev Patel", "Vertex Labs", "Senior Recruiter",
                "Recruiter", "dev@example.com"));
        Contact sara = contacts.save(contact("Sara Kim", "BlueRiver Fintech", "Data Science Lead",
                "Alum", "sara@example.com"));
        Contact leo = contacts.save(contact("Leo Alvarez", "Cascade Cloud", "Staff Engineer",
                "Referral", "leo@example.com"));

        OutreachTemplate warmIntro = templates.save(template("Warm intro follow-up",
                OutreachTemplate.Channel.EMAIL, "Great connecting, {{name}}",
                "Hi {{name}},\n\nThanks again for the intro chat. I've applied to the {{role}} opening at {{company}} and would love any guidance on the process.\n\nBest,\nKirti"));
        OutreachTemplate coldPing = templates.save(template("Cold recruiter ping",
                OutreachTemplate.Channel.LINKEDIN, null,
                "Hi {{name}} — I recently applied for a data science role at {{company}}. My background in ML pipelines and experimentation looks like a strong match; happy to share more if useful!"));
        OutreachTemplate nudge = templates.save(template("Post-application nudge",
                OutreachTemplate.Channel.EMAIL, "Following up on my application",
                "Hi {{name}},\n\nI applied last week and wanted to reiterate my interest. Would you be open to a quick chat?\n\nThanks,\nKirti"));

        outreach.saveAll(List.of(
                send(maya, warmIntro, 25, 23),
                send(sara, warmIntro, 18, 17),
                send(dev, coldPing, 15, null),
                send(leo, coldPing, 12, 10),
                send(dev, nudge, 8, 6),
                send(leo, nudge, 3, null)));
    }

    // ---- interview prep ----

    private PrepQuestion question(PrepQuestion.Category cat, String q, String notes, String tags,
                                  int confidence, int practiced, Integer lastDaysAgo, String reflection) {
        PrepQuestion p = new PrepQuestion();
        p.setDemo(true);
        p.setCategory(cat);
        p.setQuestion(q);
        p.setAnswerNotes(notes);
        p.setTags(tags);
        p.setConfidence(confidence);
        p.setTimesPracticed(practiced);
        if (lastDaysAgo != null) {
            p.setLastPracticedAt(Instant.now().minus(lastDaysAgo, ChronoUnit.DAYS));
            if (reflection != null && confidence > 0) {
                PracticeLog logEntry = new PracticeLog(p, confidence, reflection);
                logEntry.setPracticedAt(p.getLastPracticedAt());
                p.getPracticeLogs().add(logEntry);
            }
        }
        return p;
    }

    private void seedQuestions() {
        questions.saveAll(List.of(
                question(PrepQuestion.Category.BEHAVIORAL,
                        "Tell me about a time you disagreed with a stakeholder.",
                        "S: PM wanted to ship model with 60% precision. T: protect user trust. "
                                + "A: proposed threshold experiment, presented cost of false positives. "
                                + "R: shipped at 80% precision, complaint rate flat.",
                        "conflict, stakeholders", 4, 3, 2,
                        "Good structure; tighten the result with the exact metric."),
                question(PrepQuestion.Category.BEHAVIORAL,
                        "Describe a project that failed and what you learned.",
                        "S: recommendation revamp underperformed. A: post-mortem, offline metrics "
                                + "didn't match online behavior. R: built online eval harness first now.",
                        "failure, learning", 2, 1, 9,
                        "Rambled on the setup — get to the lesson faster."),
                question(PrepQuestion.Category.TECHNICAL,
                        "How do you handle class imbalance in a churn model?",
                        "Resampling vs class weights, threshold tuning on PR curve, business-cost-based "
                                + "cutoff, calibration check after resampling.",
                        "ml, classification", 5, 2, 5,
                        "Solid. Add a note on monitoring drift post-launch."),
                question(PrepQuestion.Category.TECHNICAL,
                        "Explain the bias-variance tradeoff with a concrete example.",
                        "Underfit linear model vs overfit deep tree on churn data; learning curves; "
                                + "regularization and ensembling as levers.",
                        "ml, fundamentals", 3, 1, 12, null),
                question(PrepQuestion.Category.SYSTEM_DESIGN,
                        "Design a real-time feature store for ML scoring.",
                        "Online/offline consistency, streaming ingestion, point-in-time correctness, "
                                + "latency budget, fallback to cached features.",
                        "system design, mlops", 0, 0, null, null),
                question(PrepQuestion.Category.COMPANY,
                        "Why Nimbus Analytics?",
                        "Forecasting at scale matches my demand-forecasting background; their "
                                + "experimentation culture; growth-stage impact.",
                        "motivation", 0, 0, null, null)));
    }
}
