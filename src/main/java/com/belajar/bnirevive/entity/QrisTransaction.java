package com.belajar.bnirevive.entity;

import jakarta.persistence.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "QRIS_TRANSACTION")
public class QrisTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TRANSACTION_ID", nullable = false)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.RESTRICT)
    @JoinColumn(name = "MERCHANT_ID", nullable = false)
    private Merchant merchant;

    @Size(max = 50)
    @NotNull
    @Column(name = "TRANSACTION_REF", nullable = false, length = 50)
    private String transactionRef;

    @NotNull
    @Column(name = "TRANSACTION_AMOUNT", nullable = false, precision = 15, scale = 2)
    private BigDecimal transactionAmount;

    @NotNull
    @Column(name = "TRANSACTION_AT", nullable = false)
    private LocalDateTime transactionAt;

    @Size(max = 20)
    @NotNull
    @Column(name = "TRANSACTION_STATUS", nullable = false, length = 20)
    private String transactionStatus;

    @Size(max = 30)
    @Column(name = "CHANNEL", length = 30)
    private String channel;

    @CreatedDate
    @NotNull
    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt;


}
