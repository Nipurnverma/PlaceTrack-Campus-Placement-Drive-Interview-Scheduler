package com.example.placetrack.repository;
import com.example.placetrack.model.entity.Drive;
import com.example.placetrack.model.enums.DriveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface DriveRepository extends JpaRepository<Drive, Long> {
    List<Drive> findByStatusOrderByDeadlineAsc(DriveStatus status);
}
