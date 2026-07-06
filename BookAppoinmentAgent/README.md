# Doctor Appointment Booking Agent (BookAppoinmentAgent)

The **Doctor Appointment Booking Agent** (`DoctorAppointmentAgent`) is a conversational AI agent built using the **Google Agent Development Kit (ADK)**. It interacts with users to search for doctors, check slot availability, and confirm appointment bookings.

This agent connects to a Spring Boot Model Context Protocol (MCP) server to execute its backend database operations securely.

---

## 🛠️ Features
* **Search Doctors**: Finds available doctors matching a specific specialty and location.
* **Retrieve Slots**: Fetches available time slots for a chosen doctor on a specific date.
* **Book Appointments**: Schedules and confirms doctor appointments, persisting them to the database.
* **Integration-Ready**: Can be run standalone or loaded dynamically as a sub-agent by parent supervisory agents (like `SymptomCheckerAgent`).

---

## 📋 Prerequisites
* Python 3.10 or higher
* A running Spring Boot MCP server (defaults to port `8080`)
* An OpenRouter API Key or Gemini API Key

---

## ⚙️ Configuration (.env)

Configure your settings in the `.env` file within this directory:

```env
# Gemini API Key (Optional if OpenRouter is used)
# GEMINI_API_KEY=your_gemini_key

# OpenRouter API Key
OPEN_ROUTER_KEY=sk-or-v1-your_openrouter_key

# Model configuration
GEMINI_MODEL=gemini-2.5-flash

# Spring Boot MCP Server SSE endpoint
MCP_SERVER_URL=http://localhost:8080/mcp/sse

# SQLite database URL for persisting conversation sessions
SESSION_DB_URL=sqlite+aiosqlite:///./sessions.db
```

---

## 🚀 Running the Agent

### 1. Installation
Set up a Python virtual environment and install the required dependencies:
```bash
# Create a virtual environment
python -m venv venv

# Activate the environment
# On Windows:
venv\Scripts\activate
# On macOS/Linux:
source venv/bin/activate

# Install requirements
pip install -r requirements.txt
```

### 2. Interactive CLI Mode
To test the agent directly in your terminal:
```bash
python agent_cli.py --interactive --session-id my-booking-session
```

### 3. Single-Turn JSON Mode
To execute a single query and output the response in structured JSON format:
```bash
python agent_cli.py --message "Find a cardiologist in Boston" --session-id my-booking-session
```
