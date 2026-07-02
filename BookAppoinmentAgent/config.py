import os
from pathlib import Path
from dotenv import load_dotenv

# Load environment variables from .env file if it exists
env_path = Path(__file__).resolve().parent / ".env"
if env_path.exists():
    load_dotenv(dotenv_path=env_path)
else:
    load_dotenv()

# API Keys
GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY")
GOOGLE_API_KEY = os.environ.get("GOOGLE_API_KEY")
OPEN_ROUTER_KEY = os.environ.get("OPEN_ROUTER_KEY")

# Use GOOGLE_API_KEY as a fallback if GEMINI_API_KEY is not set
API_KEY = GEMINI_API_KEY or GOOGLE_API_KEY

# Set OpenRouter key in environment if present
if OPEN_ROUTER_KEY:
    os.environ["OPENROUTER_API_KEY"] = OPEN_ROUTER_KEY

# Model selection
GEMINI_MODEL = os.environ.get("GEMINI_MODEL", "gemini-2.5-flash")

# MCP Server Settings
# Spring Boot's MCP starter defaults to WEBMVC with /mcp/sse endpoint on port 8080
MCP_SERVER_URL = os.environ.get("MCP_SERVER_URL", "http://localhost:8080/mcp/sse")

# Session persistence settings
SESSION_DB_URL = os.environ.get("SESSION_DB_URL", "sqlite+aiosqlite:///./sessions.db")

def validate_config():
    """Validates the essential configurations."""
    if not API_KEY and not OPEN_ROUTER_KEY:
        print("WARNING: Neither GEMINI_API_KEY nor GOOGLE_API_KEY nor OPEN_ROUTER_KEY was found in the environment.")
        print("Please set your API key in the .env file or your system environment variables.")
    return bool(API_KEY or OPEN_ROUTER_KEY)
