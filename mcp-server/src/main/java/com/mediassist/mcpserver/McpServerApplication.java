package com.mediassist.mcpserver;

import com.mediassist.mcpserver.model.AvailableSlot;
import com.mediassist.mcpserver.model.Doctor;
import com.mediassist.mcpserver.repository.AvailableSlotRepository;
import com.mediassist.mcpserver.repository.DoctorRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import org.springframework.context.ApplicationContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@SpringBootApplication
public class McpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpServerApplication.class, args);
    }

    /**
     * Initialize the H2 database with doctors and slots.
     */
    @Bean
    public ApplicationRunner initDatabase(DoctorRepository doctorRepository,
                                          AvailableSlotRepository availableSlotRepository,
                                          ApplicationContext ctx) {
        return args -> {
            System.out.println("====== REGISTERED MCP & ROUTER BEANS ======");
            Arrays.stream(ctx.getBeanDefinitionNames())
                .filter(name -> {
                    String lower = name.toLowerCase();
                    return lower.contains("mcp") || lower.contains("router") || 
                           lower.contains("sse") || lower.contains("transport") || 
                           lower.contains("server") || lower.contains("web");
                })
                .forEach(name -> System.out.println("Bean: " + name + " -> " + ctx.getBean(name).getClass().getName()));
            System.out.println("===========================================");


            // 1. Populate Doctors
            List<Doctor> doctors = new ArrayList<>();
            doctors.add(new Doctor("Dr. John Doe", "Cardiology", "Metropolitan Heart Institute", "New York", 15));
            doctors.add(new Doctor("Dr. Jane Smith", "Pediatrics", "St. Jude Children Hospital", "Chicago", 10));
            doctors.add(new Doctor("Dr. Alice Johnson", "Dermatology", "Skin Care Clinic", "Los Angeles", 8));
            doctors.add(new Doctor("Dr. Robert Lee", "Cardiology", "Cardio Care Center", "New York", 12));
            doctors.add(new Doctor("Dr. Sarah Patel", "Neurology", "Brain & Spine Center", "Chicago", 14));
            
            doctors = doctorRepository.saveAll(doctors);
            System.out.println("Populated " + doctors.size() + " doctors in H2 DB.");

            // 2. Populate Available Slots for each doctor for the next 5 days
            List<AvailableSlot> slots = new ArrayList<>();
            LocalDate today = LocalDate.now();

            String[] timeSlots = {"09:00 AM", "10:30 AM", "11:00 AM", "01:30 PM", "03:00 PM", "04:30 PM"};

            for (Doctor doc : doctors) {
                // Let's create slots for today and the next 4 days
                for (int dayOffset = 0; dayOffset < 5; dayOffset++) {
                    LocalDate date = today.plusDays(dayOffset);
                    
                    // Assign alternate time slots to doctors to simulate varying schedules
                    int slotStartIndex = (int) (doc.getDoctorId() % 2);
                    for (int i = slotStartIndex; i < timeSlots.length; i += 2) {
                        slots.add(new AvailableSlot(doc.getDoctorId(), date, timeSlots[i], "Available"));
                    }
                }
            }

            availableSlotRepository.saveAll(slots);
            System.out.println("Populated " + slots.size() + " available appointment slots in H2 DB.");
        };
    }
}
