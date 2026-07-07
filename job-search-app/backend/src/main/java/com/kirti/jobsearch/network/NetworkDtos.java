package com.kirti.jobsearch.network;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class NetworkDtos {

    private NetworkDtos() {
    }

    public record ContactRequest(@NotBlank String name, String company, String role, String email,
                                 String linkedinUrl, String relationship, String notes) {
    }

    public record ContactView(Long id, String name, String company, String role, String email,
                              String linkedinUrl, String relationship, String notes, Instant createdAt,
                              long outreachCount, long replyCount) {
    }

    public record TemplateRequest(@NotBlank String name, OutreachTemplate.Channel channel,
                                  String subject, @NotBlank String body) {
    }

    public record TemplateView(Long id, String name, OutreachTemplate.Channel channel,
                               String subject, String body, Instant createdAt) {
        static TemplateView of(OutreachTemplate t) {
            return new TemplateView(t.getId(), t.getName(), t.getChannel(), t.getSubject(),
                    t.getBody(), t.getCreatedAt());
        }
    }

    public record OutreachRequest(@NotNull Long contactId, Long templateId, Long applicationId,
                                  OutreachTemplate.Channel channel, Instant sentAt, String notes) {
    }

    public record OutreachView(Long id, Long contactId, String contactName, String contactCompany,
                               Long templateId, String templateName, Long applicationId,
                               OutreachTemplate.Channel channel, Instant sentAt, Instant repliedAt,
                               String notes) {
        static OutreachView of(Outreach o) {
            return new OutreachView(o.getId(), o.getContact().getId(), o.getContact().getName(),
                    o.getContact().getCompany(), o.getTemplateId(), o.getTemplateName(),
                    o.getApplicationId(), o.getChannel(), o.getSentAt(), o.getRepliedAt(), o.getNotes());
        }
    }

    public record TemplateReplyRate(String templateName, long sent, long replied, double replyRate) {
    }

    public record OutreachMetrics(long totalSent, long totalReplied, double replyRate,
                                  List<TemplateReplyRate> byTemplate) {
    }
}
