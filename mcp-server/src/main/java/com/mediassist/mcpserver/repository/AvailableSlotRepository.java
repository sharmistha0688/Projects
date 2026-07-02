package com.mediassist.mcpserver.repository;

import com.mediassist.mcpserver.model.AvailableSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AvailableSlotRepository extends JpaRepository<AvailableSlot, Long> {

    // Find slots for a doctor on a specific date with a given status (e.g. "Available")
    List<AvailableSlot> findByDoctorIdAndAppointmentDateAndStatusIgnoreCase(
            Long doctorId, LocalDate appointmentDate, String status);

    // Find a slot by doctor, date, time and status (e.g., to book by time string)
    Optional<AvailableSlot> findByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusIgnoreCase(
            Long doctorId, LocalDate appointmentDate, String appointmentTime, String status);

    // Find a slot by slotId and status (e.g., to book by slotId)
    Optional<AvailableSlot> findBySlotIdAndStatusIgnoreCase(Long slotId, String status);
}
