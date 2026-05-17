package com.meeting.controller;

import com.meeting.dto.BookingRequest;
import com.meeting.dto.ReminderDTO;
import com.meeting.dto.Result;
import com.meeting.entity.Booking;
import com.meeting.entity.MeetingRoom;
import com.meeting.entity.Statistics;
import com.meeting.service.BookingService;
import com.meeting.service.ScheduledTaskService;
import com.meeting.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class BookingController {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private StatisticsService statisticsService;

    @Autowired
    private ScheduledTaskService scheduledTaskService;

    @GetMapping("/rooms")
    public Result<List<MeetingRoom>> getAllRooms() {
        return bookingService.getAllRooms();
    }

    @GetMapping("/rooms/recommend")
    public Result<List<MeetingRoom>> getRecommendedRooms(
            @RequestParam Integer attendeeCount,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        return bookingService.getRecommendedRooms(attendeeCount, startTime, endTime);
    }

    @GetMapping("/bookings")
    public Result<List<Booking>> getAllBookings() {
        return bookingService.getAllBookings();
    }

    @GetMapping("/bookings/{id}")
    public Result<Booking> getBookingById(@PathVariable Long id) {
        return bookingService.getBookingById(id);
    }

    @PostMapping("/bookings")
    public Result<Booking> createBooking(@RequestBody BookingRequest request) {
        return bookingService.createBooking(request);
    }

    @PutMapping("/bookings/{id}")
    public Result<Booking> updateBooking(@PathVariable Long id, @RequestBody BookingRequest request) {
        return bookingService.updateBooking(id, request);
    }

    @DeleteMapping("/bookings/{id}")
    public Result<String> cancelBooking(@PathVariable Long id) {
        return bookingService.cancelBooking(id);
    }

    @GetMapping("/bookings/{id}/relocate-options")
    public Result<List<MeetingRoom>> getRelocationOptions(@PathVariable Long id) {
        return bookingService.getAvailableSlotsForRelocation(id);
    }

    @PostMapping("/admin/force-adjust")
    public Result<Booking> forceAdjustBooking(@RequestBody BookingRequest request) {
        return bookingService.forceCreateBooking(request);
    }

    @PutMapping("/admin/relocate/{id}")
    public Result<Booking> relocateBooking(@PathVariable Long id, @RequestParam Long newRoomId) {
        return bookingService.relocateBooking(id, newRoomId);
    }

    @GetMapping("/statistics")
    public Result<Statistics> getStatistics() {
        return statisticsService.getStatistics();
    }

    @GetMapping("/reminders")
    public Result<List<ReminderDTO>> getReminders() {
        return Result.success(scheduledTaskService.getRecentReminders());
    }

    @GetMapping("/reminders/overtime")
    public Result<List<ReminderDTO>> getOvertimeReminders() {
        return Result.success(scheduledTaskService.getOvertimeReminders());
    }

    @GetMapping("/reminders/upcoming")
    public Result<List<ReminderDTO>> getUpcomingReminders() {
        return Result.success(scheduledTaskService.getUpcomingReminders());
    }

    @DeleteMapping("/reminders")
    public Result<String> clearReminders() {
        scheduledTaskService.clearReminders();
        return Result.success("已清除所有提醒");
    }

    @DeleteMapping("/reminders/booking/{id}")
    public Result<String> clearReminderByBookingId(@PathVariable Long id) {
        scheduledTaskService.clearReminderByBookingId(id);
        return Result.success("已清除该提醒");
    }
}
