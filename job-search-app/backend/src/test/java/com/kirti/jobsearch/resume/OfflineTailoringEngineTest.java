package com.kirti.jobsearch.resume;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OfflineTailoringEngineTest {

    private final OfflineTailoringEngine engine = new OfflineTailoringEngine();

    private static final String RESUME = """
            Jane Doe

            SUMMARY
            Data scientist with experience building analytics pipelines and dashboards for product teams every day.

            SKILLS
            Python, SQL, pandas

            EXPERIENCE
            - Built churn prediction models improving retention by 18%
            - Automated reporting pipelines saving 20 hours/week
            """;

    private static final String JD = """
            We need a data scientist experienced with Spark, Airflow and Kubernetes.
            You will build churn models and forecasting systems using Spark daily.
            Kubernetes and Airflow experience required. Spark expertise is a big plus.
            """;

    @Test
    void findsKeywordsMissingFromResume() {
        List<String> missing = engine.missingKeywords(RESUME, JD, 5);
        assertThat(missing).contains("spark", "airflow", "kubernetes");
        assertThat(missing).doesNotContain("python", "churn");
    }

    @Test
    void producesSuggestionsWithExactOriginalSubstrings() {
        List<TailoringEngine.Draft> drafts = engine.tailor(RESUME, JD);
        assertThat(drafts).isNotEmpty();
        for (TailoringEngine.Draft d : drafts) {
            assertThat(RESUME).contains(d.originalText());
            assertThat(d.suggestedText()).isNotBlank();
            assertThat(d.suggestedText()).isNotEqualTo(d.originalText());
        }
    }

    @Test
    void suggestsExtendingTheSkillsLine() {
        List<TailoringEngine.Draft> drafts = engine.tailor(RESUME, JD);
        assertThat(drafts).anySatisfy(d -> {
            assertThat(d.section()).isEqualTo("Skills");
            assertThat(d.suggestedText().toLowerCase()).contains("spark");
        });
    }
}
