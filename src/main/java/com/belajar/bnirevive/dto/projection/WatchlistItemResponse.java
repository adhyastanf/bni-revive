package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.ReactivationStatus;
import com.belajar.bnirevive.entity.MerchantStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WatchlistItemResponse {
    private Long merchantId;
    private String merchantCode;
    private String merchantName;
    private String branchName;
    private String categoryName;
    private MerchantStatus merchantStatus;
    private Integer currentCycleNumber;
    private Long inactiveDays;
    private Long assignedEmployeeId;
    private String assignedEmployeeName;
    private LocalDateTime dormantSince;
    private ReactivationStatus followUpStatus;
    private LocalDateTime followUpAt;
    private Long reactivationId;
}
