package com.meeting.storage;

import com.meeting.entity.Booking;
import com.meeting.entity.BookingStatus;
import com.meeting.entity.MeetingRoom;
import com.meeting.entity.PriorityLevel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryStorage {
    public static final Map<Long, MeetingRoom> ROOMS = new ConcurrentHashMap<>();
    public static final Map<Long, Booking> BOOKINGS = new ConcurrentHashMap<>();
    public static final AtomicLong ROOM_ID_GENERATOR = new AtomicLong(1);
    public static final AtomicLong BOOKING_ID_GENERATOR = new AtomicLong(1);
    public static int conflictAdjustmentCount = 0;

    static {
        initRooms();
    }

    private static void initRooms() {
        ROOMS.put(ROOM_ID_GENERATOR.get(), new MeetingRoom(ROOM_ID_GENERATOR.getAndIncrement(), "小型会议室A", 6, "1楼", true));
        ROOMS.put(ROOM_ID_GENERATOR.get(), new MeetingRoom(ROOM_ID_GENERATOR.getAndIncrement(), "小型会议室B", 8, "1楼", true));
        ROOMS.put(ROOM_ID_GENERATOR.get(), new MeetingRoom(ROOM_ID_GENERATOR.getAndIncrement(), "中型会议室C", 15, "2楼", true));
        ROOMS.put(ROOM_ID_GENERATOR.get(), new MeetingRoom(ROOM_ID_GENERATOR.getAndIncrement(), "中型会议室D", 20, "2楼", true));
        ROOMS.put(ROOM_ID_GENERATOR.get(), new MeetingRoom(ROOM_ID_GENERATOR.getAndIncrement(), "大型会议室E", 50, "3楼", true));
        ROOMS.put(ROOM_ID_GENERATOR.get(), new MeetingRoom(ROOM_ID_GENERATOR.getAndIncrement(), "多功能会议厅", 100, "3楼", true));
    }

    public static List<Booking> getConflictingBookings(Long roomId, LocalDateTime startTime, LocalDateTime endTime, Long excludeBookingId) {
        List<Booking> conflicts = new ArrayList<>();
        for (Booking booking : BOOKINGS.values()) {
            if (booking.getStatus() != BookingStatus.CONFIRMED) continue;
            if (excludeBookingId != null && booking.getId().equals(excludeBookingId)) continue;
            if (!booking.getRoomId().equals(roomId)) continue;
            
            if (isTimeOverlap(booking.getStartTime(), booking.getEndTime(), startTime, endTime)) {
                conflicts.add(booking);
            }
        }
        return conflicts;
    }

    public static boolean isTimeOverlap(LocalDateTime start1, LocalDateTime end1, LocalDateTime start2, LocalDateTime end2) {
        return start1.isBefore(end2) && start2.isBefore(end1);
    }

    public static List<Booking> getBookingsByRoom(Long roomId) {
        List<Booking> result = new ArrayList<>();
        for (Booking booking : BOOKINGS.values()) {
            if (booking.getRoomId().equals(roomId) && booking.getStatus() == BookingStatus.CONFIRMED) {
                result.add(booking);
            }
        }
        return result;
    }

    public static List<Booking> getLowerPriorityBookings(Long roomId, LocalDateTime startTime, LocalDateTime endTime, PriorityLevel priority) {
        List<Booking> lowerPriorityBookings = new ArrayList<>();
        for (Booking booking : BOOKINGS.values()) {
            if (booking.getStatus() != BookingStatus.CONFIRMED) continue;
            if (!booking.getRoomId().equals(roomId)) continue;
            if (booking.getPriority().compareTo(priority) >= 0) continue;
            
            if (isTimeOverlap(booking.getStartTime(), booking.getEndTime(), startTime, endTime)) {
                lowerPriorityBookings.add(booking);
            }
        }
        return lowerPriorityBookings;
    }
}
