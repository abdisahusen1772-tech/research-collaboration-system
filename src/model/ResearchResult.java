package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Submitted research result attached to a ResearchActivity, subject to Supervisor verification.
 */
public class ResearchResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private String summary;
    private final List<QuantitativeMeasurement> measurements = new ArrayList<>();
    private VerificationStatus verificationStatus;
    private String verifiedByUserId;
    private String supervisorFeedback;
    private LocalDateTime submittedAt;
    private LocalDateTime verifiedAt;

    public ResearchResult(String summary, List<QuantitativeMeasurement> measurements) {
        this.summary = summary == null ? "" : summary;
        if (measurements != null) {
            this.measurements.addAll(measurements);
        }
        this.verificationStatus = VerificationStatus.PENDING_REVIEW;
        this.supervisorFeedback = "";
        this.submittedAt = LocalDateTime.now();
    }

    public String getSummary() { return summary; }
    public List<QuantitativeMeasurement> getMeasurements() { return measurements; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public String getVerifiedByUserId() { return verifiedByUserId; }
    public String getSupervisorFeedback() { return supervisorFeedback; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }

    public void updateSubmission(String summary, List<QuantitativeMeasurement> newMeasurements) {
        this.summary = summary == null ? "" : summary;
        this.measurements.clear();
        if (newMeasurements != null) {
            this.measurements.addAll(newMeasurements);
        }
        this.verificationStatus = VerificationStatus.PENDING_REVIEW;
        this.submittedAt = LocalDateTime.now();
    }

    public void applyVerification(String supervisorId, VerificationStatus status, String feedback) {
        this.verifiedByUserId = supervisorId;
        this.verificationStatus = status;
        this.supervisorFeedback = feedback == null ? "" : feedback;
        this.verifiedAt = LocalDateTime.now();
    }
}
