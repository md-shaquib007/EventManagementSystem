package com.ceoms.service.impl;

import com.ceoms.audit.AuditService;
import com.ceoms.entity.Attendance;
import com.ceoms.entity.Event;
import com.ceoms.entity.User;
import com.ceoms.entity.enums.AttendanceType;
import com.ceoms.entity.enums.CheckInMethod;
import com.ceoms.entity.enums.EventStatus;
import com.ceoms.entity.enums.RegistrationStatus;
import com.ceoms.entity.enums.RoleType;
import com.ceoms.exception.BadRequestException;
import com.ceoms.exception.ForbiddenException;
import com.ceoms.exception.ResourceNotFoundException;
import com.ceoms.repository.AttendanceRepository;
import com.ceoms.repository.EventRepository;
import com.ceoms.repository.RegistrationRepository;
import com.ceoms.repository.UserRepository;
import com.ceoms.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    @Transactional
    public Attendance checkIn(Long eventId, Long userId, String attendeeName,
                              AttendanceType type, CheckInMethod method) {
        if (eventId == null) {
            throw new BadRequestException("Event ID is required");
        }
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        if (event.getDeletedAt() != null || (event.getStatus() != EventStatus.APPROVED && event.getStatus() != EventStatus.ONGOING)) {
            throw new BadRequestException("Attendance is only allowed for active or approved events");
        }

        User caller = securityUtils.getCurrentUser();
        boolean isStaff = caller.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleType.OPERATOR || r.getName() == RoleType.SUPER_ADMIN);

        User attendee;
        if (userId != null) {
            if (!isStaff && !userId.equals(caller.getId())) {
                throw new ForbiddenException("Students cannot check in other users");
            }
            attendee = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        } else {
            attendee = caller;
        }

        if (!isStaff) {
            boolean isRegistered = registrationRepository.findByEventIdAndUserId(eventId, attendee.getId())
                    .map(r -> r.getStatus() == RegistrationStatus.REGISTERED)
                    .orElse(false);
            if (!isRegistered) {
                throw new BadRequestException("You must be registered for this event before checking in");
            }
        }

        if (attendanceRepository.findByEventIdAndUserId(eventId, attendee.getId()).isPresent()) {
            throw new BadRequestException("Attendance already marked for this user");
        }

        Attendance attendance = Attendance.builder()
                .event(event)
                .user(attendee)
                .attendeeName(attendeeName)
                .attendanceType(type)
                .checkInMethod(method)
                .checkInTime(LocalDateTime.now())
                .build();
        attendance = attendanceRepository.save(attendance);
        auditService.log(caller, "ATTENDANCE_MARKED", "Attendance", attendance.getId(), null, event.getTitle());
        return attendance;
    }

    @Transactional(readOnly = true)
    public List<Attendance> getEventAttendance(Long eventId) {
        return attendanceRepository.findByEventId(eventId);
    }

    @Transactional(readOnly = true)
    public List<Attendance> getMyAttendance() {
        return attendanceRepository.findByUserId(securityUtils.getCurrentUserId());
    }
}
