package com.belajar.bnirevive.dto.projection;

public record DormantByBranchResponse(
        Long branchId,
        String branchName,
        Long dormantCount
) {}
