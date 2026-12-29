package com.belajar.bnirevive.utils;

import com.belajar.bnirevive.entity.ReactivationStatus;
import lombok.NoArgsConstructor;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@NoArgsConstructor
public class ReactivationStatusRules {

    private static final Map<ReactivationStatus, Set<ReactivationStatus>> ALLOWED = new EnumMap<>(ReactivationStatus.class);

    static {
        ALLOWED.put(ReactivationStatus.PENDING, EnumSet.of(
                ReactivationStatus.CONTACTED,
                ReactivationStatus.SCHEDULED,
                ReactivationStatus.COMPLETED,
                ReactivationStatus.FAILED,
                ReactivationStatus.CANCELLED
        ));

        ALLOWED.put(ReactivationStatus.CONTACTED, EnumSet.of(
                ReactivationStatus.SCHEDULED,
                ReactivationStatus.COMPLETED,
                ReactivationStatus.FAILED,
                ReactivationStatus.CANCELLED
        ));

        ALLOWED.put(ReactivationStatus.SCHEDULED, EnumSet.of(
                ReactivationStatus.COMPLETED,
                ReactivationStatus.FAILED,
                ReactivationStatus.CANCELLED
        ));

        ALLOWED.put(ReactivationStatus.COMPLETED, EnumSet.noneOf(ReactivationStatus.class));
        ALLOWED.put(ReactivationStatus.FAILED, EnumSet.noneOf(ReactivationStatus.class));
        ALLOWED.put(ReactivationStatus.CANCELLED, EnumSet.noneOf(ReactivationStatus.class));
    }

    public static boolean isAllowed(ReactivationStatus from, ReactivationStatus to){
        if (from == null || to == null) {
            return false;
        }

        Set<ReactivationStatus> allowed = ALLOWED.get(from);  // 1. get
        if (allowed == null) {                                 // 2. null check
            return false;
        }

        return allowed.contains(to);
    }

    public static boolean isTerminal(ReactivationStatus status) {
        if (status == null) {
            return false;
        }
        Set<ReactivationStatus> allowed = ALLOWED.get(status);
        return allowed != null && allowed.isEmpty();
    }
}
