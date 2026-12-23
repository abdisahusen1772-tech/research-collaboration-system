package model;

import java.time.LocalDate;

/**
 * Single event plotted on the monthly Project Calendar.
 */
public class CalendarEvent {
    private final LocalDate date;
    private final String type;
    private final String title;
    private final String projectId;
    private final String projectCode;
    private final String details;
    private final String targetSection;
    private final boolean urgent;

    public CalendarEvent(
            LocalDate date,
            String type,
            String title,
            String projectId,
            String projectCode,
            String details,
            String targetSection,
            boolean urgent) {
        this.date = date;
        this.type = type;
        this.title = title;
        this.projectId = projectId;
        this.projectCode = projectCode;
        this.details = details;
        this.targetSection = targetSection;
        this.urgent = urgent;
    }

    public LocalDate getDate() { return date; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getProjectId() { return projectId; }
    public String getProjectCode() { return projectCode; }
    public String getDetails() { return details; }
    public String getTargetSection() { return targetSection; }
    public boolean isUrgent() { return urgent; }
}
