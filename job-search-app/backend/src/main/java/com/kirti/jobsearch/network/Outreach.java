package com.kirti.jobsearch.network;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * One outreach message actually sent to a contact. Template name is copied at
 * send time so reply-rate history survives template edits/deletes.
 */
@Entity
@Table(name = "outreach_log")
public class Outreach {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contact_id")
    private Contact contact;

    private Long templateId;
    private String templateName;

    /** Optional link to a tracked application. */
    private Long applicationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutreachTemplate.Channel channel = OutreachTemplate.Channel.EMAIL;

    @Column(nullable = false)
    private Instant sentAt = Instant.now();

    private Instant repliedAt;

    @Column(length = 4000)
    private String notes;

    @Column(nullable = false)
    private boolean demo = false;

    public Long getId() {
        return id;
    }

    public Contact getContact() {
        return contact;
    }

    public void setContact(Contact contact) {
        this.contact = contact;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getTemplateName() {
        return templateName;
    }

    public void setTemplateName(String templateName) {
        this.templateName = templateName;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public OutreachTemplate.Channel getChannel() {
        return channel;
    }

    public void setChannel(OutreachTemplate.Channel channel) {
        this.channel = channel;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public void setSentAt(Instant sentAt) {
        this.sentAt = sentAt;
    }

    public Instant getRepliedAt() {
        return repliedAt;
    }

    public void setRepliedAt(Instant repliedAt) {
        this.repliedAt = repliedAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }
}
