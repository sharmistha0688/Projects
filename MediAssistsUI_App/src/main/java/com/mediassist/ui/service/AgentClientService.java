package com.mediassist.ui.service;

import com.mediassist.ui.model.AppointmentRequest;
import com.mediassist.ui.model.AppointmentResponse;
import com.mediassist.ui.model.ChatRequest;
import com.mediassist.ui.model.ChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class AgentClientService {

    private static final Logger logger = LoggerFactory.getLogger(AgentClientService.class);

    private final RestTemplate restTemplate;

    @Value("${agent.backend.url}")
    private String backendUrl;

    @Value("${agent.mock-mode}")
    private boolean mockMode;

    // Track mock dialogue turn counters per session
    private final ConcurrentHashMap<String, Integer> symptomTurns = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> bookingTurns = new ConcurrentHashMap<>();

    // Keep track of user names and slot selections in mock mode
    private final ConcurrentHashMap<String, String> mockPatientNames = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> mockDoctorSelections = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> mockDateSelections = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> mockSlotSelections = new ConcurrentHashMap<>();

    public AgentClientService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void resetSession(String sessionId) {
        symptomTurns.remove(sessionId);
        bookingTurns.remove(sessionId);
        mockPatientNames.remove(sessionId);
        mockDoctorSelections.remove(sessionId);
        mockDateSelections.remove(sessionId);
        mockSlotSelections.remove(sessionId);
        logger.info("Cleared mock agent session state for: {}", sessionId);
    }

    public ChatResponse sendSymptomCheckRequest(ChatRequest request) {
        String url = backendUrl + "/api/agents/symptom-check";
        
        if (!mockMode) {
            try {
                logger.info("Sending symptom check request to REST endpoint: {}", url);
                return restTemplate.postForObject(url, request, ChatResponse.class);
            } catch (RestClientException e) {
                logger.error("REST connection to Symptom Agent failed. Falling back to Mock Simulation.", e);
            }
        }
        
        return simulateSymptomCheck(request);
    }

    public AppointmentResponse sendBookAppointmentRequest(AppointmentRequest request) {
        String url = backendUrl + "/api/agents/book-appointment";
        
        if (!mockMode) {
            try {
                logger.info("Sending book appointment request to REST endpoint: {}", url);
                return restTemplate.postForObject(url, request, AppointmentResponse.class);
            } catch (RestClientException e) {
                logger.error("REST connection to Appointment Agent failed. Falling back to Mock Simulation.", e);
            }
        }
        
        return simulateBookAppointment(request);
    }

    /**
     * Simulates the Symptom Checker Agent's conversational strategy and output format.
     */
    private ChatResponse simulateSymptomCheck(ChatRequest request) {
        String sessionId = request.getSessionId();
        int turn = symptomTurns.getOrDefault(sessionId, 0);
        String userMsg = request.getMessage().trim().toLowerCase();

        String botResponse;
        boolean showBookButton = false;

        if (turn == 0) {
            botResponse = "Hi! I am **SymptomCheckerAgent**. I will help you assess your symptoms, check urgency, and suggest next steps.\n\nTo get started, **how old are you, and what is your gender?**";
            symptomTurns.put(sessionId, 1);
        } else if (turn == 1) {
            botResponse = "Thank you. Please **describe your main symptoms**, including how long you have experienced them and their severity on a scale of 1 to 10.";
            symptomTurns.put(sessionId, 2);
        } else {
            // Final Assessment Turn
            botResponse = "Based on the symptoms described, here is a preliminary symptom assessment.\n\n" +
                    "### Summary of Symptoms\n" +
                    "- **Main Complaints**: " + request.getMessage() + "\n" +
                    "- **Urgency**: High (requires evaluation)\n\n" +
                    "### Possible Causes\n" +
                    "- Acute Respiratory Infection / Bronchitis\n" +
                    "- Mild Pleuritic irritation\n" +
                    "- Cardiovascular or pulmonary evaluation recommended to rule out high-urgency conditions\n\n" +
                    "### Urgency Level\n" +
                    "**HIGH**\n\n" +
                    "### Recommended Next Step\n" +
                    "We strongly recommend that you **visit a primary care physician or seek urgent care today** for an in-person physical assessment.\n\n" +
                    "### Home Care Suggestions\n" +
                    "- Get plenty of rest and avoid strenuous physical activities.\n" +
                    "- Stay well-hydrated with warm liquids.\n" +
                    "- Keep track of any changes in temperature or respiratory rate.\n\n" +
                    "### When to Seek Immediate Care\n" +
                    "Seek emergency medical services immediately if you develop severe chest pain, shortness of breath, dizziness, or confusion.\n\n" +
                    "### Disclaimer\n" +
                    "This assessment is for informational purposes only and is not a medical diagnosis. Please consult a qualified healthcare professional for proper evaluation and treatment.\n\n" +
                    "**Would you like me to help you schedule a doctor's appointment?**";
            showBookButton = true;
            symptomTurns.put(sessionId, 3); // lock at final assessment
        }

        return new ChatResponse(botResponse, sessionId, showBookButton);
    }

    /**
     * Simulates the Doctor Booking Agent's conversational flow and tool executions.
     */
    private AppointmentResponse simulateBookAppointment(AppointmentRequest request) {
        String sessionId = request.getSessionId();
        int turn = bookingTurns.getOrDefault(sessionId, 0);
        String userMsg = request.getMessage().trim();
        String userMsgLower = userMsg.toLowerCase();

        AppointmentResponse response = new AppointmentResponse();
        response.setSessionId(sessionId);
        response.setConfirmed(false);

        if (turn == 0) {
            // First turn in booking
            String context = request.getSymptomSummary();
            if (context != null && !context.isBlank()) {
                response.setResponse("Hello! I am **DoctorAppointmentAgent**.\n\nI have received the symptom assessment summary:\n> *" + context + "*\n\nBased on these symptoms, I recommend booking a visit with a **General Practitioner** or a **Cardiologist**. \n\n**What specialty and location would you prefer?** (e.g. *Cardiologist in Boston*)");
            } else {
                response.setResponse("Hello! I am **DoctorAppointmentAgent**. I will help you search for doctors, retrieve available slots, and book your appointment.\n\n**What specialty of doctor are you looking for, and in which location?** (e.g. *Pediatrician in New York*)");
            }
            bookingTurns.put(sessionId, 1);
        } else if (turn == 1) {
            // User provided specialty & location
            mockDoctorSelections.put(sessionId, "Dr. Albert Smith"); // default selection
            response.setResponse("I found the following suitable doctors matching your criteria:\n\n" +
                    "1. **Dr. Albert Smith** (Cardiologist, ID: `201`, Hospital: *Boston Heart Center*, 15 years experience)\n" +
                    "2. **Dr. Beatrice Vance** (Cardiologist, ID: `202`, Hospital: *Massachusetts General Hospital*, 8 years experience)\n\n" +
                    "Please reply with the **Doctor's ID** (e.g., `201`) and your preferred **appointment date** in `yyyy-MM-dd` format.");
            bookingTurns.put(sessionId, 2);
        } else if (turn == 2) {
            // User selected doctor and date
            String date = "2026-07-10"; // Default fallback
            // Try to extract date
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d{4}-\\d{2}-\\d{2}").matcher(userMsg);
            if (m.find()) {
                date = m.group();
            }
            mockDateSelections.put(sessionId, date);
            
            if (userMsgLower.contains("202")) {
                mockDoctorSelections.put(sessionId, "Dr. Beatrice Vance");
            } else {
                mockDoctorSelections.put(sessionId, "Dr. Albert Smith");
            }

            response.setResponse("Checking available slots for **" + mockDoctorSelections.get(sessionId) + "** on **" + date + "**...\n\n" +
                    "Available Slots:\n" +
                    "- **09:00 AM**\n" +
                    "- **10:30 AM**\n" +
                    "- **02:00 PM**\n" +
                    "- **03:30 PM**\n\n" +
                    "Please reply with your **full name** and preferred **slot time**.");
            bookingTurns.put(sessionId, 3);
        } else if (turn == 3) {
            // User provided name and slot
            String name = "Patient";
            String slot = "10:30 AM";

            // Simple parsing for slot
            if (userMsgLower.contains("09:00")) slot = "09:00 AM";
            else if (userMsgLower.contains("10:30")) slot = "10:30 AM";
            else if (userMsgLower.contains("02:00") || userMsgLower.contains("2:00")) slot = "02:00 PM";
            else if (userMsgLower.contains("03:30") || userMsgLower.contains("3:30")) slot = "03:30 PM";

            // Assume name is what's left or just split
            String[] parts = userMsg.split(",");
            if (parts.length > 0 && !parts[0].trim().isEmpty()) {
                name = parts[0].replaceAll("(?i)(my name is|i am|name:)", "").trim();
            }
            if (name.length() < 2 || name.equalsIgnoreCase("patient")) {
                name = "Alex Mercer"; // default demo name
            }

            mockPatientNames.put(sessionId, name);
            mockSlotSelections.put(sessionId, slot);

            response.setResponse("I am ready to book the appointment with **" + mockDoctorSelections.get(sessionId) + "** on behalf of **" + name + "** on **" + mockDateSelections.get(sessionId) + "** at **" + slot + "**.\n\n**Shall I proceed with booking?** (Type *yes* or *proceed*)");
            bookingTurns.put(sessionId, 4);
        } else if (turn == 4) {
            // User confirmed booking
            if (userMsgLower.contains("yes") || userMsgLower.contains("proceed") || userMsgLower.contains("y")) {
                String docName = mockDoctorSelections.getOrDefault(sessionId, "Dr. Albert Smith");
                String date = mockDateSelections.getOrDefault(sessionId, "2026-07-10");
                String slot = mockSlotSelections.getOrDefault(sessionId, "10:30 AM");
                String confirmationId = "CONF-" + (docName.contains("Vance") ? "202" : "201") + "-" + (int)(Math.random() * 89999 + 10000);

                response.setConfirmed(true);
                response.setDoctorName(docName);
                response.setSpecialty("Cardiologist");
                response.setAppointmentDate(date);
                response.setAppointmentTime(slot);
                response.setConfirmationId(confirmationId);
                response.setResponse("Appointment confirmed! Your reference ID is **" + confirmationId + "**. Redirection to confirmation page incoming...");
                bookingTurns.put(sessionId, 5); // locked
            } else {
                response.setResponse("Booking cancelled or unrecognized response. Would you like me to book it now? (Type *yes* to proceed)");
            }
        } else {
            response.setResponse("Your appointment is already booked. Please restart the workflow if you need a new booking.");
        }

        return response;
    }
}
