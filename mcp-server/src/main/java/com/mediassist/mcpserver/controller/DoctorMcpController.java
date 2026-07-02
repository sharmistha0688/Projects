package com.mediassist.mcpserver.controller;

import com.mediassist.mcpserver.model.AvailableSlot;
import com.mediassist.mcpserver.model.Doctor;
import com.mediassist.mcpserver.service.DoctorService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DoctorMcpController {

    private final DoctorService doctorService;

    @Autowired
    public DoctorMcpController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    /**
     * Tool: search_doctors(speciality, location)
     * Search doctors from H2 DB and return doctor_id, doctor name, specialization, hospital and experience.
     */
    @Tool(description = "Search doctors by speciality (specialization) and location. Returns doctor details including id, name, specialization, hospital, location, and years of experience.")
    public List<Doctor> search_doctors(String speciality, String location) {
        return doctorService.searchDoctors(speciality, location);
    }

    /**
     * Tool: get_available_slots(doctor_id, appointment_date)
     * Return only available slots for the given doctor and date.
     */
    @Tool(description = "Retrieve all available appointment slots for a specific doctor by doctor ID and date (yyyy-MM-dd format). Returns only available slots.")
    public List<AvailableSlot> get_available_slots(Long doctor_id, String appointment_date) {
        return doctorService.getAvailableSlots(doctor_id, appointment_date);
    }

    /**
     * Tool: book_appointment(patientName, doctorId, date, slot)
     * Verify slot is available, mark as Booked, save the appointment, generate a unique confirmation ID, and return confirmation details.
     */
    @Tool(description = "Book an appointment. Verifies that the slot is available, marks the slot as booked, saves the appointment, generates a unique confirmation ID, and returns confirmation details. The slot argument can be the slot ID or the slot time (e.g. '10:00 AM'). Date must be in yyyy-MM-dd format.")
    public Map<String, Object> book_appointment(String patientName, Long doctorId, String date, String slot) {
        return doctorService.bookAppointment(patientName, doctorId, date, slot);
    }
}
