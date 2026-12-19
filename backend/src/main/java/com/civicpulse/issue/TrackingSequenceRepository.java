package com.civicpulse.issue;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TrackingSequenceRepository extends JpaRepository<TrackingSequence, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ts FROM TrackingSequence ts WHERE ts.seqYear = :year")
    Optional<TrackingSequence> findBySeqYearForUpdate(@Param("year") Integer year);
}
