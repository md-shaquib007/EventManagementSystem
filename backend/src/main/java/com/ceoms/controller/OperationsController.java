package com.ceoms.controller;

import com.ceoms.dto.response.ApiResponse;
import com.ceoms.entity.*;
import com.ceoms.entity.enums.AttendanceType;
import com.ceoms.entity.enums.CheckInMethod;
import com.ceoms.exception.BadRequestException;
import com.ceoms.service.impl.AttendanceService;
import com.ceoms.service.impl.ExpenseBillService;
import com.ceoms.service.impl.RegistrationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Operations")
public class OperationsController {

    private final RegistrationService registrationService;
    private final ExpenseBillService expenseBillService;
    private final AttendanceService attendanceService;

    @PostMapping("/registrations")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ApiResponse<Map<String, Object>> register(@RequestBody Map<String, Long> body) {
        if (body == null || body.get("eventId") == null) {
            throw new BadRequestException("eventId is required");
        }
        return ApiResponse.success(toRegistrationMap(registrationService.register(body.get("eventId"))));
    }

    @DeleteMapping("/registrations/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<Void> cancelRegistration(@PathVariable Long id) {
        registrationService.cancel(id);
        return ApiResponse.success("Registration cancelled", null);
    }

    @GetMapping("/registrations/my")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> myRegistrations() {
        return ApiResponse.success(registrationService.getMyRegistrations().stream().map(this::toRegistrationMap).toList());
    }

    @GetMapping("/registrations/event/{eventId}")
    @PreAuthorize("hasAnyRole('OPERATOR', 'SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> eventRegistrations(@PathVariable Long eventId) {
        return ApiResponse.success(registrationService.getEventRegistrations(eventId).stream().map(this::toRegistrationMap).toList());
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasAnyRole('OPERATOR', 'SUPER_ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> createExpense(@RequestBody ExpenseBillService.ExpenseRequest request) {
        return ApiResponse.success(toExpenseMap(expenseBillService.createExpense(request)));
    }

    @GetMapping("/expenses/event/{eventId}")
    @PreAuthorize("hasAnyRole('OPERATOR', 'SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> getExpenses(@PathVariable Long eventId) {
        return ApiResponse.success(expenseBillService.getEventExpenses(eventId).stream().map(this::toExpenseMap).toList());
    }

    @PostMapping(value = "/bills", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('OPERATOR', 'SUPER_ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> uploadBill(
            @RequestParam(required = false) Long expenseId,
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) String billNumber,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) LocalDate billDate,
            @RequestParam("file") MultipartFile file) {
        ExpenseBillService.BillRequest req = new ExpenseBillService.BillRequest();
        req.setExpenseId(expenseId);
        req.setVendorId(vendorId);
        req.setBillNumber(billNumber);
        req.setAmount(amount);
        req.setBillDate(billDate);
        return ApiResponse.success(toBillMap(expenseBillService.uploadBill(req, file)));
    }

    @GetMapping("/bills")
    @PreAuthorize("hasAnyRole('OPERATOR', 'SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> getBills() {
        return ApiResponse.success(expenseBillService.getAllBills().stream().map(this::toBillMap).toList());
    }

    @PostMapping("/bills/{id}/approve")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> approveBill(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String comment = body != null ? body.get("comment") : null;
        return ApiResponse.success(toBillMap(expenseBillService.approveBill(id, comment)));
    }

    @PostMapping("/bills/{id}/reject")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public ApiResponse<Map<String, Object>> rejectBill(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String comment = body != null ? body.get("comment") : null;
        return ApiResponse.success(toBillMap(expenseBillService.rejectBill(id, comment)));
    }

    @PostMapping("/attendance/check-in")
    @PreAuthorize("hasAnyRole('OPERATOR', 'SUPER_ADMIN', 'STUDENT')")
    @Transactional
    public ApiResponse<Map<String, Object>> checkIn(@RequestBody Map<String, Object> body) {
        if (body == null || body.get("eventId") == null) {
            throw new BadRequestException("eventId is required");
        }
        Long eventId;
        Long userId = null;
        try {
            eventId = Long.valueOf(body.get("eventId").toString());
            if (body.get("userId") != null) {
                userId = Long.valueOf(body.get("userId").toString());
            }
        } catch (NumberFormatException e) {
            throw new BadRequestException("Invalid numeric ID provided");
        }

        AttendanceType type;
        CheckInMethod method;
        try {
            type = AttendanceType.valueOf(body.getOrDefault("type", "STUDENT").toString());
            method = CheckInMethod.valueOf(body.getOrDefault("method", "MANUAL").toString());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid attendance type or check-in method");
        }

        String attendeeName = body.get("attendeeName") != null ? body.get("attendeeName").toString() : null;
        return ApiResponse.success(toAttendanceMap(attendanceService.checkIn(eventId, userId, attendeeName, type, method)));
    }

    @GetMapping("/attendance/event/{eventId}")
    @PreAuthorize("hasAnyRole('OPERATOR', 'SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> eventAttendance(@PathVariable Long eventId) {
        return ApiResponse.success(attendanceService.getEventAttendance(eventId).stream().map(this::toAttendanceMap).toList());
    }

    @GetMapping("/attendance/my")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> myAttendance() {
        return ApiResponse.success(attendanceService.getMyAttendance().stream().map(this::toAttendanceMap).toList());
    }

    private Map<String, Object> toRegistrationMap(Registration r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("eventId", r.getEvent() != null ? r.getEvent().getId() : null);
        m.put("eventTitle", r.getEvent() != null ? r.getEvent().getTitle() : null);
        m.put("userId", r.getUser() != null ? r.getUser().getId() : null);
        m.put("userName", r.getUser() != null ? r.getUser().getFullName() : null);
        m.put("userEmail", r.getUser() != null ? r.getUser().getEmail() : null);
        m.put("status", r.getStatus());
        m.put("registeredAt", r.getRegisteredAt());
        return m;
    }

    private Map<String, Object> toExpenseMap(Expense e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("eventId", e.getEvent() != null ? e.getEvent().getId() : null);
        m.put("eventTitle", e.getEvent() != null ? e.getEvent().getTitle() : null);
        m.put("category", e.getCategory());
        m.put("amount", e.getAmount());
        m.put("description", e.getDescription());
        m.put("expenseDate", e.getExpenseDate());
        m.put("uploadedBy", e.getUploadedBy() != null ? e.getUploadedBy().getFullName() : null);
        return m;
    }

    private Map<String, Object> toBillMap(Bill b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("expenseId", b.getExpense() != null ? b.getExpense().getId() : null);
        m.put("vendorName", b.getVendor() != null ? b.getVendor().getName() : null);
        m.put("billNumber", b.getBillNumber());
        m.put("amount", b.getAmount());
        m.put("billDate", b.getBillDate());
        m.put("fileName", b.getFileName());
        m.put("approvalStatus", b.getApprovalStatus());
        m.put("adminComment", b.getAdminComment());
        m.put("uploadedBy", b.getUploadedBy() != null ? b.getUploadedBy().getFullName() : null);
        return m;
    }

    private Map<String, Object> toAttendanceMap(Attendance a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("eventId", a.getEvent() != null ? a.getEvent().getId() : null);
        m.put("eventTitle", a.getEvent() != null ? a.getEvent().getTitle() : null);
        m.put("userId", a.getUser() != null ? a.getUser().getId() : null);
        m.put("attendeeName", a.getAttendeeName() != null ? a.getAttendeeName() : (a.getUser() != null ? a.getUser().getFullName() : null));
        m.put("attendanceType", a.getAttendanceType());
        m.put("checkInMethod", a.getCheckInMethod());
        m.put("checkInTime", a.getCheckInTime());
        return m;
    }
}
