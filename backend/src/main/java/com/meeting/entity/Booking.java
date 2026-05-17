package com.meeting.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Booking {
    private Long id;
    private Long roomId;
    private String roomName;
    private String title;
    private String organizer;
    private List<String> participants;
    private Integer attendeeCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private PriorityLevel priority;
    private BookingStatus status;
    private LocalDateTime createdAt;
    private Boolean needReminder = true;
}
