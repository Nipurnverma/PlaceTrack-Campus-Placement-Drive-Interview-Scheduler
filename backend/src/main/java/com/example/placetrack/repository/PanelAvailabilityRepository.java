package com.example.placetrack.repository;
import com.example.placetrack.model.entity.PanelAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PanelAvailabilityRepository extends JpaRepository<PanelAvailability, Long> {
    List<PanelAvailability> findByRoundIdOrderByAvailableFrom(Long roundId);
    List<PanelAvailability> findByRoundIdAndPanelistIdOrderByAvailableFrom(Long roundId, Long panelistId);
}
