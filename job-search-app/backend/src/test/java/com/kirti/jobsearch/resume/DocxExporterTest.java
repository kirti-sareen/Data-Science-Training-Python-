package com.kirti.jobsearch.resume;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocxExporterTest {

    @Test
    void rendersValidDocxWithAllContent() throws Exception {
        String content = """
                Jane Doe

                SUMMARY
                Data scientist with 6 years of experience.

                EXPERIENCE
                - Built churn models
                - Shipped pipelines
                """;

        byte[] bytes = new DocxExporter().export(content);
        assertThat(bytes).isNotEmpty();

        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            List<String> paragraphs = doc.getParagraphs().stream()
                    .map(p -> p.getText())
                    .toList();
            assertThat(paragraphs).contains("Jane Doe", "SUMMARY", "EXPERIENCE");
            assertThat(paragraphs).anySatisfy(t -> assertThat(t).contains("Built churn models"));
        }
    }
}
