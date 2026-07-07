package com.kirti.jobsearch.resume;

import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Locale;

/**
 * Renders plain-text resume content into a .docx. Heuristics: the first
 * non-empty line is the name/title, short ALL-CAPS or colon-terminated lines
 * are section headings, and lines starting with a dash, asterisk, or bullet
 * character are bullets.
 */
@Component
public class DocxExporter {

    public byte[] export(String content) {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            boolean titleWritten = false;
            for (String rawLine : content.split("\r?\n")) {
                String line = rawLine.strip();
                if (line.isEmpty()) {
                    continue;
                }
                if (!titleWritten) {
                    writeTitle(doc, line);
                    titleWritten = true;
                } else if (isHeading(line)) {
                    writeHeading(doc, line);
                } else if (isBullet(line)) {
                    writeBullet(doc, line.replaceFirst("^[-*•]\\s*", ""));
                } else {
                    writeBody(doc, line);
                }
            }

            doc.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to render .docx", e);
        }
    }

    private void writeTitle(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        p.setSpacingAfter(120);
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setBold(true);
        run.setFontSize(18);
    }

    private void writeHeading(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(200);
        p.setSpacingAfter(60);
        p.setBorderBottom(Borders.SINGLE);
        XWPFRun run = p.createRun();
        run.setText(text.endsWith(":") ? text.substring(0, text.length() - 1) : text);
        run.setBold(true);
        run.setFontSize(13);
    }

    private void writeBullet(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setIndentationLeft(360);
        p.setIndentationHanging(180);
        p.setSpacingAfter(40);
        XWPFRun run = p.createRun();
        run.setText("• " + text);
        run.setFontSize(11);
    }

    private void writeBody(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingAfter(60);
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setFontSize(11);
    }

    private static boolean isHeading(String line) {
        return line.length() < 40
                && (line.equals(line.toUpperCase(Locale.ROOT)) && line.matches(".*[A-Z].*")
                || line.endsWith(":"));
    }

    private static boolean isBullet(String line) {
        return line.startsWith("-") || line.startsWith("•") || line.startsWith("*");
    }
}
