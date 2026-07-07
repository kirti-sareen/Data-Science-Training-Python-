package com.kirti.jobsearch.dashboard;

import com.kirti.jobsearch.config.DemoContext;
import com.kirti.jobsearch.interview.InterviewDtos.PrepStats;
import com.kirti.jobsearch.interview.InterviewService;
import com.kirti.jobsearch.network.NetworkDtos.OutreachMetrics;
import com.kirti.jobsearch.network.NetworkService;
import com.kirti.jobsearch.tracker.JobApplication;
import com.kirti.jobsearch.tracker.JobApplicationRepository;
import com.kirti.jobsearch.tracker.Stage;
import com.kirti.jobsearch.tracker.StageEvent;
import com.kirti.jobsearch.tracker.TrackerDtos.CallbackMetrics;
import com.kirti.jobsearch.tracker.TrackerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Read-only aggregates across all modules for the landing dashboard. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    public record WeeklyCount(LocalDate weekStart, long count) {
    }

    public record ActivityItem(Long applicationId, String company, String role,
                               Stage fromStage, Stage toStage, Instant occurredAt, String note) {
    }

    public record PipelineItem(Long applicationId, String company, String role, Stage stage) {
    }

    public record DashboardView(CallbackMetrics tracker, OutreachMetrics outreach, PrepStats prep,
                                List<WeeklyCount> weeklyApplications, List<PipelineItem> upcomingInterviews,
                                List<ActivityItem> recentActivity) {
    }

    private final TrackerService tracker;
    private final NetworkService network;
    private final InterviewService interview;
    private final JobApplicationRepository applications;

    public DashboardService(TrackerService tracker, NetworkService network,
                            InterviewService interview, JobApplicationRepository applications) {
        this.tracker = tracker;
        this.network = network;
        this.interview = interview;
        this.applications = applications;
    }

    public DashboardView view() {
        List<JobApplication> all = applications.findByDemoOrderByUpdatedAtDesc(DemoContext.isDemo());
        return new DashboardView(
                tracker.metrics(),
                network.metrics(),
                interview.stats(),
                weeklyApplications(all),
                upcomingInterviews(all),
                recentActivity(all));
    }

    /** Applications sent per week for the last 8 weeks (by appliedDate). */
    private List<WeeklyCount> weeklyApplications(List<JobApplication> all) {
        LocalDate thisWeek = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<WeeklyCount> weeks = new ArrayList<>();
        for (int i = 7; i >= 0; i--) {
            LocalDate start = thisWeek.minusWeeks(i);
            LocalDate end = start.plusWeeks(1);
            long count = all.stream()
                    .filter(a -> a.getAppliedDate() != null)
                    .filter(a -> !a.getAppliedDate().isBefore(start) && a.getAppliedDate().isBefore(end))
                    .count();
            weeks.add(new WeeklyCount(start, count));
        }
        return weeks;
    }

    /** Applications currently sitting in an interview-ish stage. */
    private List<PipelineItem> upcomingInterviews(List<JobApplication> all) {
        return all.stream()
                .filter(a -> a.getStage().isCallbackOrBeyond() && !a.getStage().isTerminal()
                        && a.getStage() != Stage.OFFER)
                .sorted(Comparator.comparingInt(a -> -a.getStage().rank()))
                .map(a -> new PipelineItem(a.getId(), a.getCompany(), a.getRole(), a.getStage()))
                .toList();
    }

    private List<ActivityItem> recentActivity(List<JobApplication> all) {
        return all.stream()
                .flatMap(a -> a.getStageEvents().stream())
                .sorted(Comparator.comparing(StageEvent::getOccurredAt).reversed())
                .limit(10)
                .map(e -> new ActivityItem(e.getApplication().getId(), e.getApplication().getCompany(),
                        e.getApplication().getRole(), e.getFromStage(), e.getToStage(),
                        e.getOccurredAt(), e.getNote()))
                .toList();
    }
}
