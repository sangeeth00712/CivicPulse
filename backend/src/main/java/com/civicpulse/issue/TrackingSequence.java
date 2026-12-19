package com.civicpulse.issue;

import jakarta.persistence.*;

@Entity
@Table(name = "tracking_sequences")
public class TrackingSequence {

    @Id
    @Column(name = "seq_year")
    private Integer seqYear;

    @Column(name = "next_val", nullable = false)
    private Long nextVal;

    public TrackingSequence() {}

    public TrackingSequence(Integer seqYear, Long nextVal) {
        this.seqYear = seqYear;
        this.nextVal = nextVal;
    }

    public Integer getSeqYear() { return seqYear; }
    public void setSeqYear(Integer seqYear) { this.seqYear = seqYear; }
    public Long getNextVal() { return nextVal; }
    public void setNextVal(Long nextVal) { this.nextVal = nextVal; }
}
