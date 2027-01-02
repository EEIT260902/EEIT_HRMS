package com.eeit.hrms.attendance.dto;
import java.time.LocalTime;
public record ShiftDto(Long shiftId, String shiftCode, String shiftName, LocalTime startTime,
        LocalTime endTime, Integer breakMinutes, Integer lateGraceMinutes,
        Integer earlyLeaveGraceMinutes, Boolean isActive) {}
