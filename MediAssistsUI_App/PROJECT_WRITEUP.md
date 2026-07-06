# MediAssist: AI-Powered Clinical Triage & Scheduling Platform

## Executive Summary
**MediAssist** is a unified healthcare portal designed to bridge the gap between patient symptoms and professional clinical consultation. By pairing a modern, responsive Spring Boot web orchestrator with intelligent clinical agents built using the Google Agent Development Kit (ADK), MediAssist provides an end-to-end patient workflow. 

The system delivers a two-stage clinical pathway:
1. **Symptom Triage**: An AI agent collects patient demographics and symptoms, assesses severity, classifies urgency, and generates a structured clinical report recommending doctor specialties.
2. **Doctor Appointment Booking**: A secondary agent accepts the recommended specialty from the triage session and searches clinic registries to locate matches, fetch open slots, and complete appointment reservations.

---

## System Architecture

The platform is designed around a decoupled, service-oriented architecture comprising a frontend orchestrator and asynchronous backend agent microservices:

```mermaid
graph TD
    Client[Web Browser client] <-->|HTTP / HTML / JS| Thymeleaf[Spring Boot Frontend Port 8081]
    Thymeleaf <-->|HttpSession State| SessionCache[HTTP Session Store]
    Thymeleaf <-->|REST API JSON| PythonAgents[Python Backend Agents Port 5000]
    
    subgraph Google ADK Agent Cluster
        PythonAgents <--> SymptomAgent[SymptomCheckerAgent]
        PythonAgents <--> BookingAgent[DoctorAppointmentAgent]
    end
```

### 1. Frontend Orchestrator (Spring Boot)
The user interface is powered by a Java-based Spring Boot web application. Key responsibilities include:
* **Session Management**: Storing conversation histories, unique user identifiers, and intermediate clinical assessments inside the server-side `HttpSession`.
* **State Management & Handoff**: Storing doctor recommendation results from the Symptom Checker session and injecting them into the Doctor Appointment Agent session as initial context.
* **Service Fallback (Mock Mode)**: Serving as a standalone testing harness. If backend Python services are offline, the frontend shifts to a local mock controller flow, maintaining UI testability.

### 2. Backend Agent Engine (Google ADK & REST Server)
The AI reasoning engine runs on a lightweight Python REST server ([server.py](file:///c:/Users/guhar/OneDrive/Desktop/Project/CapeStone_v1/MediAssist_V1/MediAssistsUI_App/server.py)) on port `5000` utilizing Google’s Agent Development Kit:
* **JSON REST Bridge**: Handlers parse incoming JSON payloads (including support for chunked transfer encoding), route queries to the respective agent models, and reply with JSON-encoded text responses.
* **LLM Integration**: Leveraging Gemini models to structure conversational prompts, understand raw text symptoms, and resolve schedule slot requests.
* **Clinical Safety Boundaries**: Structuring responses into predefined formats (Markdown clinical reports, doctor slots) to enforce reliable outputs.

---

## Technology Stack

The MediAssist application leverages a robust, modern stack across its frontend, backend, and agent execution layers:

### Frontend Layer
* **Spring Boot (Java 17)**: Web MVC framework managing routing, session states (`HttpSession`), and server-side templates.
* **Thymeleaf Template Engine**: Computes and compiles dynamic server-side pages (`index.html`, `symptom-chat.html`, `appointment.html`).
* **Vanilla JavaScript & AJAX (ES6)**: Drives asynchronous message postings, dynamic typing indicators, and real-time DOM updates.
* **Bootstrap 5 & Bootstrap Icons**: Front-end toolkit for styled inputs, layout alignments, card panels, and vector clinical icons.
* **Marked.js**: Client-side library parsing backend LLM markdown payloads into styled HTML tables and clinical diagnosis reports.

### Backend & Agent Layer
* **Google Agent Development Kit (ADK)**: Python-based orchestrator used to declare, build, and run cognitive agents.
* **Python 3.10+**: Runtime environment executing backend agent microservices and doctor/registry search utilities.
* **Google Gemini Pro Model**: Foundation model driving agent triage diagnostics and appointment scheduling pipelines.
* **JSON REST API**: Communication pipeline connecting the Spring Boot client services to Python agent ports (`http://localhost:5000`).

---

## Detailed Agent Descriptions

### 1. Symptom Checker Agent (`SymptomCheckerAgent`)
The Symptom Checker Agent acts as the first line of triage assessment:
* **Objective**: Evaluate symptoms, determine clinical urgency, and identify matching specialist disciplines.
* **Workflow**:
  1. Prompts for age and gender (essential for clinical diagnostic priors).
  2. Solicits detailed, raw-text symptoms (e.g., duration, pain description, severity).
  3. Formulates a clinical triage report structured as follows:
     - **Main Complaints**: Summarized symptom details.
     - **Urgency Level**: Classified into *Low*, *Medium*, or *High Urgency*.
     - **Physician Referral**: Recommended medical specialties (e.g., Cardiology, Orthopedics, Pediatrics).
* **Clinical Handoff**: The recommended specialties are extracted from the agent's payload by `SymptomController.java` and cached in the browser's HTTP session.

### 2. Doctor Appointment Booking Agent (`DoctorAppointmentAgent`)
The Booking Agent manages doctor lookup and calendar coordination:
* **Objective**: Search available clinical slots, locate specialists by name/department/location, and confirm bookings.
* **Workflow**:
  1. Greets the user. If triage context exists (e.g., *Cardiologist* recommended), the agent pre-populates this search preference.
  2. Retrieves list of matching physicians and calendar availability slots.
  3. Registers patient details (name, date, time slot) and returns a unique confirmation ticket ID (`CONF-XXX-XXXXX`).

---

## Context Handoff Mechanism

The integration between the triage flow and scheduling is achieved via session state passing in Spring Boot:

1. **Extraction**: When the `SymptomController` detects that the triage chat has recommended a physician specialty, it extracts the specialty string and caches it:
   ```java
   session.setAttribute("recommendedSpecialty", extractedSpecialty);
   ```
2. **Injection**: When the user opens the `/appointment` page, the `AppointmentController` retrieves this attribute:
   ```java
   String recommendedSpecialty = (String) session.getAttribute("recommendedSpecialty");
   model.addAttribute("symptomSummary", recommendedSpecialty);
   ```
3. **Execution**: The client-side JS (`appointment.js`) reads this hidden DOM value and automatically triggers an initial request to the booking agent, requesting matching doctors for the recommended specialty.

---

## User Interface & Design Aesthetics

Following Google Material Design and Apple Human Interface guidelines, the front-end dashboard prioritizes usability, responsiveness, and premium aesthetics:

* **Navbar Branding**: Absolute-centered **"MediAssist"** logo and brand headers with date/time status on the left.
* **Side-by-Side Menu Grid**: The services are presented on the homepage as twin cards sitting horizontally next to each other, using custom flexboxes (`.menu-cards-container`) to avoid wrapping on desktop/tablet viewports.
* **Distraction-Free Chat Layouts**: Both `/symptom-check` and `/appointment` pages are designed with clean, vertical chat cards that omit header banners, maximizing screen space for messages.
* **Markdown Rendering**: Integrates `marked.js` on the client side, allowing AI-generated clinical assessment sheets and doctor slot tables to render with formatted tables and headers.

---

## Verification & Testing (Happy Path)

A simulated Cardiology chest-pain happy path successfully validates the platform:
1. **Triage**: User enters **"45, Male"** and symptom **"sharp heart pain occasionally for 5 days"**.
2. **Urgency Classification**: The agent responds classifying the case as **High Urgency** and recommending a **Cardiologist**.
3. **Context Handoff**: Navigating to booking pre-filters search registries to cardiology.
4. **Booking Confirmation**: User selects **Dr. Beatrice Vance** (Cardiologist) for **July 10 at 10:30 AM**, creating booking ID **CONF-202-76250**.
