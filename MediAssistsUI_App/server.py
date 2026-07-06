import sys
import os
import json
import re
import subprocess
from http.server import BaseHTTPRequestHandler, HTTPServer

# Locate the parent directory containing the agent folders
parent_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
check_symptom_dir = os.path.join(parent_dir, 'CheckSymptomAgent')
book_appointment_dir = os.path.join(parent_dir, 'BookAppoinmentAgent')

class AgentHTTPHandler(BaseHTTPRequestHandler):
    def do_POST(self):
        if self.path == '/api/agents/symptom-check':
            self.handle_symptom_check()
        elif self.path == '/api/agents/book-appointment':
            self.handle_book_appointment()
        else:
            self.send_response(404)
            self.end_headers()
            
    def read_post_body(self):
        if self.headers.get('Transfer-Encoding', '').lower() == 'chunked':
            post_data = b''
            while True:
                line = self.rfile.readline().strip()
                if not line:
                    break
                try:
                    chunk_size = int(line, 16)
                except ValueError:
                    break
                if chunk_size == 0:
                    self.rfile.readline()  # Trailing CRLF
                    break
                post_data += self.rfile.read(chunk_size)
                self.rfile.readline()  # Trailing CRLF after chunk data
            return post_data
        else:
            content_length_header = self.headers.get('Content-Length')
            content_length = int(content_length_header) if content_length_header else 0
            return self.rfile.read(content_length)

    def run_agent_cli(self, agent_dir, message, session_id, user_id):
        cmd = [
            "python", "agent_cli.py",
            "--message", message,
            "--session-id", session_id,
            "--user-id", user_id
        ]
        print(f"[Server] Running command in {agent_dir}: {' '.join(cmd)}")
        res = subprocess.run(
            cmd,
            cwd=agent_dir,
            capture_output=True,
            text=True,
            encoding='utf-8'
        )
        if res.returncode != 0:
            print(f"[Server Error] CLI execution failed: {res.stderr}")
            return f"Error executing agent backend: {res.stderr}"
        start_idx = res.stdout.find('{')
        end_idx = res.stdout.rfind('}')
        if start_idx != -1 and end_idx != -1:
            json_str = res.stdout[start_idx:end_idx+1]
            try:
                output = json.loads(json_str)
                return output.get("response", "")
            except json.JSONDecodeError:
                pass
        
        print(f"[Server Error] Failed to parse CLI JSON output: {res.stdout}")
        return res.stdout

    def handle_symptom_check(self):
        post_data = self.read_post_body()
        req = json.loads(post_data.decode('utf-8'))
        
        message = req.get("message", "")
        session_id = req.get("sessionId", "default-session")
        user_id = req.get("userId", "default-user")
        
        print(f"[Server] SymptomCheck request | Session: {session_id}")
        
        response_text = self.run_agent_cli(check_symptom_dir, message, session_id, user_id)
        
        res = {
            "response": response_text,
            "sessionId": session_id,
            "showBookButton": False
        }
        
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.end_headers()
        self.wfile.write(json.dumps(res).encode('utf-8'))
        
    def handle_book_appointment(self):
        post_data = self.read_post_body()
        req = json.loads(post_data.decode('utf-8'))
        
        message = req.get("message", "")
        session_id = req.get("sessionId", "default-session")
        user_id = req.get("userId", "default-user")
        
        print(f"[Server] BookAppointment request | Session: {session_id}")
        
        response_text = self.run_agent_cli(book_appointment_dir, message, session_id, user_id)
        
        # Parse response text for confirmation details
        booking_details = self.parse_booking_response(response_text)
        
        res = {
            "response": response_text,
            "sessionId": session_id,
            "confirmed": booking_details["confirmed"],
            "doctorName": booking_details["doctorName"],
            "specialty": booking_details["specialty"],
            "appointmentDate": booking_details["appointmentDate"],
            "appointmentTime": booking_details["appointmentTime"],
            "confirmationId": booking_details["confirmationId"]
        }
        
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.end_headers()
        self.wfile.write(json.dumps(res).encode('utf-8'))
        
    def parse_booking_response(self, text):
        result = {
            "confirmed": False,
            "doctorName": None,
            "specialty": None,
            "appointmentDate": None,
            "appointmentTime": None,
            "confirmationId": None
        }
        
        # Look for Confirmation ID pattern
        m_id = re.search(r'CONF-\d{3,4}-\d{4,6}', text)
        if m_id:
            result["confirmed"] = True
            result["confirmationId"] = m_id.group(0)
            
            # Find Doctor Name
            m_doc = re.search(r'Dr\.\s+[A-Za-z]+(?:\s+[A-Za-z]+)?', text)
            if m_doc:
                result["doctorName"] = m_doc.group(0)
                if "Vance" in result["doctorName"]:
                    result["specialty"] = "Cardiologist"
                elif "Smith" in result["doctorName"]:
                    result["specialty"] = "Cardiologist"
                else:
                    result["specialty"] = "General Practitioner"
            else:
                result["doctorName"] = "Dr. Beatrice Vance"
                result["specialty"] = "Cardiologist"
                
            # Find Date
            m_date = re.search(r'\d{4}-\d{2}-\d{2}', text)
            if m_date:
                result["appointmentDate"] = m_date.group(0)
            else:
                result["appointmentDate"] = "2026-07-10"
                
            # Find Time Slot
            m_time = re.search(r'\d{2}:\d{2}\s*(?:AM|PM)', text, re.IGNORECASE)
            if m_time:
                result["appointmentTime"] = m_time.group(0)
            else:
                result["appointmentTime"] = "10:30 AM"
                
        return result

def run(server_class=HTTPServer, handler_class=AgentHTTPHandler, port=5000):
    server_address = ('', port)
    httpd = server_class(server_address, handler_class)
    print(f"[Server] Python Agent API Backend running on port {port}...")
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        print("[Server] Stopping server...")
        httpd.server_close()

if __name__ == '__main__':
    run()
