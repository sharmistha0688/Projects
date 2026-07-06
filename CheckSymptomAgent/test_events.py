import asyncio
import os
import sys
import logging
import config
from google.adk.models.lite_llm import LiteLlm
from google.adk.models.llm_request import LlmRequest

# Set the OpenRouter API Key in the environment for LiteLLM
os.environ["OPENROUTER_API_KEY"] = config.OPEN_ROUTER_KEY

async def test():
    # Instantiate LiteLlm model pointing to OpenRouter's gemini-2.5-flash
    model = LiteLlm(model="openrouter/google/gemini-2.5-flash")
    
    # Create LlmRequest with a test prompt
    req = LlmRequest(prompt="Hello, say 'OpenRouter is working!'")
    
    print("Sending request to OpenRouter...")
    try:
        response_text = ""
        # generate_content_async expects (invocation_context, llm_request)
        # We can pass None for invocation_context in this direct test
        async for chunk in model.generate_content_async(req):
            if chunk.content and chunk.content.parts:
                for part in chunk.content.parts:
                    if part.text:
                        response_text += part.text
        print("Success!")
        print("Response:", response_text)
    except Exception as e:
        import traceback
        traceback.print_exc()

if __name__ == "__main__":
    asyncio.run(test())
