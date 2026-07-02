package com.mediassist.mcpserver;

import com.mediassist.mcpserver.model.AvailableSlot;
import com.mediassist.mcpserver.model.Doctor;
import com.mediassist.mcpserver.service.DoctorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class McpServerApplicationTests {

    @Autowired
    private DoctorService doctorService;

    @Test
    void contextLoads() {
        assertNotNull(doctorService);
    }

    @Test
    void testSearchDoctors() {
        // Search for Cardiology in New York (should return John Doe and Robert Lee)
        List<Doctor> doctors = doctorService.searchDoctors("Cardiology", "New York");
        
        assertNotNull(doctors);
        assertEquals(2, doctors.size(), "Should find 2 cardiologists in New York");
        assertTrue(doctors.stream().anyMatch(d -> d.getDoctorName().equals("Dr. John Doe")));
        assertTrue(doctors.stream().anyMatch(d -> d.getDoctorName().equals("Dr. Robert Lee")));
        
        // Search with non-existent specialization
        List<Doctor> emptyList = doctorService.searchDoctors("QuantumPhysics", "Chicago");
        assertTrue(emptyList.isEmpty(), "Should return empty list for unknown specialization");
    }

    @Test
    void testGetAvailableSlots() {
        // Query doctor 1 for today
        String todayStr = LocalDate.now().toString();
        List<AvailableSlot> slots = doctorService.getAvailableSlots(1L, todayStr);
        
        assertNotNull(slots);
        assertFalse(slots.isEmpty(), "Doctor 1 should have slots populated for today");
        
        for (AvailableSlot slot : slots) {
            assertEquals(1L, slot.getDoctorId());
            assertEquals("Available", slot.getStatus());
        }
    }

    @Test
    void testBookAppointmentSuccessAndDoubleBooking() {
        String tomorrowStr = LocalDate.now().plusDays(1).toString();
        
        // 1. Get a slot to book for doctor 2
        List<AvailableSlot> slots = doctorService.getAvailableSlots(2L, tomorrowStr);
        assertFalse(slots.isEmpty(), "Doctor 2 should have available slots for tomorrow");
        AvailableSlot targetSlot = slots.get(0);
        String slotTime = targetSlot.getAppointmentTime();

        // 2. Book appointment
        Map<String, Object> confirmation = doctorService.bookAppointment(
                "Alice Wonder", 2L, tomorrowStr, slotTime);

        assertNotNull(confirmation);
        assertEquals("Confirmed", confirmation.get("status"));
        assertNotNull(confirmation.get("confirmationId"));
        assertEquals("Dr. Jane Smith", confirmation.get("doctorName"));
        assertEquals("Alice Wonder", confirmation.get("patientName"));
        assertEquals(slotTime, confirmation.get("appointmentTime"));

        // 3. Verify slot is now Booked (i.e. no longer returned in available slots list)
        List<AvailableSlot> updatedSlots = doctorService.getAvailableSlots(2L, tomorrowStr);
        assertFalse(updatedSlots.stream().anyMatch(s -> s.getSlotId().equals(targetSlot.getSlotId())),
                "Booked slot should not be listed as available");

        // 4. Try to book the same slot again (should fail)
        assertThrows(IllegalStateException.class, () -> {
            doctorService.bookAppointment("Bob Builder", 2L, tomorrowStr, slotTime);
        }, "Should throw IllegalStateException when slot is already booked");
    }
}
