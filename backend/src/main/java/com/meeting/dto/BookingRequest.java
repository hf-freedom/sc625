package com.meeting.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class BookingRequest {
    private Long roomId;
    @NotBlank(message = "会议标题不能为空")
    private String title;
    @NotBlank(message = "组织者不能为空")
    private String organizer;
    private List<String> participants;
    @NotNull(message = "参会人数不能为空")
    private Integer attendeeCount;
    @NotNull(message = "开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @NotNull(message = "结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
    private String priority;
    private Boolean needReminder = true;
}
