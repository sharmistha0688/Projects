# MediAssist Frontend Orchestrator

MediAssist Frontend Orchestrator is a Spring Boot web application serving as the premium patient dashboard and coordinator for the MediAssist AI healthcare platform. It provides a modern, responsive web interface that orchestrates interactions between the user and the backend Google ADK agents: the **Symptom Checker Agent** and the **Doctor Appointment Booking Agent**.

---

## Key Features

1. **Futuristic Patient Dashboard**: A minimalistic, Material-inspired, full-screen dashboard featuring layout headers, real-time date/time monitoring, and interactive SVG cardiogram animations.
2. **Symptom Checker Chat UI**: A centered, conversational view allowing patients to enter details about their symptoms. Integrates with the backend `CheckSymptomAgent` for triage and clinical urgency classifications.
3. **Book Appointment Chat UI**: A conversational booking screen that interacts with the `DoctorAppointmentAgent`. Supports doctor searching, available slot retrieval, and booking confirmations.
4. **Context Handoff**: Automatically transfers symptom check assessments directly to the appointment scheduler to pre-populate booking details.
5. **Mock Fallback Mode**: If the Python agent services are offline or if `agent.mock-mode=true` is set, the application automatically handles requests locally via a mock conversation flow, ensuring the UI is immediately testable out-of-the-box.

---

## Directory Structure

* **`src/main/java/com/mediassist/ui`**:
  * **`controller`**:
    * **[HomeController.java](src/main/java/com/mediassist/ui/controller/HomeController.java)**: Handles home page routing and session resets.
    * **[SymptomController.java](src/main/java/com/mediassist/ui/controller/SymptomController.java)**: Coordinates checking symptom chat logs, posting messages, and checking for doctor recommendations.
    * **[AppointmentController.java](src/main/java/com/mediassist/ui/controller/AppointmentController.java)**: Coordinates appointment scheduling conversations and displays confirmed tickets.
  * **`service`**:
    * **[AgentClientService.java](src/main/java/com/mediassist/ui/service/AgentClientService.java)**: Communication client that connects to the Python agent servers or executes mock responses.
* **`src/main/resources`**:
  * **`templates`**: Thymeleaf templates for page rendering (`index.html`, `symptom-chat.html`, `appointment.html`, `confirmation.html`).
  * **`static`**: Styling assets (`css/style.css`) and client-side chat controllers (`js/chat.js`, `js/appointment.js`).
  * **`application.properties`**: Configuration parameters (server port, agent mock mode, API URLs).
* **[server.py](server.py)**: The Python REST API backend server that exposes the agents on port `5000` (needed when `agent.mock-mode=false`).

---

## Prerequisites

- **Java Development Kit (JDK) 17** or higher
- **Apache Maven 3.8+**
- **Python 3.10+** (with packages from `CheckSymptomAgent/requirements.txt` installed globally or in a shared environment)

---

## Configuration

Settings are specified in [application.properties](src/main/resources/application.properties):

```properties
# Run the application on port 8081
server.port=8081

# Toggle mock mode (true/false)
agent.mock-mode=false

# Python agents API endpoint
agent.backend.url=http://localhost:5000
```

---

## Setup & Running the Project

### 1. Build the Project
Compile and package the project using Maven:
```bash
mvn clean package
```

### 2. Run the Application
Start the Spring Boot web application:
```bash
mvn spring-boot:run
```
Once started, access the dashboard at: **`http://localhost:8081`**

### 3. Run the Python Agent Server (Live Mode)
If `agent.mock-mode=false` is set in configuration, you must start the Python backend server to receive and execute agent turns:
```bash
python server.py
```
This runs the REST server on port `5000`, routing Spring Boot JSON requests to the respective Google ADK agent CLI runs in isolated subprocesses.

---

## Tech Stack

* **Backend**: Java 21 / Spring Boot 3.x
* **Agent Integration Server**: Python 3.12 (BaseHTTPRequestHandler)
* **Templating**: Thymeleaf
* **Frontend CSS**: Bootstrap 5 + Bootstrap Icons
* **Markdown Parser**: Marked.js (for formatting clinical assistant markdown reports)
* **Build Tool**: Maven
