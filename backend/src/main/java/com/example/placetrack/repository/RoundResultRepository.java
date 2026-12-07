package com.example.placetrack.repository;
import com.example.placetrack.model.entity.RoundResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface RoundResultRepository extends JpaRepository<RoundResult, Long> {
    List<RoundResult> findByRoundIdAndPublishedFalse(Long roundId);
    Optional<RoundResult> findByApplicationIdAndRoundId(Long applicationId, Long roundId);
    List<RoundResult> findByRoundIdAndPublishedTrue(Long roundId);
    boolean existsByApplicationId(Long applicationId);
    @Query("select r from RoundResult r join fetch r.round where r.application.id = :applicationId and r.published = true order by r.round.roundNo desc")
    List<RoundResult> findPublishedForApplication(@Param("applicationId") Long applicationId);
    @Query("select r from RoundResult r join fetch r.round where r.application.id = :applicationId and r.published = false order by r.round.roundNo desc")
    List<RoundResult> findDraftForApplication(@Param("applicationId") Long applicationId);
}
