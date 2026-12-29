package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.InactiveReason;
import com.belajar.bnirevive.entity.ReactivationStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ReactivationUpdateRequest(
        ReactivationStatus status,        // opsional
        @Size(max = 255) String actionTaken,   // opsional, kalau ada tidak blank (cek service)
        @FutureOrPresent LocalDateTime followUpAt, // opsional
        @Size(max = 500) String notes,    // opsional, wajib kondisional saat CANCELLED (cek service)
        InactiveReason inactiveReason
) {
}
