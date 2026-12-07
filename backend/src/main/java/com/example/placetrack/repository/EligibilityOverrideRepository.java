package com.example.placetrack.repository;
import com.example.placetrack.model.entity.EligibilityOverride;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface EligibilityOverrideRepository extends JpaRepository<EligibilityOverride, Long> {
    Optional<EligibilityOverride> findByDriveIdAndStudentId(Long driveId, Long studentId);
}
