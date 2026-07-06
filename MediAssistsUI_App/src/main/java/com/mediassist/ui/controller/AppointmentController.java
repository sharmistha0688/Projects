package com.mediassist.ui.controller;

import com.mediassist.ui.model.AppointmentRequest;
import com.mediassist.ui.model.AppointmentResponse;
import com.mediassist.ui.service.AgentClientService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.List;

@Controller
public class AppointmentController {

    private static final Logger logger = LoggerFactory.getLogger(AppointmentController.class);
    private final AgentClientService agentClientService;

    public AppointmentController(AgentClientService agentClientService) {
        this.agentClientService = agentClientService;
    }

    @GetMapping("/appointment")
    public String appointment(HttpSession session, Model model) {
        String userId = (String) session.getAttribute("userId");
        String sessionId = (String) session.getAttribute("sessionId");

        if (userId == null || sessionId == null) {
            return "redirect:/";
        }

        // Get symptom summary context if forwarded from the Symptom Checker flow
        String symptomSummary = (String) session.getAttribute("symptomSummary");
        model.addAttribute("symptomSummary", symptomSummary);

        // Initialize chat history in session if not present
        @SuppressWarnings("unchecked")
        List<String[]> chatHistory = (List<String[]>) session.getAttribute("bookingChatHistory");
        if (chatHistory == null) {
            chatHistory = new ArrayList<>();
            session.setAttribute("bookingChatHistory", chatHistory);
        }

        model.addAttribute("chatHistory", chatHistory);
        return "appointment";
    }

    @PostMapping("/appointment/chat")
    @ResponseBody
    public ResponseEntity<AppointmentResponse> processBooking(@RequestBody AppointmentRequest appointmentRequest, HttpSession session) {
        String userId = (String) session.getAttribute("userId");
        String sessionId = (String) session.getAttribute("sessionId");

        if (userId == null || sessionId == null) {
            return ResponseEntity.status(401).build();
        }

        // Enforce session ids in the request
        appointmentRequest.setUserId(userId);
        appointmentRequest.setSessionId(sessionId);

        // Save user message to session chat history
        @SuppressWarnings("unchecked")
        List<String[]> chatHistory = (List<String[]>) session.getAttribute("bookingChatHistory");
        if (chatHistory == null) {
            chatHistory = new ArrayList<>();
            session.setAttribute("bookingChatHistory", chatHistory);
        }
        boolean isInit = "Initiate booking conversation".equals(appointmentRequest.getMessage()) ||
                "I would like to book an appointment based on my symptom screening.".equals(appointmentRequest.getMessage());
        if (!isInit) {
            chatHistory.add(new String[]{"user", appointmentRequest.getMessage()});
        }

        // Query agent
        AppointmentResponse response = agentClientService.sendBookAppointmentRequest(appointmentRequest);

        // If booking was confirmed, save ticket info in session for receipt display
        if (response.isConfirmed()) {
            session.setAttribute("confirmedDoctorName", response.getDoctorName());
            session.setAttribute("confirmedSpecialty", response.getSpecialty());
            session.setAttribute("confirmedDate", response.getAppointmentDate());
            session.setAttribute("confirmedTime", response.getAppointmentTime());
            session.setAttribute("confirmedId", response.getConfirmationId());
            logger.info("Appointment booked successfully! Confirmation ID: {}", response.getConfirmationId());
        }

        // Save agent response to session chat history
        chatHistory.add(new String[]{"agent", response.getResponse()});

        return ResponseEntity.ok(response);
    }

    @GetMapping("/appointment/confirmation")
    public String confirmation(HttpSession session, Model model) {
        String docName = (String) session.getAttribute("confirmedDoctorName");
        if (docName == null) {
            // No booking found, redirect back
            return "redirect:/";
        }

        model.addAttribute("doctorName", docName);
        model.addAttribute("specialty", session.getAttribute("confirmedSpecialty"));
        model.addAttribute("appointmentDate", session.getAttribute("confirmedDate"));
        model.addAttribute("appointmentTime", session.getAttribute("confirmedTime"));
        model.addAttribute("confirmationId", session.getAttribute("confirmedId"));

        return "confirmation";
    }
}
