package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.InactiveReason;
import com.belajar.bnirevive.entity.ReactivationStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ReactivationCreateRequest(
        @NotNull Long merchantId,
        InactiveReason inactiveReason,
        @Size(max = 255) String actionTaken,
        @FutureOrPresent LocalDateTime followUpAt,
        ReactivationStatus status,
        @Size(max = 500) String notes
        ) {
}
