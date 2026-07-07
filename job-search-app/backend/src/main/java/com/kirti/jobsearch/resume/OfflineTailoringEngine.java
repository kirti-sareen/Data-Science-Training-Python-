package com.kirti.jobsearch.resume;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Deterministic fallback engine used when no ANTHROPIC_API_KEY is configured.
 * Keyword-matches the job description against the resume and proposes simple,
 * transparent edits, so the whole tailoring flow (diffs, accept/reject,
 * export) works offline and in Demo Mode.
 */
@Component
public class OfflineTailoringEngine implements TailoringEngine {

    private static final Set<String> STOPWORDS = Set.of(
            "the", "and", "for", "with", "you", "your", "our", "are", "will", "have",
            "this", "that", "who", "what", "work", "working", "team", "teams", "role",
            "job", "years", "year", "experience", "skills", "ability", "strong",
            "excellent", "including", "required", "requirements", "preferred", "plus",
            "about", "across", "from", "into", "more", "than", "such", "well", "all",
            "can", "must", "may", "per", "etc", "using", "use", "used", "not", "other",
            "help", "build", "make", "made", "new", "join", "company", "candidates",
            "candidate", "responsibilities", "qualifications", "position", "based",
            "day", "days", "we're", "you'll", "looking", "seeking", "hiring");

    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z0-9+#./-]{2,}");

    @Override
    public List<Draft> tailor(String resumeContent, String jobDescription) {
        List<String> missing = missingKeywords(resumeContent, jobDescription, 6);
        List<Draft> drafts = new ArrayList<>();
        String[] lines = resumeContent.split("\r?\n");

        // 1. Strengthen the summary (first substantial non-heading line).
        for (String line : lines) {
            String t = line.trim();
            if (t.length() > 60 && !isHeading(t) && !isBullet(t)) {
                if (!missing.isEmpty()) {
                    String kws = joinNatural(missing.subList(0, Math.min(3, missing.size())));
                    drafts.add(new Draft("Summary", t,
                            t + " Particularly focused on " + kws + ".",
                            "The job description emphasizes " + kws
                                    + "; surfacing them in the summary improves keyword match."));
                }
                break;
            }
        }

        // 2. Extend the skills line with missing keywords.
        for (int i = 0; i < lines.length; i++) {
            String t = lines[i].trim();
            if (t.toLowerCase(Locale.ROOT).startsWith("skills") && !missing.isEmpty()) {
                String original = t.length() > 12 ? t
                        : (i + 1 < lines.length && !lines[i + 1].isBlank() ? lines[i + 1].trim() : t);
                String additions = String.join(", ", missing.subList(0, Math.min(4, missing.size())));
                drafts.add(new Draft("Skills", original,
                        original + (original.endsWith(",") ? " " : ", ") + additions,
                        "These keywords appear in the job description but not in the resume."));
                break;
            }
        }

        // 3. Emphasize up to three bullets that already touch JD vocabulary.
        Set<String> jdVocabulary = keywords(jobDescription).keySet();
        int bulletSuggestions = 0;
        for (String line : lines) {
            if (bulletSuggestions >= 3) {
                break;
            }
            String t = line.trim();
            if (!isBullet(t) || t.length() < 30) {
                continue;
            }
            Optional<String> hit = keywords(t).keySet().stream()
                    .filter(jdVocabulary::contains)
                    .findFirst();
            if (hit.isPresent()) {
                String kw = hit.get();
                String body = t.replaceFirst("^[-*•]\\s*", "");
                drafts.add(new Draft("Experience bullet", t,
                        "- " + body + (body.endsWith(".") ? "" : ".")
                                + " Directly relevant to this role's emphasis on " + kw + ".",
                        "This bullet already covers \"" + kw + "\" from the job description; "
                                + "calling it out makes the match explicit."));
                bulletSuggestions++;
            }
        }

        return drafts;
    }

    /** Top JD keywords that never appear in the resume. */
    List<String> missingKeywords(String resume, String jobDescription, int limit) {
        Set<String> resumeWords = keywords(resume).keySet();
        return keywords(jobDescription).entrySet().stream()
                .filter(e -> !resumeWords.contains(e.getKey()))
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private Map<String, Integer> keywords(String text) {
        Map<String, Integer> counts = new HashMap<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            // Trailing sentence punctuation would split "spark." and "spark"
            // into different tokens; "+"/"#" are kept for c++/c#.
            String w = m.group().toLowerCase(Locale.ROOT).replaceAll("[./-]+$", "");
            if (w.length() > 2 && !STOPWORDS.contains(w)) {
                counts.merge(w, 1, Integer::sum);
            }
        }
        return counts;
    }

    private static boolean isHeading(String line) {
        return line.length() < 40 && (line.equals(line.toUpperCase(Locale.ROOT)) || line.endsWith(":"));
    }

    private static boolean isBullet(String line) {
        return line.startsWith("-") || line.startsWith("•") || line.startsWith("*");
    }

    private static String joinNatural(List<String> words) {
        if (words.size() == 1) {
            return words.get(0);
        }
        return String.join(", ", words.subList(0, words.size() - 1)) + " and " + words.get(words.size() - 1);
    }

    @Override
    public TailoringSession.Engine kind() {
        return TailoringSession.Engine.OFFLINE;
    }
}
