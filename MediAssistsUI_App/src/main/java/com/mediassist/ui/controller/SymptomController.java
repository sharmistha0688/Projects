package com.mediassist.ui.controller;

import com.mediassist.ui.model.ChatRequest;
import com.mediassist.ui.model.ChatResponse;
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
public class SymptomController {

    private static final Logger logger = LoggerFactory.getLogger(SymptomController.class);
    private final AgentClientService agentClientService;

    public SymptomController(AgentClientService agentClientService) {
        this.agentClientService = agentClientService;
    }

    @GetMapping("/symptom-check")
    public String symptomCheck(HttpSession session, Model model) {
        String userId = (String) session.getAttribute("userId");
        String sessionId = (String) session.getAttribute("sessionId");

        if (userId == null || sessionId == null) {
            return "redirect:/";
        }

        // Initialize chat history in session if not present
        @SuppressWarnings("unchecked")
        List<String[]> chatHistory = (List<String[]>) session.getAttribute("symptomChatHistory");
        if (chatHistory == null) {
            chatHistory = new ArrayList<>();
            session.setAttribute("symptomChatHistory", chatHistory);
        }

        model.addAttribute("chatHistory", chatHistory);
        return "symptom-chat";
    }

    @PostMapping("/symptom-check/chat")
    @ResponseBody
    public ResponseEntity<ChatResponse> processChat(@RequestBody ChatRequest chatRequest, HttpSession session) {
        String userId = (String) session.getAttribute("userId");
        String sessionId = (String) session.getAttribute("sessionId");

        if (userId == null || sessionId == null) {
            return ResponseEntity.status(401).build();
        }

        // Enforce session ids in the request
        chatRequest.setUserId(userId);
        chatRequest.setSessionId(sessionId);

        // Save user message to session chat history
        @SuppressWarnings("unchecked")
        List<String[]> chatHistory = (List<String[]>) session.getAttribute("symptomChatHistory");
        if (chatHistory == null) {
            chatHistory = new ArrayList<>();
            session.setAttribute("symptomChatHistory", chatHistory);
        }
        boolean isInit = "Initiate symptom checking conversation".equals(chatRequest.getMessage());
        if (!isInit) {
            chatHistory.add(new String[]{"user", chatRequest.getMessage()});
        }

        // Query agent
        ChatResponse response = agentClientService.sendSymptomCheckRequest(chatRequest);

        // Determine if doctor booking should be recommended
        boolean recommendBooking = shouldShowBookingButton(response.getResponse());
        response.setShowBookButton(recommendBooking);

        if (recommendBooking) {
            // Extract and store symptom summary in the session
            String summary = extractSymptomSummary(response.getResponse());
            session.setAttribute("symptomSummary", summary);
            logger.info("Doctor recommendation triggered. Extracted symptom summary: {}", summary);
        }

        // Save agent response to session chat history
        chatHistory.add(new String[]{"agent", response.getResponse()});

        return ResponseEntity.ok(response);
    }

    private boolean shouldShowBookingButton(String responseText) {
        if (responseText == null) return false;
        String text = responseText.toLowerCase();

        // Check for urgency level matches
        boolean hasUrgency = text.contains("urgency level") && 
                (text.contains("medium") || text.contains("high") || text.contains("emergency"));

        // Check for common recommendation patterns
        boolean hasRecommendation = text.contains("schedule a doctor") || 
                text.contains("book an appointment") || 
                text.contains("visit a doctor") || 
                text.contains("visit a physician") || 
                text.contains("seek urgent care");

        return hasUrgency || hasRecommendation;
    }

    private String extractSymptomSummary(String response) {
        if (response == null) return "";
        
        // Clean markdown indicators first to make text scanning predictable
        String plain = response.replaceAll("\\*", "").trim();
        
        int start = plain.indexOf("Summary of Symptoms");
        if (start != -1) {
            int end = plain.indexOf("Possible Causes", start);
            if (end == -1) {
                end = plain.indexOf("Urgency Level", start);
            }
            if (end != -1) {
                return plain.substring(start, end).trim();
            } else {
                return plain.substring(start).trim();
            }
        }
        
        // Fallback: If formatted summary not found, get first 100 characters of response
        return plain.length() > 150 ? plain.substring(0, 150) + "..." : plain;
    }
}
