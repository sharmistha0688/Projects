import os
import warnings
from pathlib import Path
from dotenv import load_dotenv

# Suppress experimental feature warnings and other user warnings from dependencies
warnings.filterwarnings("ignore", category=UserWarning)

# Suppress Google ADK framework logger warnings (e.g. mTLS / ADC setup logs)
import logging
logging.getLogger("google_adk").setLevel(logging.ERROR)

# Suppress LiteLLM warning messages and verbose prints
try:
    import litellm
    litellm.suppress_warnings = True
    litellm.set_verbose = False
except ImportError:
    pass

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

# Use GEMINI_API_KEY as primary, fallback to GOOGLE_API_KEY
API_KEY = GEMINI_API_KEY or GOOGLE_API_KEY

# Set OpenRouter key in environment if present
if OPEN_ROUTER_KEY:
    os.environ["OPENROUTER_API_KEY"] = OPEN_ROUTER_KEY

# Force use of GEMINI_API_KEY to avoid conflicts and warning messages
if API_KEY:
    os.environ["GEMINI_API_KEY"] = API_KEY
    if "GOOGLE_API_KEY" in os.environ:
        del os.environ["GOOGLE_API_KEY"]

# Model selection
GEMINI_MODEL = os.environ.get("GEMINI_MODEL", "gemini-2.5-flash")

# MCP Server Settings
MCP_SERVER_URL = os.environ.get("MCP_SERVER_URL", "http://localhost:8080/sse")

# Session persistence settings
SESSION_DB_URL = os.environ.get("SESSION_DB_URL", "sqlite+aiosqlite:///./sessions.db")

def validate_config():
    """Validates the essential configurations."""
    if not API_KEY and not OPEN_ROUTER_KEY:
        print("WARNING: Neither GEMINI_API_KEY nor GOOGLE_API_KEY nor OPEN_ROUTER_KEY was found in the environment.")
        print("Please set your API key in the .env file or your system environment variables.")
    return bool(API_KEY or OPEN_ROUTER_KEY)
