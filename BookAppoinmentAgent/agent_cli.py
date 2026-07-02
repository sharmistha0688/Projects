import asyncio
import sys
import json
import argparse
import logging
from google.adk.runners import Runner
from google.adk.sessions import DatabaseSessionService, InMemorySessionService
from google.genai import types

import config
from agent import create_appointment_agent

# Configure logging to go to stderr so stdout is reserved for JSON output
logging.basicConfig(
    level=logging.WARNING,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    stream=sys.stderr
)
logger = logging.getLogger("agent_cli")

async def run_agent_turn(user_id: str, session_id: str, message: str, persistent: bool = True) -> str:
    """Runs a single turn of the agent and returns its final response text."""
    
    # Initialize the session service (using SQLite for persistence, or Memory for temporary)
    if persistent:
        # DatabaseSessionService automatically creates tables on start
        session_service = DatabaseSessionService(db_url=config.SESSION_DB_URL)
    else:
        session_service = InMemorySessionService()
        
    # Instantiate the Doctor Booking Agent
    agent = create_appointment_agent()
    
    # Initialize the ADK Runner
    runner = Runner(app_name="BookAppointmentApp", agent=agent, session_service=session_service)
    
    try:
        # Check if session already exists, create it if not
        session = await session_service.get_session(
            app_name="BookAppointmentApp",
            user_id=user_id,
            session_id=session_id
        )
        if not session:
            await session_service.create_session(
                app_name="BookAppointmentApp",
                user_id=user_id,
                session_id=session_id
            )
            
        # Wrap the user's message in the required Google Gen AI Content type
        new_msg = types.Content(parts=[types.Part(text=message)])
        
        # Execute the agent turn and stream events
        response_text = ""
        async for event in runner.run_async(
            user_id=user_id,
            session_id=session_id,
            new_message=new_msg
        ):
            # We look for the final complete response yielded by the runner
            if event.is_final_response() and event.content:
                for part in event.content.parts:
                    if part.text:
                        response_text += part.text
                        
        return response_text
        
    finally:
        # Ensure all tool connections (MCP toolsets) are closed gracefully
        for tool in agent.tools:
            if hasattr(tool, "close") and callable(tool.close):
                try:
                    # pyrefly: ignore [not-async]
                    await tool.close()
                except Exception as e:
                    logger.warning(f"Error closing tool connection: {e}", exc_info=True)

async def run_interactive_mode(user_id: str, session_id: str):
    """Starts an interactive command-line session with the agent."""
    print("=" * 60)
    print("Doctor Appointment Booking Agent - Interactive Mode")
    print(f"User ID: {user_id} | Session ID: {session_id}")
    print(f"Connecting to MCP server at: {config.MCP_SERVER_URL}")
    print("Type 'exit' or 'quit' to end the session.")
    print("=" * 60)
    
    if not config.validate_config():
        print("Error: Configuration is invalid. Exiting.", file=sys.stderr)
        return

    while True:
        try:
            user_input = input("\nYou: ").strip()
            if not user_input:
                continue
            if user_input.lower() in ['exit', 'quit']:
                print("Exiting. Goodbye!")
                break
                
            print("Agent is thinking...", end="\r", flush=True)
            response = await run_agent_turn(
                user_id=user_id,
                session_id=session_id,
                message=user_input,
                persistent=True
            )
            # Clear the "thinking" message and print the response
            print(" " * 30, end="\r", flush=True)
            print(f"Agent: {response}")
            
        except KeyboardInterrupt:
            print("\nExiting. Goodbye!")
            break
        except Exception as e:
            print(f"\nAn error occurred: {e}", file=sys.stderr)
            logger.exception("Error in interactive turn")

def main():
    parser = argparse.ArgumentParser(description="Google ADK Doctor Appointment Booking Agent CLI")
    
    # Single turn arguments
    parser.add_argument("--message", type=str, help="The message to send to the agent")
    parser.add_argument("--session-id", type=str, default="default-session", help="Session ID for the conversation")
    parser.add_argument("--user-id", type=str, default="default-user", help="User ID for the conversation")
    
    # Interactive mode flag
    parser.add_argument("--interactive", action="store_true", help="Start an interactive chat session in the terminal")
    
    args = parser.parse_args()
    
    # If no message is provided and interactive is not set, default to interactive
    is_interactive = args.interactive or (args.message is None)
    
    if is_interactive:
        asyncio.run(run_interactive_mode(user_id=args.user_id, session_id=args.session_id))
    else:
        # Run single-turn and output JSON result
        if not config.validate_config():
            print(json.dumps({"error": "Missing API Key configuration"}), file=sys.stderr)
            sys.exit(1)
            
        try:
            response = asyncio.run(run_agent_turn(
                user_id=args.user_id,
                session_id=args.session_id,
                message=args.message,
                persistent=True
            ))
            output = {
                "user_id": args.user_id,
                "session_id": args.session_id,
                "response": response
            }
            # Output only the JSON payload to stdout
            print(json.dumps(output, indent=2))
        except Exception as e:
            print(json.dumps({"error": str(e)}), file=sys.stderr)
            logger.exception("Error in single-turn execution")
            sys.exit(1)

if __name__ == "__main__":
    main()
