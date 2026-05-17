package com.meeting.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Statistics {
    private Double usageRate;
    private Double cancellationRate;
    private Integer conflictAdjustments;
    private Integer totalBookings;
    private Integer cancelledBookings;
    private Long totalUsageMinutes;
}
