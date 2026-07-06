const chatBox = document.getElementById('chat-messages-box');
const chatForm = document.getElementById('chat-form');
const inputField = document.getElementById('user-input-field');
const typingIndicator = document.getElementById('typing-indicator');
const bookingHandoff = document.getElementById('booking-handoff-container');
const sendButton = document.getElementById('send-button');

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
        // Parse markdown for agent replies
        bubble.innerHTML = marked.parse(text);
    } else {
        // Safe escape for user inputs
        bubble.textContent = text;
    }
    
    chatBox.appendChild(bubble);
    scrollToBottom();
}

function appendErrorBubble() {
    const bubble = document.createElement('div');
    bubble.classList.add('message-bubble', 'agent', 'border-danger', 'text-danger');
    bubble.style.background = 'rgba(220, 53, 69, 0.1)';
    bubble.innerHTML = '<strong><i class="bi bi-exclamation-octagon"></i> Communication Error</strong><br>Failed to connect to the Symptom Checker agent. Please check if the services are running and try again.';
    chatBox.appendChild(bubble);
    scrollToBottom();
}

async function sendMessage(event) {
    if (event) event.preventDefault();
    
    const message = inputField.value.trim();
    if (!message) return;
    
    // Append user message immediately
    appendMessage('user', message);
    inputField.value = '';
    
    showLoader();
    
    try {
        const response = await fetch('/symptom-check/chat', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ message: message })
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const data = await response.json();
        
        hideLoader();
        appendMessage('agent', data.response);
        
        // If agent recommends appointment, show handoff button
        if (data.showBookButton) {
            if (bookingHandoff) bookingHandoff.classList.remove('d-none');
            
            // Also append a card directly inside the chat window
            const ctaCard = document.createElement('div');
            ctaCard.className = 'message-bubble agent border-primary border-opacity-25 w-100 text-center py-4 px-3 mb-3 animate__animated animate__fadeIn';
            ctaCard.style.background = 'rgba(59, 130, 246, 0.05)';
            ctaCard.style.maxWidth = '100%';
            ctaCard.innerHTML = `
                <h5 class="text-white mb-2"><i class="bi bi-file-medical text-info me-2"></i>Symptom Check Complete</h5>
                <p class="text-muted small mb-3">Based on your assessment, a doctor visit is recommended. Transfer details and schedule your appointment now.</p>
                <a href="/appointment" class="btn btn-purple-glow pulsing-booking-btn px-5 rounded-pill">
                    <i class="bi bi-calendar-event me-2"></i> Book Appointment Now
                </a>
            `;
            chatBox.appendChild(ctaCard);
            scrollToBottom();
        }
        
    } catch (error) {
        console.error('Error contacting agent:', error);
        hideLoader();
        appendErrorBubble();
    }
}

async function triggerInitialSymptomGreeting() {
    showLoader();
    try {
        const response = await fetch('/symptom-check/chat', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ message: "Initiate symptom checking conversation" })
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const data = await response.json();
        hideLoader();
        appendMessage('agent', data.response);
    } catch (error) {
        console.error('Error fetching initial greeting:', error);
        hideLoader();
        appendErrorBubble();
    }
}

// Ensure the chat panel scrolls to the bottom on page load (e.g. if rendering session history)
window.addEventListener('DOMContentLoaded', () => {
    scrollToBottom();
    // Parse markdown for any existing pre-rendered chat history
    document.querySelectorAll('.message-bubble.agent').forEach(bubble => {
        const rawContent = bubble.innerHTML;
        // Only run marked if it doesn't already contain parsed tags (like p, strong)
        if (!rawContent.includes('<p>') && !rawContent.includes('<strong>')) {
            bubble.innerHTML = marked.parse(rawContent);
        }
    });
    
    // Check if we need to load the initial greeting
    const bubbleCount = chatBox.querySelectorAll('.message-bubble').length;
    if (bubbleCount === 0) {
        setTimeout(() => {
            triggerInitialSymptomGreeting();
        }, 300);
    }
    
    scrollToBottom();
});
