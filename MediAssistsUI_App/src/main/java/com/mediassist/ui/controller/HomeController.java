package com.mediassist.ui.controller;

import com.mediassist.ui.service.AgentClientService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private static final Logger logger = LoggerFactory.getLogger(HomeController.class);
    private final AgentClientService agentClientService;

    public HomeController(AgentClientService agentClientService) {
        this.agentClientService = agentClientService;
    }

    @GetMapping("/")
    public String index(HttpSession session) {
        // Initialize user/session IDs in the HTTP session if not already present
        if (session.getAttribute("userId") == null) {
            session.setAttribute("userId", "user-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        }
        if (session.getAttribute("sessionId") == null) {
            session.setAttribute("sessionId", "session-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        }
        logger.debug("Accessing Home Page. UserID: {}, SessionID: {}", 
                session.getAttribute("userId"), session.getAttribute("sessionId"));
        return "index";
    }

    @GetMapping("/restart")
    public String restart(HttpSession session) {
        String sessionId = (String) session.getAttribute("sessionId");
        if (sessionId != null) {
            agentClientService.resetSession(sessionId);
        }
        session.invalidate();
        logger.info("Session restarted and cleared.");
        return "redirect:/";
    }
}
