package com.meeting.service;

import com.meeting.dto.Result;
import com.meeting.entity.Booking;
import com.meeting.entity.BookingStatus;
import com.meeting.entity.Statistics;
import com.meeting.storage.InMemoryStorage;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class StatisticsService {

    public Result<Statistics> getStatistics() {
        Statistics stats = new Statistics();
        
        int totalBookings = InMemoryStorage.BOOKINGS.size();
        int cancelledBookings = 0;
        long totalUsageMinutes = 0;
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime monthAgo = now.minusMonths(1);
        
        for (Booking booking : InMemoryStorage.BOOKINGS.values()) {
            if (booking.getStatus() == BookingStatus.CANCELLED) {
                cancelledBookings++;
            }
            if (booking.getStatus() == BookingStatus.CONFIRMED || booking.getStatus() == BookingStatus.COMPLETED) {
                Duration duration = Duration.between(booking.getStartTime(), booking.getEndTime());
                totalUsageMinutes += duration.toMinutes();
            }
        }
        
        long totalAvailableMinutes = InMemoryStorage.ROOMS.size() * 30L * 8L * 60L;
        double usageRate = totalAvailableMinutes > 0 ? (double) totalUsageMinutes / totalAvailableMinutes * 100 : 0;
        double cancellationRate = totalBookings > 0 ? (double) cancelledBookings / totalBookings * 100 : 0;
        
        stats.setTotalBookings(totalBookings);
        stats.setCancelledBookings(cancelledBookings);
        stats.setTotalUsageMinutes(totalUsageMinutes);
        stats.setUsageRate(Math.round(usageRate * 100.0) / 100.0);
        stats.setCancellationRate(Math.round(cancellationRate * 100.0) / 100.0);
        stats.setConflictAdjustments(InMemoryStorage.conflictAdjustmentCount);
        
        return Result.success(stats);
    }
}
