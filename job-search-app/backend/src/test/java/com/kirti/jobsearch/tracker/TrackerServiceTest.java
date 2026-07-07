package com.kirti.jobsearch.tracker;

import com.kirti.jobsearch.tracker.TrackerDtos.ApplicationRequest;
import com.kirti.jobsearch.tracker.TrackerDtos.ApplicationView;
import com.kirti.jobsearch.tracker.TrackerDtos.CallbackMetrics;
import com.kirti.jobsearch.tracker.TrackerDtos.StageChangeRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TrackerServiceTest {

    @Autowired
    private TrackerService service;

    private ApplicationRequest request(String company, Stage stage, String source) {
        return new ApplicationRequest(company, "Engineer", null, null, null, source,
                stage, LocalDate.now().minusDays(10), null, null);
    }

    @Test
    void stageChangesAreRecordedAsHistory() {
        ApplicationView created = service.create(request("Acme", Stage.APPLIED, "LinkedIn"));
        assertThat(created.stageEvents()).hasSize(1);
        assertThat(created.firstCallbackAt()).isNull();

        ApplicationView afterCallback = service.changeStage(created.id(),
                new StageChangeRequest(Stage.CALLBACK, "recruiter email"));
        assertThat(afterCallback.stage()).isEqualTo(Stage.CALLBACK);
        assertThat(afterCallback.stageEvents()).hasSize(2);
        assertThat(afterCallback.firstCallbackAt()).isNotNull();
        assertThat(afterCallback.stageEvents().get(1).fromStage()).isEqualTo(Stage.APPLIED);
        assertThat(afterCallback.stageEvents().get(1).note()).isEqualTo("recruiter email");

        // Moving to a later stage must not overwrite the first callback timestamp.
        ApplicationView afterOnsite = service.changeStage(created.id(),
                new StageChangeRequest(Stage.ONSITE, null));
        assertThat(afterOnsite.firstCallbackAt()).isEqualTo(afterCallback.firstCallbackAt());
    }

    @Test
    void callbackMetricsCountCallbacksAndSources() {
        service.create(request("A", Stage.APPLIED, "LinkedIn"));
        ApplicationView b = service.create(request("B", Stage.APPLIED, "LinkedIn"));
        service.changeStage(b.id(), new StageChangeRequest(Stage.CALLBACK, null));
        ApplicationView c = service.create(request("C", Stage.APPLIED, "Referral"));
        service.changeStage(c.id(), new StageChangeRequest(Stage.PHONE_SCREEN, null));
        service.create(request("D", Stage.SAVED, "Referral")); // saved-but-dated counts as applied

        CallbackMetrics m = service.metrics();
        assertThat(m.totalApplications()).isEqualTo(4);
        assertThat(m.callbacks()).isEqualTo(2);
        assertThat(m.avgDaysToCallback()).isNotNull();
        assertThat(m.bySource()).anySatisfy(s -> {
            if (s.source().equals("LinkedIn")) {
                assertThat(s.applied()).isEqualTo(2);
                assertThat(s.callbacks()).isEqualTo(1);
                assertThat(s.callbackRate()).isEqualTo(50.0);
            }
        });
    }

    @Test
    void rejectionAfterCallbackStillCountsAsCallback() {
        ApplicationView a = service.create(request("X", Stage.APPLIED, "LinkedIn"));
        service.changeStage(a.id(), new StageChangeRequest(Stage.CALLBACK, null));
        service.changeStage(a.id(), new StageChangeRequest(Stage.REJECTED, null));

        CallbackMetrics m = service.metrics();
        assertThat(m.callbacks()).isEqualTo(1);
        assertThat(m.rejections()).isEqualTo(1);
    }
}
