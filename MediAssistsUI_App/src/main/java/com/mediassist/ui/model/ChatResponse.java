package com.mediassist.ui.model;

public class ChatResponse {
    private String response;
    private String sessionId;
    private boolean showBookButton;

    public ChatResponse() {
    }

    public ChatResponse(String response, String sessionId, boolean showBookButton) {
        this.response = response;
        this.sessionId = sessionId;
        this.showBookButton = showBookButton;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public boolean isShowBookButton() {
        return showBookButton;
    }

    public void setShowBookButton(boolean showBookButton) {
        this.showBookButton = showBookButton;
    }
}
