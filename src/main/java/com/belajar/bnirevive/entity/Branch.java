package com.belajar.bnirevive.entity;

import jakarta.persistence.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "BRANCH")
public class Branch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BRANCH_ID", nullable = false)
    private Long id;

    @Size(max = 10)
    @NotNull
    @Column(name = "BRANCH_CODE", nullable = false, length = 10)
    private String branchCode;

    @Size(max = 100)
    @NotNull
    @Column(name = "BRANCH_NAME", nullable = false, length = 100)
    private String branchName;

    @Size(max = 100)
    @Column(name = "CITY", length = 100)
    private String city;

    @Size(max = 255)
    @Column(name = "ADDRESS")
    private String address;

    @CreatedDate
    @NotNull
    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;


}
