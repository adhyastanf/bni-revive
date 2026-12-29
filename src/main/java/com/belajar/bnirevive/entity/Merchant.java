package com.belajar.bnirevive.entity;

import jakarta.persistence.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "MERCHANT")
public class Merchant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "MERCHANT_ID", nullable = false)
    private Long merchantId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.RESTRICT)
    @JoinColumn(name = "BRANCH_ID", nullable = false)
    private Branch branch;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.RESTRICT)
    @JoinColumn(name = "CATEGORY_ID", nullable = false)
    private MerchantCategory category;

    @Size(max = 30)
    @NotNull
    @Column(name = "MERCHANT_CODE", nullable = false, length = 30)
    private String merchantCode;

    @Size(max = 100)
    @NotNull
    @Column(name = "MERCHANT_NAME", nullable = false, length = 100)
    private String merchantName;

    @NotNull
    @Column(name = "REGISTERED_AT", nullable = false)
    private LocalDate registeredAt;

    @Size(max = 255)
    @Column(name = "ADDRESS")
    private String address;

    @Size(max = 20)
    @Column(name = "PHONE", length = 20)
    private String phone;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "MERCHANT_STATUS", nullable = false, length = 20)
    private MerchantStatus merchantStatus;

    @CreatedDate
    @NotNull
    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "UPDATED_AT")
    private LocalDateTime updatedAt;

    @Column(name = "LAST_SUCCESS_TRANSACTION_AT")
    private LocalDateTime lastSuccessTransactionAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.RESTRICT)
    @JoinColumn(name = "ASSIGNED_EMPLOYEE_ID")
    private Employee assignedEmployee;

    @NotNull
    @ColumnDefault("0")
    @Column(name = "CURRENT_CYCLE_NUMBER", nullable = false)
    private Integer currentCycleNumber;

    @Size(max = 50)
    @Column(name = "USERNAME", unique = true, length = 50)
    private String username;

    @Size(max = 255)
    @Column(name = "PASSWORD_HASH")
    private String passwordHash;

    @NotNull
    @ColumnDefault("'Y'")
    @Convert(converter = BooleanYnConverter.class)
    @Column(name = "IS_ACTIVE", nullable = false)
    private Boolean isActive;


}
