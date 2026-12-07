package com.example.placetrack.repository;
import com.example.placetrack.model.entity.PlacementApplication;
import com.example.placetrack.model.enums.ApplicationStage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface PlacementApplicationRepository extends JpaRepository<PlacementApplication, Long> {
    boolean existsByDriveIdAndStudentId(Long driveId, Long studentId);
    Optional<PlacementApplication> findByDriveIdAndStudentId(Long driveId, Long studentId);
    @EntityGraph(attributePaths = {"drive", "drive.company", "drive.rounds", "student", "student.company", "currentRound"})
    List<PlacementApplication> findByDriveIdOrderByAppliedAtAsc(Long driveId);
    @EntityGraph(attributePaths = {"drive", "drive.company", "currentRound", "student"})
    List<PlacementApplication> findByStudentIdOrderByAppliedAtDesc(Long studentId);
    List<PlacementApplication> findByStage(ApplicationStage stage);
    long countByDriveId(Long driveId);
    long countByDriveIdAndStage(Long driveId, ApplicationStage stage);
}
