package com.civicpulse.issue;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.time.ZoneOffset;

/**
 * Concurrency-safe tracking ID generator backed by pessimistic row locking on tracking_sequences.
 */
@Service
public class TrackingIdGenerator {

    private final TrackingSequenceRepository trackingSequenceRepository;

    public TrackingIdGenerator(TrackingSequenceRepository trackingSequenceRepository) {
        this.trackingSequenceRepository = trackingSequenceRepository;
    }

    @Transactional
    public String nextTrackingId() {
        int currentYear = Year.now(ZoneOffset.UTC).getValue();
        TrackingSequence seq = trackingSequenceRepository.findBySeqYearForUpdate(currentYear)
                .orElseGet(() -> trackingSequenceRepository.saveAndFlush(new TrackingSequence(currentYear, 1L)));

        long value = seq.getNextVal();
        seq.setNextVal(value + 1L);
        trackingSequenceRepository.save(seq);
        return String.format("CP-%d-%06d", currentYear, value);
    }
}
