const chatBox = document.getElementById('chat-messages-box');
const chatForm = document.getElementById('chat-form');
const inputField = document.getElementById('user-input-field');
const typingIndicator = document.getElementById('typing-indicator');
const sendButton = document.getElementById('send-button');
const symptomSummaryContext = document.getElementById('symptom-summary-context');

// Configure marked options
marked.setOptions({
    breaks: true,
    gfm: true
});

function scrollToBottom() {
    chatBox.scrollTop = chatBox.scrollHeight;
}

function showLoader() {
    typingIndicator.classList.remove('d-none');
    sendButton.disabled = true;
    scrollToBottom();
}

function hideLoader() {
    typingIndicator.classList.add('d-none');
    sendButton.disabled = false;
}

function appendMessage(role, text) {
    const bubble = document.createElement('div');
    bubble.classList.add('message-bubble', role);
    
    if (role === 'agent') {
        bubble.innerHTML = marked.parse(text);
    } else {
        bubble.textContent = text;
    }
    
    chatBox.appendChild(bubble);
    scrollToBottom();
}

function appendErrorBubble() {
    const bubble = document.createElement('div');
    bubble.classList.add('message-bubble', 'agent', 'border-danger', 'text-danger');
    bubble.style.background = 'rgba(220, 53, 69, 0.1)';
    bubble.innerHTML = '<strong><i class="bi bi-exclamation-octagon"></i> Connection Interrupted</strong><br>Failed to contact the booking agent. Please make sure the MCP and Agent services are active.';
    chatBox.appendChild(bubble);
    scrollToBottom();
}

async function sendMessage(event) {
    if (event) event.preventDefault();
    
    const message = inputField.value.trim();
    if (!message) return;
    
    appendMessage('user', message);
    inputField.value = '';
    
    showLoader();
    
    const requestPayload = {
        message: message,
        symptomSummary: symptomSummaryContext.value || ""
    };
    
    await sendRequest(requestPayload);
}

async function triggerInitialBooking(summary) {
    showLoader();
    
    const requestPayload = {
        message: "I would like to book an appointment based on my symptom screening.",
        symptomSummary: summary
    };
    
    // Render the initial context transition message in chat
    appendMessage('user', "I would like to book a doctor's appointment. Here is my symptom check summary:\n\n" + summary);
    
    await sendRequest(requestPayload);
}

async function sendRequest(payload) {
    try {
        const response = await fetch('/appointment/chat', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(payload)
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const data = await response.json();
        
        hideLoader();
        appendMessage('agent', data.response);
        
        // Check if booking was successful, redirect if so
        if (data.confirmed) {
            // Disable input to show completion
            inputField.disabled = true;
            sendButton.disabled = true;
            inputField.placeholder = "Booking confirmed! Redirecting...";
            
            // Redirect after 2.5 seconds so they can read the confirmation message
            setTimeout(() => {
                window.location.href = '/appointment/confirmation';
            }, 2500);
        }
        
    } catch (error) {
        console.error('Error contacting booking agent:', error);
        hideLoader();
        appendErrorBubble();
    }
}

async function triggerInitialBookingGreeting() {
    showLoader();
    try {
        const response = await fetch('/appointment/chat', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ message: "Initiate booking conversation" })
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const data = await response.json();
        hideLoader();
        appendMessage('agent', data.response);
    } catch (error) {
        console.error('Error fetching initial booking greeting:', error);
        hideLoader();
        appendErrorBubble();
    }
}

// Dom lifecycle triggers
window.addEventListener('DOMContentLoaded', () => {
    scrollToBottom();
    
    // Parse markdown for any existing pre-rendered chat history
    document.querySelectorAll('.message-bubble.agent').forEach(bubble => {
        const rawContent = bubble.innerHTML;
        if (!rawContent.includes('<p>') && !rawContent.includes('<strong>')) {
            bubble.innerHTML = marked.parse(rawContent);
        }
    });

    const summaryValue = symptomSummaryContext ? symptomSummaryContext.value : "";
    const bubbleCount = chatBox.querySelectorAll('.message-bubble').length;
    
    // If no prior chat history exists, trigger the appropriate initialization
    if (bubbleCount === 0) {
        if (summaryValue) {
            setTimeout(() => {
                triggerInitialBooking(summaryValue);
            }, 800);
        } else {
            setTimeout(() => {
                triggerInitialBookingGreeting();
            }, 300);
        }
    }
});
