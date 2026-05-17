package com.meeting.service;

import com.meeting.dto.ReminderDTO;
import com.meeting.entity.Booking;
import com.meeting.entity.BookingStatus;
import com.meeting.storage.InMemoryStorage;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ScheduledTaskService {

    private final List<ReminderDTO> reminders = new ArrayList<>();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Scheduled(fixedRate = 60000)
    public void checkUpcomingMeetings() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reminderTime = now.plusMinutes(30);

        for (Booking booking : InMemoryStorage.BOOKINGS.values()) {
            if (booking.getStatus() != BookingStatus.CONFIRMED) continue;
            if (!booking.getNeedReminder()) continue;
            
            if (booking.getStartTime().isAfter(now) && booking.getStartTime().isBefore(reminderTime)) {
                boolean exists = reminders.stream()
                    .anyMatch(r -> r.getBookingId().equals(String.valueOf(booking.getId())) 
                        && r.getType().equals("UPCOMING"));
                
                if (!exists) {
                    ReminderDTO reminder = new ReminderDTO();
                    reminder.setType("UPCOMING");
                    reminder.setLevel("warning");
                    reminder.setTitle("会议即将开始");
                    reminder.setMessage(String.format("会议 '%s' 将在30分钟后开始，请 %s 确认是否正常召开",
                        booking.getTitle(), booking.getOrganizer()));
                    reminder.setRoomName(booking.getRoomName());
                    reminder.setOrganizer(booking.getOrganizer());
                    reminder.setBookingId(String.valueOf(booking.getId()));
                    reminder.setTimestamp(now.format(FORMATTER));
                    reminders.add(reminder);
                    System.out.println(reminder.getMessage());
                }
            }
        }
    }

    @Scheduled(fixedRate = 60000)
    public void checkOvertimeMeetings() {
        LocalDateTime now = LocalDateTime.now();

        for (Booking booking : InMemoryStorage.BOOKINGS.values()) {
            if (booking.getStatus() != BookingStatus.CONFIRMED) continue;
            
            if (booking.getEndTime().isBefore(now)) {
                boolean exists = reminders.stream()
                    .anyMatch(r -> r.getBookingId().equals(String.valueOf(booking.getId())) 
                        && r.getType().equals("OVERTIME"));
                
                if (!exists) {
                    long overdueMinutes = Duration.between(booking.getEndTime(), now).toMinutes();
                    ReminderDTO reminder = new ReminderDTO();
                    reminder.setType("OVERTIME");
                    reminder.setLevel("error");
                    reminder.setTitle("会议超时未释放");
                    reminder.setMessage(String.format("会议 '%s' 已超时 %d分钟，请 %s 尽快结束使用并释放会议室",
                        booking.getTitle(), overdueMinutes, booking.getOrganizer()));
                    reminder.setRoomName(booking.getRoomName());
                    reminder.setOrganizer(booking.getOrganizer());
                    reminder.setBookingId(String.valueOf(booking.getId()));
                    reminder.setOverdueMinutes(overdueMinutes);
                    reminder.setTimestamp(now.format(FORMATTER));
                    reminders.add(reminder);
                    System.out.println(reminder.getMessage());
                } else {
                    reminders.stream()
                        .filter(r -> r.getBookingId().equals(String.valueOf(booking.getId())) 
                            && r.getType().equals("OVERTIME"))
                        .findFirst()
                        .ifPresent(r -> {
                            long overdueMinutes = Duration.between(booking.getEndTime(), now).toMinutes();
                            r.setOverdueMinutes(overdueMinutes);
                            r.setMessage(String.format("会议 '%s' 已超时 %d分钟，请 %s 尽快结束使用并释放会议室",
                                booking.getTitle(), overdueMinutes, booking.getOrganizer()));
                        });
                }
            }
        }
    }

    public List<ReminderDTO> getRecentReminders() {
        return new ArrayList<>(reminders);
    }

    public List<ReminderDTO> getOvertimeReminders() {
        return reminders.stream()
            .filter(r -> "OVERTIME".equals(r.getType()))
            .collect(Collectors.toList());
    }

    public List<ReminderDTO> getUpcomingReminders() {
        return reminders.stream()
            .filter(r -> "UPCOMING".equals(r.getType()))
            .collect(Collectors.toList());
    }

    public void clearReminders() {
        reminders.clear();
    }

    public void clearReminderByBookingId(Long bookingId) {
        reminders.removeIf(r -> r.getBookingId().equals(String.valueOf(bookingId)));
    }
}
