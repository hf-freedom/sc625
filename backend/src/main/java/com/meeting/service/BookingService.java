package com.meeting.service;

import com.meeting.dto.BookingRequest;
import com.meeting.dto.Result;
import com.meeting.entity.*;
import com.meeting.storage.InMemoryStorage;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BookingService {

    public Result<List<MeetingRoom>> getRecommendedRooms(Integer attendeeCount, LocalDateTime startTime, LocalDateTime endTime) {
        List<MeetingRoom> recommended = new ArrayList<>();
        
        for (MeetingRoom room : InMemoryStorage.ROOMS.values()) {
            if (room.getCapacity() >= attendeeCount) {
                List<Booking> conflicts = InMemoryStorage.getConflictingBookings(room.getId(), startTime, endTime, null);
                if (conflicts.isEmpty()) {
                    recommended.add(room);
                }
            }
        }
        
        recommended.sort(Comparator.comparingInt(MeetingRoom::getCapacity));
        return Result.success(recommended);
    }

    public Result<Booking> createBooking(BookingRequest request) {
        PriorityLevel priority = PriorityLevel.NORMAL;
        if (request.getPriority() != null) {
            try {
                priority = PriorityLevel.valueOf(request.getPriority().toUpperCase());
            } catch (IllegalArgumentException e) {
                priority = PriorityLevel.NORMAL;
            }
        }

        Long roomId = request.getRoomId();
        if (roomId == null) {
            Result<List<MeetingRoom>> recommended = getRecommendedRooms(request.getAttendeeCount(), request.getStartTime(), request.getEndTime());
            if (recommended.getData().isEmpty()) {
                return Result.error("没有可用的会议室，请调整时间或参会人数");
            }
            roomId = recommended.getData().get(0).getId();
        }

        MeetingRoom room = InMemoryStorage.ROOMS.get(roomId);
        if (room == null) {
            return Result.error("会议室不存在");
        }

        if (room.getCapacity() < request.getAttendeeCount()) {
            return Result.error("会议室容量不足，需要至少" + request.getAttendeeCount() + "人容量");
        }

        List<Booking> conflicts = InMemoryStorage.getConflictingBookings(roomId, request.getStartTime(), request.getEndTime(), null);
        if (!conflicts.isEmpty()) {
            if (priority == PriorityLevel.NORMAL) {
                return Result.error("该时间段已被占用，请选择其他时间或会议室");
            } else {
                List<Booking> lowerPriorityBookings = InMemoryStorage.getLowerPriorityBookings(roomId, request.getStartTime(), request.getEndTime(), priority);
                for (Booking booking : lowerPriorityBookings) {
                    relocateBooking(booking);
                    InMemoryStorage.conflictAdjustmentCount++;
                }
                
                conflicts = InMemoryStorage.getConflictingBookings(roomId, request.getStartTime(), request.getEndTime(), null);
                if (!conflicts.isEmpty()) {
                    return Result.error("存在相同或更高优先级的会议，无法强制占用");
                }
            }
        }

        Booking booking = new Booking();
        booking.setId(InMemoryStorage.BOOKING_ID_GENERATOR.getAndIncrement());
        booking.setRoomId(roomId);
        booking.setRoomName(room.getName());
        booking.setTitle(request.getTitle());
        booking.setOrganizer(request.getOrganizer());
        booking.setParticipants(request.getParticipants());
        booking.setAttendeeCount(request.getAttendeeCount());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setPriority(priority);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setCreatedAt(LocalDateTime.now());
        booking.setNeedReminder(request.getNeedReminder());

        InMemoryStorage.BOOKINGS.put(booking.getId(), booking);
        return Result.success(booking);
    }

    private void relocateBooking(Booking booking) {
        Result<List<MeetingRoom>> recommended = getRecommendedRooms(booking.getAttendeeCount(), booking.getStartTime(), booking.getEndTime());
        if (!recommended.getData().isEmpty()) {
            MeetingRoom newRoom = recommended.getData().get(0);
            booking.setRoomId(newRoom.getId());
            booking.setRoomName(newRoom.getName());
            booking.setStatus(BookingStatus.RELOCATED);
        }
    }

    public Result<Booking> updateBooking(Long id, BookingRequest request) {
        Booking booking = InMemoryStorage.BOOKINGS.get(id);
        if (booking == null) {
            return Result.error("预约不存在");
        }

        if (request.getStartTime() != null && request.getEndTime() != null) {
            List<Booking> conflicts = InMemoryStorage.getConflictingBookings(booking.getRoomId(), request.getStartTime(), request.getEndTime(), id);
            if (!conflicts.isEmpty()) {
                return Result.error("新时间段与其他会议冲突，请调整时间");
            }
            booking.setStartTime(request.getStartTime());
            booking.setEndTime(request.getEndTime());
        }

        if (request.getTitle() != null) booking.setTitle(request.getTitle());
        if (request.getParticipants() != null) booking.setParticipants(request.getParticipants());
        if (request.getNeedReminder() != null) booking.setNeedReminder(request.getNeedReminder());

        return Result.success(booking);
    }

    public Result<String> cancelBooking(Long id) {
        Booking booking = InMemoryStorage.BOOKINGS.get(id);
        if (booking == null) {
            return Result.error("预约不存在");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        return Result.success("会议已取消，已通知所有参会人员");
    }

    public Result<List<Booking>> getAllBookings() {
        List<Booking> bookings = new ArrayList<>(InMemoryStorage.BOOKINGS.values());
        bookings.sort(Comparator.comparing(Booking::getStartTime).reversed());
        return Result.success(bookings);
    }

    public Result<Booking> getBookingById(Long id) {
        return Result.success(InMemoryStorage.BOOKINGS.get(id));
    }

    public Result<List<MeetingRoom>> getAllRooms() {
        return Result.success(new ArrayList<>(InMemoryStorage.ROOMS.values()));
    }

    public Result<List<MeetingRoom>> getAvailableSlotsForRelocation(Long bookingId) {
        Booking booking = InMemoryStorage.BOOKINGS.get(bookingId);
        if (booking == null) {
            return Result.error("预约不存在");
        }

        Result<List<MeetingRoom>> recommended = getRecommendedRooms(booking.getAttendeeCount(), booking.getStartTime(), booking.getEndTime());
        return Result.success(recommended.getData());
    }

    public Result<Booking> forceCreateBooking(BookingRequest request) {
        MeetingRoom room = InMemoryStorage.ROOMS.get(request.getRoomId());
        if (room == null) {
            return Result.error("会议室不存在");
        }

        if (room.getCapacity() < request.getAttendeeCount()) {
            return Result.error("会议室容量不足");
        }

        List<Booking> conflicts = InMemoryStorage.getConflictingBookings(
            request.getRoomId(), request.getStartTime(), request.getEndTime(), null);

        List<Booking> relocatedBookings = new ArrayList<>();
        for (Booking conflict : conflicts) {
            Result<List<MeetingRoom>> alternatives = getRecommendedRooms(
                conflict.getAttendeeCount(), conflict.getStartTime(), conflict.getEndTime());
            
            if (!alternatives.getData().isEmpty()) {
                MeetingRoom newRoom = alternatives.getData().get(0);
                conflict.setRoomId(newRoom.getId());
                conflict.setRoomName(newRoom.getName());
                conflict.setStatus(com.meeting.entity.BookingStatus.RELOCATED);
                relocatedBookings.add(conflict);
                InMemoryStorage.conflictAdjustmentCount++;
            } else {
                conflict.setStatus(com.meeting.entity.BookingStatus.CANCELLED);
                InMemoryStorage.conflictAdjustmentCount++;
            }
        }

        Booking booking = new Booking();
        booking.setId(InMemoryStorage.BOOKING_ID_GENERATOR.getAndIncrement());
        booking.setRoomId(request.getRoomId());
        booking.setRoomName(room.getName());
        booking.setTitle(request.getTitle());
        booking.setOrganizer(request.getOrganizer());
        booking.setParticipants(request.getParticipants());
        booking.setAttendeeCount(request.getAttendeeCount());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setPriority(com.meeting.entity.PriorityLevel.CRITICAL);
        booking.setStatus(com.meeting.entity.BookingStatus.CONFIRMED);
        booking.setCreatedAt(java.time.LocalDateTime.now());

        InMemoryStorage.BOOKINGS.put(booking.getId(), booking);
        return Result.success(booking);
    }

    public Result<Booking> relocateBooking(Long bookingId, Long newRoomId) {
        Booking booking = InMemoryStorage.BOOKINGS.get(bookingId);
        if (booking == null) {
            return Result.error("预约不存在");
        }

        MeetingRoom newRoom = InMemoryStorage.ROOMS.get(newRoomId);
        if (newRoom == null) {
            return Result.error("新会议室不存在");
        }

        if (newRoom.getCapacity() < booking.getAttendeeCount()) {
            return Result.error("新会议室容量不足");
        }

        List<Booking> conflicts = InMemoryStorage.getConflictingBookings(
            newRoomId, booking.getStartTime(), booking.getEndTime(), bookingId);

        if (!conflicts.isEmpty()) {
            return Result.error("新会议室该时间段已被占用");
        }

        booking.setRoomId(newRoomId);
        booking.setRoomName(newRoom.getName());
        booking.setStatus(com.meeting.entity.BookingStatus.RELOCATED);
        InMemoryStorage.conflictAdjustmentCount++;

        return Result.success(booking);
    }
}
