package com.meeting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReminderDTO {
    private String type;
    private String level;
    private String title;
    private String message;
    private String roomName;
    private String organizer;
    private String bookingId;
    private Long overdueMinutes;
    private String timestamp;
}
