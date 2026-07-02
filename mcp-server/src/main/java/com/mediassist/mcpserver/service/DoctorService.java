package com.mediassist.mcpserver.service;

import com.mediassist.mcpserver.model.Appointment;
import com.mediassist.mcpserver.model.AvailableSlot;
import com.mediassist.mcpserver.model.Doctor;
import com.mediassist.mcpserver.repository.AppointmentRepository;
import com.mediassist.mcpserver.repository.AvailableSlotRepository;
import com.mediassist.mcpserver.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AvailableSlotRepository availableSlotRepository;
    private final AppointmentRepository appointmentRepository;

    @Autowired
    public DoctorService(DoctorRepository doctorRepository,
                         AvailableSlotRepository availableSlotRepository,
                         AppointmentRepository appointmentRepository) {
        this.doctorRepository = doctorRepository;
        this.availableSlotRepository = availableSlotRepository;
        this.appointmentRepository = appointmentRepository;
    }

    /**
     * Search doctors by speciality (specialization) and location.
     */
    public List<Doctor> searchDoctors(String speciality, String location) {
        String specQuery = speciality == null ? "" : speciality.trim();
        String locQuery = location == null ? "" : location.trim();
        return doctorRepository.findBySpecializationContainingIgnoreCaseAndLocationContainingIgnoreCase(specQuery, locQuery);
    }

    /**
     * Get available slots for a given doctor and date.
     */
    public List<AvailableSlot> getAvailableSlots(Long doctorId, String appointmentDateStr) {
        LocalDate date = parseDate(appointmentDateStr);
        return availableSlotRepository.findByDoctorIdAndAppointmentDateAndStatusIgnoreCase(doctorId, date, "Available");
    }

    /**
     * Book an appointment.
     */
    @Transactional
    public Map<String, Object> bookAppointment(String patientName, Long doctorId, String dateStr, String slotInput) {
        // 1. Verify doctor exists
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor with ID " + doctorId + " not found."));

        LocalDate date = parseDate(dateStr);
        String slotClean = slotInput == null ? "" : slotInput.trim();

        // 2. Find and verify available slot
        AvailableSlot slot = findAvailableSlot(doctorId, date, slotClean)
                .orElseThrow(() -> new IllegalStateException("Requested slot is either not available or does not exist."));

        // 3. Mark slot as Booked
        slot.setStatus("Booked");
        availableSlotRepository.save(slot);

        // 4. Generate unique confirmation ID
        String confirmationId = "CONF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // 5. Save the appointment into H2 database
        Appointment appointment = new Appointment(
                confirmationId,
                patientName,
                doctorId,
                date,
                slot.getAppointmentTime(),
                LocalDateTime.now()
        );
        appointment = appointmentRepository.save(appointment);

        // 6. Return confirmation details
        Map<String, Object> confirmation = new HashMap<>();
        confirmation.put("appointmentId", appointment.getAppointmentId());
        confirmation.put("confirmationId", appointment.getConfirmationId());
        confirmation.put("patientName", appointment.getPatientName());
        confirmation.put("doctorId", doctor.getDoctorId());
        confirmation.put("doctorName", doctor.getDoctorName());
        confirmation.put("specialization", doctor.getSpecialization());
        confirmation.put("hospital", doctor.getHospital());
        confirmation.put("location", doctor.getLocation());
        confirmation.put("appointmentDate", appointment.getAppointmentDate().toString());
        confirmation.put("appointmentTime", appointment.getAppointmentTime());
        confirmation.put("bookingTimestamp", appointment.getBookingTimestamp().toString());
        confirmation.put("status", "Confirmed");

        return confirmation;
    }

    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            throw new IllegalArgumentException("Date string must not be empty.");
        }
        
        String cleanDate = dateStr.trim();
        
        // Supported date formats
        String[] formats = {"yyyy-MM-dd", "yyyy/MM/dd", "d-M-yyyy", "d/M/yyyy"};
        for (String format : formats) {
            try {
                return LocalDate.parse(cleanDate, DateTimeFormatter.ofPattern(format));
            } catch (DateTimeParseException e) {
                // Keep trying other formats
            }
        }
        
        throw new IllegalArgumentException("Invalid date format: '" + dateStr + "'. Supported formats are: yyyy-MM-dd");
    }

    private Optional<AvailableSlot> findAvailableSlot(Long doctorId, LocalDate date, String slotInput) {
        // Try finding by slotId if input is a numeric ID
        try {
            Long slotId = Long.parseLong(slotInput);
            Optional<AvailableSlot> slotOpt = availableSlotRepository.findBySlotIdAndStatusIgnoreCase(slotId, "Available");
            if (slotOpt.isPresent() && slotOpt.get().getDoctorId().equals(doctorId) && slotOpt.get().getAppointmentDate().equals(date)) {
                return slotOpt;
            }
        } catch (NumberFormatException e) {
            // Not a numeric ID, treat as time string
        }

        // Search by doctor, date, and time string
        return availableSlotRepository.findByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusIgnoreCase(
                doctorId, date, slotInput, "Available");
    }
}
