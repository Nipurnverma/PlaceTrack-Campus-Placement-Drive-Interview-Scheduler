package com.example.placetrack.repository;
import com.example.placetrack.model.entity.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByRollNoIgnoreCase(String rollNo);
    List<StudentProfile> findByBranchIgnoreCase(String branch);
}
