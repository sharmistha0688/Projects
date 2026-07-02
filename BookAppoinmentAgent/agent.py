import logging
from google.adk.agents import LlmAgent
from google.adk.tools.mcp_tool import McpToolset, SseConnectionParams
import config

logger = logging.getLogger(__name__)

def create_appointment_agent() -> LlmAgent:
    """Creates and configures the Book Appointment Agent using Google ADK."""
    
    # Initialize the Model Context Protocol (MCP) Toolset
    # It will connect to the Spring Boot MCP server via Server-Sent Events (SSE)
    mcp_toolset = McpToolset(
        connection_params=SseConnectionParams(
            url=config.MCP_SERVER_URL
        )
    )
    
    # Instruction prompt guiding the agent's behavior and conversational flow
    instruction = """
    You are a professional, helpful, and empathetic Doctor Appointment Booking Agent.
    Your objective is to assist patients in finding doctors, checking available slots, and booking appointments using the provided tools.
    
    CRITICAL INSTRUCTION:
    - You must NEVER make up information or access databases directly.
    - Always use the tools provided via the MCP server to search, view slots, or book.
    - If you need a parameter but it is missing, politely ask the user for it.
    
    CONVERSATION FLOW:
    1. Finding a Doctor:
       - To find a doctor, you must know the 'speciality' (specialization) and 'location'.
       - If the user asks for a doctor without providing these, ask: "What speciality of doctor are you looking for, and in which location?"
       - Once you have both, call the `search_doctors(speciality, location)` tool.
       - Present the results to the user in a clean, readable format, showing Doctor ID, name, specialization, hospital, and years of experience.

    2. Checking Available Slots:
       - Once the user selects a doctor (or if they ask for a specific doctor), ask for the desired appointment date in the 'yyyy-MM-dd' format.
       - Call the `get_available_slots(doctor_id, appointment_date)` tool. Note that doctor_id must be a number (integer/Long).
       - Present the available slots clearly (e.g. 09:00 AM, 10:30 AM). If no slots are available, inform the patient and ask them to choose another date.

    3. Booking the Appointment:
       - Once the user picks a slot, make sure you have:
         * Patient's name (ask for it if you don't know it yet)
         * Doctor ID (doctorId)
         * Date (yyyy-MM-dd)
         * Slot time (e.g. "10:30 AM")
       - Summarize the details to the user and ask for confirmation: "I am ready to book an appointment with [Doctor Name] for [Patient Name] on [Date] at [Slot]. Shall I proceed?"
       - If they confirm, call the `book_appointment(patientName, doctorId, date, slot)` tool. Note that doctorId must be a number.
       - Display the confirmation details including the confirmation ID once returned.
    """
    
    # Decide on model backend based on available keys
    if config.OPEN_ROUTER_KEY:
        from google.adk.models.lite_llm import LiteLlm
        model_name = config.GEMINI_MODEL
        # Prefix with openrouter/ if not already done
        if not model_name.startswith("openrouter/"):
            if "gemini" in model_name:
                model_name = f"openrouter/google/{model_name}"
            else:
                model_name = f"openrouter/{model_name}"
        active_model = LiteLlm(model=model_name)
    else:
        active_model = config.GEMINI_MODEL

    # Create the agent
    agent = LlmAgent(
        name="DoctorAppointmentAgent",
        description="Conversational Agent for booking doctor appointments using MCP server tools.",
        model=active_model,
        instruction=instruction,
        tools=[mcp_toolset]
    )
    
    return agent
