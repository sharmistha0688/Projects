# MediAssist V1: Multi-Agent AI Healthcare & Appointment Assistant

MediAssist V1 is an intelligent, multi-agent AI healthcare assistant designed to support patients by assessing their symptoms, recommending urgency levels, and seamlessly scheduling appointments with doctors. 

The system leverages the **Google Agent Development Kit (ADK)** for agent collaboration, the **Model Context Protocol (MCP)** for secure tool execution, and is wrapped in a modern, user-friendly dashboard UI.

---

##  System Architecture

The following diagram illustrates the components of the MediAssist system and their communication paths:

```mermaid
graph TD
    User([Patient / User]) <--> UI[MediAssist UI Web App<br/>Port 8081]
    
    subgraph Python AI Agents (Google ADK)
        Triage[SymptomCheckerAgent<br/>Supervisor / Triage]
        Booking[DoctorAppointmentAgent<br/>Tool Operator]
        Triage -- Agent-to-Agent Handoff --> Booking
    end
    
    UI -- REST Client API (Port 5000) --> Triage
    Booking -- MCP SSE Client --> MCP[Spring Boot MCP Server<br/>Port 8080]
    
    subgraph Data & Tool Layer
        MCP <--> H2[(In-Memory H2 Database<br/>Doctors & Bookings)]
    end
    
    style Triage fill:#f5f3ff,stroke:#7c3aed,stroke-width:2px
    style Booking fill:#f5f3ff,stroke:#7c3aed,stroke-width:2px
    style MCP fill:#ecfeff,stroke:#06b6d4,stroke-width:2px
    style H2 fill:#ecfeff,stroke:#06b6d4,stroke-width:2px
    style UI fill:#eff6ff,stroke:#2563eb,stroke-width:2px
```

###  Core Components

1. **`CheckSymptomAgent`**: 
   * The entry point for patients. 
   * Walks the patient through a safe symptom triage process (asking clinical questions like main complaint, severity, duration, age, etc.).
   * Classifies urgency into `LOW`, `MEDIUM`, `HIGH`, or `EMERGENCY`.
   * Operates under strict safety rules (non-diagnostic disclaimer, emergency redirection).
   * Automatically invokes the **Agent-to-Agent handoff** to transfer the user to the booking agent when scheduling is requested.
   * Utilizes OpenRouter (via `LiteLlm` model wrapper) for LLM access.

2. **`BookAppoinmentAgent`**: 
   * Focuses entirely on searching doctors, checking scheduling slot availability, and booking appointments.
   * Connects to the **Spring Boot MCP server** to execute tools.
   * Utilizes OpenRouter or Gemini models depending on key availability.

3. **`mcp-server`**: 
   * A Java-based Spring Boot server implementing the **Model Context Protocol (MCP)**.
   * Exposes tools to the ADK agents:
     * `search_doctors(speciality, location)`
     * `get_available_slots(doctor_id, date)`
     * `book_appointment(patientName, doctorId, date, slot)`
   * Manages an in-memory **H2 database** pre-seeded with mock doctor and scheduling slot data.

4. **`MediAssistsUI_App`**: 
   * A Spring Boot MVC web application providing a modern, light-themed user dashboard.
   * Built with Tailwind-inspired custom CSS and Thymeleaf templates.
   * Features a live conversational chat panel, clinical step tracker, handoff warnings, and printable appointment ticket generator.
   * Includes a **Mock Fallback Mode** enabling full testing and UI verification even when the Python agent service is offline.

---

## Prerequisites

To run the full suite, ensure you have:
* **Java SDK 17** or higher
* **Maven 3.x**
* **Python 3.10+** (with `pip` and `venv`)
* An **OpenRouter API Key** (configured in `.env` files) or a **Gemini API Key**.

---

## Setup & Execution Guide

Follow these steps to run the complete MediAssist application ecosystem locally.

### Step 1: Run the Spring Boot MCP Server
The MCP server must be running so the agents can query doctors and book slots.

1. Navigate to the `mcp-server` directory:
   ```bash
   cd mcp-server
   ```
2. Build and start the server using Maven:
   ```bash
   mvn clean spring-boot:run
   ```
3. The server starts on port `8080`.
   * SSE endpoint: `http://localhost:8080/mcp/sse`
   * H2 Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:medidb`, Username: `sa`, no password)

---

### Step 2: Configure Python Agent Environment Variables
Both python workspaces need a `.env` file configured.

1. In **`BookAppoinmentAgent/.env`**:
   Ensure `GEMINI_API_KEY` is commented out, and your `OPEN_ROUTER_KEY` is set:
   ```env
   # GEMINI_API_KEY=your_gemini_key
   OPEN_ROUTER_KEY=sk-or-v1-your_openrouter_key
   GEMINI_MODEL=gemini-2.5-flash
   MCP_SERVER_URL=http://localhost:8080/mcp/sse
   SESSION_DB_URL=sqlite+aiosqlite:///./sessions.db
   ```

2. In **`CheckSymptomAgent/.env`**:
   Ensure it is configured similarly:
   ```env
   # GEMINI_API_KEY=your_gemini_key
   OPEN_ROUTER_KEY=sk-or-v1-your_openrouter_key
   GEMINI_MODEL=gemini-2.5-flash
   MCP_SERVER_URL=http://localhost:8080/mcp/sse
   SESSION_DB_URL=sqlite+aiosqlite:///./sessions.db
   ```

---

### Step 3: Run Python Agent in CLI (Interactive Mode)
You can chat with the agents directly via the CLI:

1. Setup virtual environments and install dependencies:
   ```bash
   cd CheckSymptomAgent
   python -m venv venv
   # Activate venv:
   # Windows: venv\Scripts\activate
   # Unix: source venv/bin/activate
   pip install -r requirements.txt
   ```
2. Start the interactive console session:
   ```bash
   python agent_cli.py --interactive
   ```
3. Start a conversation (e.g., *"Hi, I have a dry cough and mild fever"*). When requested, confirm you want to schedule an appointment to observe the supervisor agent handing off control to the `DoctorAppointmentAgent`.

---

### Step 4: Run the Web Dashboard

1. **Configure Live Mode**:
   Set `agent.mock-mode=false` in [application.properties](file:///c:/Users/guhar/OneDrive/Desktop/Project/CapeStone_v1/MediAssist_V1/MediAssistsUI_App/src/main/resources/application.properties) so the Spring Boot app queries the live agents.

2. **Start the Python Agent API Server**:
   Navigate to the `MediAssistsUI_App` folder and run the REST API server:
   ```bash
   cd MediAssistsUI_App
   python server.py
   ```
   This exposes the agent endpoints on port `5000`.

3. **Start the Spring Boot Web Portal**:
   In another terminal, run:
   ```bash
   cd MediAssistsUI_App
   mvn clean spring-boot:run
   ```
   Once both servers are running, open your browser and navigate to **`http://localhost:8081`** to interact with the live portal.
   * *Note*: The frontend dynamically calls the agent REST API to start and progress conversations. The Python server routes requests to the ADK agents in isolated CLI subprocesses, preventing Python module namespace collisions.

---

## 🗄️ Database Console Access (H2)

To view appointments, schedules, and doctors in real-time:
1. Open [http://localhost:8080/h2-console](http://localhost:8080/h2-console) in your browser.
2. Set the JDBC URL to `jdbc:h2:mem:medidb`.
3. Set the User Name to `sa` (leave Password empty).
4. Click **Connect**. You can run SQL queries like `SELECT * FROM DOCTOR;` or `SELECT * FROM APPOINTMENT;`.

