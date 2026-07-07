package com.kirti.jobsearch.resume;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Live tailoring through Spring AI's Anthropic chat model. */
@Component
public class AnthropicTailoringEngine implements TailoringEngine {

    private static final Logger log = LoggerFactory.getLogger(AnthropicTailoringEngine.class);

    private static final String SYSTEM = """
            You are an expert resume writer helping a candidate tailor their resume to a
            specific job description. Propose precise, honest edits: never invent
            experience, employers, titles, or credentials the candidate does not have.
            Focus on re-wording, re-ordering emphasis, and surfacing genuinely matching
            skills using the vocabulary of the job description.

            Respond with ONLY a JSON array (no markdown fences, no commentary) of at
            most 8 suggestion objects with these exact fields:
              - "section": short label like "Summary", "Skills", "Experience bullet"
              - "originalText": an EXACT, contiguous substring copied from the resume
              - "suggestedText": the replacement text
              - "rationale": one sentence on why this helps for this job
            """;

    private final ChatClient chatClient;
    private final ObjectMapper mapper;

    public AnthropicTailoringEngine(ChatModel chatModel, ObjectMapper mapper) {
        this.chatClient = ChatClient.builder(chatModel).build();
        this.mapper = mapper;
    }

    @Override
    public List<Draft> tailor(String resumeContent, String jobDescription) {
        String user = "RESUME:\n" + resumeContent + "\n\nJOB DESCRIPTION:\n" + jobDescription;
        String response = chatClient.prompt()
                .system(SYSTEM)
                .user(user)
                .call()
                .content();
        return parse(response);
    }

    private List<Draft> parse(String response) {
        if (response == null) {
            return List.of();
        }
        String json = response.trim();
        if (json.startsWith("```")) {
            json = json.replaceAll("^```[a-zA-Z]*\\s*", "").replaceAll("```\\s*$", "").trim();
        }
        int start = json.indexOf('[');
        int end = json.lastIndexOf(']');
        if (start >= 0 && end > start) {
            json = json.substring(start, end + 1);
        }
        try {
            Draft[] drafts = mapper.readValue(json, Draft[].class);
            List<Draft> valid = new ArrayList<>();
            for (Draft d : drafts) {
                if (d.originalText() != null && !d.originalText().isBlank()
                        && d.suggestedText() != null && !d.suggestedText().isBlank()) {
                    valid.add(d);
                }
            }
            return valid;
        } catch (Exception e) {
            log.warn("Could not parse AI tailoring response as JSON: {}", e.getMessage());
            return List.of();
        }
    }

    @Override
    public TailoringSession.Engine kind() {
        return TailoringSession.Engine.ANTHROPIC;
    }
}
