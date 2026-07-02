package com.mediassist.mcpserver.repository;

import com.mediassist.mcpserver.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    
    // Case-insensitive search by specialization and location
    List<Doctor> findBySpecializationContainingIgnoreCaseAndLocationContainingIgnoreCase(
            String specialization, String location);
}
