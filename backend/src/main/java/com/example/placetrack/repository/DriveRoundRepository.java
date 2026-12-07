package com.example.placetrack.repository;
import com.example.placetrack.model.entity.DriveRound;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface DriveRoundRepository extends JpaRepository<DriveRound, Long> {
    List<DriveRound> findByDriveIdOrderByRoundNo(Long driveId);
}
