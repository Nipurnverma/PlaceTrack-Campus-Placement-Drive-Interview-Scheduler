package com.example.placetrack.repository;
import com.example.placetrack.model.entity.InterviewSlot;
import com.example.placetrack.model.enums.SlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InterviewSlotRepository extends JpaRepository<InterviewSlot, Long> {
    @Query("select s from InterviewSlot s join fetch s.application a join fetch a.student st join fetch a.drive d join fetch d.company join fetch s.panelist p join fetch s.round r where (:roundId is null or r.id = :roundId) and (:studentId is null or st.id = :studentId) order by s.startAt")
    List<InterviewSlot> search(@Param("roundId") Long roundId, @Param("studentId") Long studentId);

    @Query("select s from InterviewSlot s join fetch s.application a join fetch a.student join fetch a.drive d join fetch d.company join fetch s.panelist join fetch s.round where a.id = :applicationId and s.status = :status order by s.startAt")
    List<InterviewSlot> findForApplication(@Param("applicationId") Long applicationId, @Param("status") SlotStatus status);

    @Query("select (count(s) > 0) from InterviewSlot s where s.status <> :cancelled and s.panelist.id = :panelistId and s.startAt < :endAt and :startAt < s.endAt and (:excludeId is null or s.id <> :excludeId)")
    boolean hasPanelistOverlap(@Param("panelistId") Long panelistId, @Param("startAt") LocalDateTime startAt,
                               @Param("endAt") LocalDateTime endAt, @Param("excludeId") Long excludeId,
                               @Param("cancelled") SlotStatus cancelled);

    @Query("select (count(s) > 0) from InterviewSlot s where s.status <> :cancelled and s.application.student.id = :studentId and s.startAt < :endAt and :startAt < s.endAt and (:excludeId is null or s.id <> :excludeId)")
    boolean hasStudentOverlap(@Param("studentId") Long studentId, @Param("startAt") LocalDateTime startAt,
                              @Param("endAt") LocalDateTime endAt, @Param("excludeId") Long excludeId,
                              @Param("cancelled") SlotStatus cancelled);
}
