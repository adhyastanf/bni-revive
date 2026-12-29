package com.belajar.bnirevive.dto.projection;

import com.belajar.bnirevive.entity.ReactivationStatus;

public interface ReactivationStatusCountProjection {
    ReactivationStatus getStatus();
    Long getCount();
}
