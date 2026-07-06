# Symptom Checker Agent (`CheckSymptomAgent`)

Part of the **MediAssist** ecosystem, `CheckSymptomAgent` is a professional, calm, empathetic, and supportive AI healthcare assistant. It is built using the Google Agent Development Kit (ADK) and designed to help users understand their symptoms, gather clinical context gradually, assess the urgency of their condition, and coordinate doctor appointments using a sub-agent handoff.

---

## Key Features

1. **Empathetic & Safety-First Interaction**: Follows strict clinical safety boundaries. It never provides a definitive diagnosis, never prescribes medications or dosages, and always provides a clear medical disclaimer.
2. **Clinical Urgency Classification**:
   - **LOW**: Home care suggestions, self-monitoring.
   - **MEDIUM**: Recommendation to see a primary care physician (PCP) within 24–48 hours.
   - **HIGH**: Recommendation to seek urgent medical care today.
   - **EMERGENCY**: Recommends immediate emergency services (e.g., calling 911 or visiting the nearest ER) and halts further questioning.
3. **Automatic Welcome Greeting**: Initiates the conversation with a clinical welcome greeting and patient profiling (asking for age and gender) as soon as the session starts, without requiring the user to type first.
4. **Agent-to-Agent Handoff**: Automatically loads the sibling agent `DoctorAppointmentAgent` (from the sibling folder `BookAppoinmentAgent`) as a sub-agent. If the urgency is MEDIUM, HIGH, or EMERGENCY, or if the user requests to book a doctor, it transfers the conversation seamlessly.
5. **Flexible LLM Configuration**: Supports native Gemini model routing as well as OpenRouter Integration (via LiteLLM).
6. **Persistent Session Storage**: Uses an asynchronous SQLite database with `aiosqlite` to store conversations, with dynamic session ID generation to keep interactive test runs fresh.

---

## Directory Structure

* **[agent.py](MediAssist_V1/CheckSymptomAgent/agent.py)**: The core agent definition. Configures prompt instructions, safety guidelines, model selection (Gemini or OpenRouter), and loads the `DoctorAppointmentAgent` as a sub-agent.
* **[agent_cli.py](MediAssist_V1/CheckSymptomAgent/agent_cli.py)**: Command-line interface offering two execution modes:
  - **Interactive Mode**: Real-time terminal chat session.
  - **Single-Turn Mode**: Sends a message and returns the response in a structured JSON payload.
* **[config.py](MediAssist_V1/CheckSymptomAgent/config.py)**: Handles loading configurations from `.env`, key validations (Gemini & OpenRouter), and environment settings.
* **[test_events.py](MediAssist_V1/CheckSymptomAgent/test_events.py)**: A test script to verify that OpenRouter integration and LiteLLM models are operational.
* **[.env](MediAssist_V1/CheckSymptomAgent/.env)**: Environment configuration file specifying API keys, default models, server URL, and database settings.
* **[requirements.txt](MediAssist_V1/CheckSymptomAgent/requirements.txt)**: Python package requirements needed to run the agent.

---

## Setup and Installation

### 1. Prerequisites
Ensure you have **Python 3.10+** installed on your system.

### 2. Install Dependencies
Navigate to the `CheckSymptomAgent` directory and run:
```bash
pip install -r requirements.txt
```

### 3. Environment Configuration
Create or modify the `.env` file in this directory with the following variables:
```env
# Choose one of the keys based on your provider:
GEMINI_API_KEY=your_gemini_api_key_here
# OR
OPEN_ROUTER_KEY=your_open_router_key_here

# Specify the model (default is gemini-2.5-flash)
GEMINI_MODEL=gemini-2.5-flash

# SQLite Database for persisting sessions
SESSION_DB_URL=sqlite+aiosqlite:///./sessions.db

# Optional: Spring Boot MCP Server SSE endpoint
MCP_SERVER_URL=http://localhost:8080/sse
```

---

## Running the Agent

### A. Interactive Mode
To chat with the agent directly in your terminal, run:
```bash
python agent_cli.py --interactive
```
* **Fresh Sessions**: Running in interactive mode automatically generates a unique session ID (e.g., `symptom-session-<random_uuid_part>`) to ensure previous runs do not pollute your new chat. If you want to resume an existing session, pass it explicitly via `--session-id <session_id>`.
* **Auto-Greeting**: The agent will automatically initiate the conversation by asking: *"Hello! I am SymptomCheckerAgent, an AI healthcare assistant. How can I help you today? To begin, could you please tell me your age and gender?"*
* **Exit**: Type `exit` or `quit` to end the session.

### B. Single-Turn JSON Mode
To send a single prompt and receive a JSON response output to stdout (useful for integrating with external applications or scripts):
```bash
python agent_cli.py --message "I have a mild fever and cough for two days" --session-id "user123-session" --user-id "user123"
```
Output format:
```json
{
  "user_id": "user123",
  "session_id": "user123-session",
  "response": "...agent response..."
}
```

### C. Testing OpenRouter Connectivity
Run the test script to ensure LiteLLM and OpenRouter connections are configured correctly:
```bash
python test_events.py
```

---

## Medical Disclaimer
This agent is **not** a licensed medical professional. Its assessments are strictly for informational and educational purposes. When interacting with users, the agent will always end its final assessments with:
> *"This assessment is for informational purposes only and is not a medical diagnosis. Please consult a qualified healthcare professional for proper evaluation and treatment."*
