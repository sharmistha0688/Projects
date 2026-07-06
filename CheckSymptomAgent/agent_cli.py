import asyncio
import sys
import json
import argparse
import logging
from google.adk.runners import Runner
from google.adk.sessions import DatabaseSessionService, InMemorySessionService
from google.genai import types

import config
from agent import create_symptom_agent

# Configure logging to go to stderr so stdout is reserved for JSON output
logging.basicConfig(
    level=logging.WARNING,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    stream=sys.stderr
)
logger = logging.getLogger("symptom_agent_cli")

async def close_agent_tools_async(agent):
    """Gracefully closes all tools for the agent and its sub-agents recursively."""
    if not agent:
        return
    for tool in getattr(agent, "tools", []) or []:
        if hasattr(tool, "close") and callable(tool.close):
            try:
                import inspect
                res = tool.close()
                if inspect.iscoroutine(res) or inspect.isawaitable(res):
                    await res
            except Exception as e:
                logger.warning(f"Error closing tool connection: {e}", exc_info=True)
                
    for sub in getattr(agent, "sub_agents", []) or []:
        await close_agent_tools_async(sub)

async def run_agent_turn(user_id: str, session_id: str, message: str, persistent: bool = True) -> str:
    """Runs a single turn of the symptom checker agent (and its sub-agents) and returns final text."""
    
    if persistent:
        session_service = DatabaseSessionService(db_url=config.SESSION_DB_URL)
    else:
        session_service = InMemorySessionService()
        
    agent = create_symptom_agent()
    runner = Runner(app_name="SymptomCheckerApp", agent=agent, session_service=session_service)
    
    try:
        session = await session_service.get_session(
            app_name="SymptomCheckerApp",
            user_id=user_id,
            session_id=session_id
        )
        if not session:
            await session_service.create_session(
                app_name="SymptomCheckerApp",
                user_id=user_id,
                session_id=session_id
            )
            
        new_msg = types.Content(parts=[types.Part(text=message)])
        
        response_text = ""
        async for event in runner.run_async(
            user_id=user_id,
            session_id=session_id,
            new_message=new_msg
        ):
            if event.is_final_response() and event.content and event.content.parts:
                for part in event.content.parts:
                    if part.text:
                        response_text += part.text
                        
        return response_text
        
    finally:
        await close_agent_tools_async(agent)

async def run_interactive_mode(user_id: str, session_id: str):
    """Starts an interactive command-line session with the Symptom Checker Agent."""
    print("=" * 60)
    print("Symptom Checker AI Assistant - Interactive Mode")
    print(f"User ID: {user_id} | Session ID: {session_id}")
    print(f"Sub-agent DoctorAppointmentAgent dynamically loaded.")
    print("Type 'exit' or 'quit' to end the session.")
    print("=" * 60)
    
    if not config.validate_config():
        print("Error: Configuration is invalid. Exiting.", file=sys.stderr)
        return

    # Check if the session is new and greet the user if needed
    try:
        session_service = DatabaseSessionService(db_url=config.SESSION_DB_URL)
        session = await session_service.get_session(
            app_name="SymptomCheckerApp",
            user_id=user_id,
            session_id=session_id
        )
        if not session or not session.events:
            print("Assistant is thinking...", end="\r", flush=True)
            response = await run_agent_turn(
                user_id=user_id,
                session_id=session_id,
                message="Initiate symptom checking conversation",
                persistent=True
            )
            # Clear "thinking" and print greeting
            print(" " * 30, end="\r", flush=True)
            print(f"Assistant:\n{response}")
    except Exception as e:
        logger.warning(f"Could not retrieve session for initial greeting: {e}")

    while True:
        try:
            user_input = input("\nYou: ").strip()
            if not user_input:
                continue
            if user_input.lower() in ['exit', 'quit']:
                print("Exiting. Goodbye!")
                break
                
            print("Assistant is thinking...", end="\r", flush=True)
            response = await run_agent_turn(
                user_id=user_id,
                session_id=session_id,
                message=user_input,
                persistent=True
            )
            # Clear the "thinking" message and print the response
            print(" " * 30, end="\r", flush=True)
            print(f"Assistant:\n{response}")
            
        except KeyboardInterrupt:
            print("\nExiting. Goodbye!")
            break
        except Exception as e:
            print(f"\nAn error occurred: {e}", file=sys.stderr)
            logger.exception("Error in interactive turn")

def main():
    parser = argparse.ArgumentParser(description="Google ADK Symptom Checker Agent CLI")
    
    # Single turn arguments
    parser.add_argument("--message", type=str, help="The message to send to the agent")
    parser.add_argument("--session-id", type=str, default="symptom-session-default", help="Session ID for the conversation")
    parser.add_argument("--user-id", type=str, default="symptom-user-default", help="User ID for the conversation")
    
    # Interactive mode flag
    parser.add_argument("--interactive", action="store_true", help="Start an interactive chat session in the terminal")
    
    args = parser.parse_args()
    
    # If no message is provided and interactive is not set, default to interactive
    is_interactive = args.interactive or (args.message is None)
    
    session_id = args.session_id
    if is_interactive and session_id == "symptom-session-default":
        import uuid
        session_id = f"symptom-session-{uuid.uuid4().hex[:8]}"
        
    if is_interactive:
        asyncio.run(run_interactive_mode(user_id=args.user_id, session_id=session_id))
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
