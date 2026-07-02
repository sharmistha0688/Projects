package com.mediassist.ui.model;

import jakarta.validation.constraints.NotBlank;

public class AppointmentRequest {
    @NotBlank(message = "Message content cannot be blank")
    private String message;
    private String sessionId;
    private String userId;
    private String symptomSummary;

    public AppointmentRequest() {
    }

    public AppointmentRequest(String message, String sessionId, String userId, String symptomSummary) {
        this.message = message;
        this.sessionId = sessionId;
        this.userId = userId;
        this.symptomSummary = symptomSummary;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getSymptomSummary() {
        return symptomSummary;
    }

    public void setSymptomSummary(String symptomSummary) {
        this.symptomSummary = symptomSummary;
    }
}
