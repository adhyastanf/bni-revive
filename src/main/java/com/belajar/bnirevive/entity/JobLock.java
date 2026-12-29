package com.belajar.bnirevive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "JOB_LOCK")
public class JobLock {
    @Id
    @Size(max = 100)
    @Column(name = "JOB_NAME", nullable = false, length = 100)
    private String jobName;

    @Column(name = "LOCKED_AT")
    private LocalDateTime lockedAt;


}
