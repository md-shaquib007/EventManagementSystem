package com.ceoms;

import com.ceoms.entity.Role;
import com.ceoms.entity.User;
import com.ceoms.entity.enums.RoleType;
import com.ceoms.repository.RoleRepository;
import com.ceoms.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AllEndpointsApiIntegrationTest {

    @LocalServerPort private int port;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void ensureRolesAndStaff() {
        for (RoleType rt : RoleType.values()) {
            roleRepository.findByName(rt)
                    .orElseGet(() -> roleRepository.save(Role.builder().name(rt).build()));
        }
        createUser("api.admin@ceoms.edu", "Api", "Admin", RoleType.SUPER_ADMIN);
        createUser("api.operator@ceoms.edu", "Api", "Operator", RoleType.OPERATOR);
    }

    private void createUser(String email, String first, String last, RoleType roleType) {
        if (userRepository.existsByEmail(email)) return;
        Role role = roleRepository.findByName(roleType).orElseThrow();
        userRepository.save(User.builder()
                .email(email)
                .password(passwordEncoder.encode("ApiTest@123"))
                .firstName(first)
                .lastName(last)
                .roles(Set.of(role))
                .emailVerified(true)
                .active(true)
                .build());
    }

    private HttpResponse<String> call(String method, String path, Object body, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/v1" + path))
                .header("Content-Type", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body));
        builder.method(method, publisher);
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> resp) throws Exception {
        return objectMapper.readTree(resp.body());
    }

    private String login(String email, String password) throws Exception {
        HttpResponse<String> res = call("POST", "/auth/login",
                Map.of("email", email, "password", password), null);
        assertEquals(200, res.statusCode(), "Login failed for " + email + ": " + res.body());
        return json(res).path("data").path("accessToken").asText();
    }

    @Test
    @DisplayName("Full HTTP API smoke & RBAC flow across all 7 CEOMS controllers")
    void fullCeomsApiContractFlow() throws Exception {
        // 1. Public read endpoints
        assertEquals(200, call("GET", "/events", null, null).statusCode());
        assertEquals(200, call("GET", "/departments", null, null).statusCode());
        assertEquals(200, call("GET", "/categories", null, null).statusCode());
        assertEquals(200, call("GET", "/venues", null, null).statusCode());
        assertEquals(200, call("GET", "/announcements", null, null).statusCode());

        // 2. Protected route rejected without token
        int anonStatus = call("GET", "/dashboard/admin", null, null).statusCode();
        assertTrue(anonStatus == 401 || anonStatus == 403);

        // 3. Invalid login rejected with 401
        HttpResponse<String> badLogin = call("POST", "/auth/login",
                Map.of("email", "api.admin@ceoms.edu", "password", "WrongPassword"), null);
        assertEquals(401, badLogin.statusCode());

        // 4. Register student + login all 3 roles + auth/me + refresh
        HttpResponse<String> regRes = call("POST", "/auth/register",
                Map.of("firstName", "Full", "lastName", "Student",
                        "email", "api.student@ceoms.edu", "password", "ApiTest@123"), null);
        assertEquals(200, regRes.statusCode());
        String studentRefresh = json(regRes).path("data").path("refreshToken").asText();
        assertEquals(200, call("POST", "/auth/refresh", Map.of("refreshToken", studentRefresh), null).statusCode());

        String adminToken = login("api.admin@ceoms.edu", "ApiTest@123");
        String operatorToken = login("api.operator@ceoms.edu", "ApiTest@123");
        String studentToken = login("api.student@ceoms.edu", "ApiTest@123");

        assertEquals(200, call("GET", "/auth/me", null, adminToken).statusCode());

        // 5. RBAC checks: student denied admin endpoints
        assertEquals(403, call("GET", "/dashboard/admin", null, studentToken).statusCode());
        assertEquals(403, call("GET", "/audit", null, studentToken).statusCode());

        // 6. Admin master data CRUD
        HttpResponse<String> deptCreate = call("POST", "/departments",
                Map.of("name", "AI & Data Science", "code", "AIDS", "headName", "Dr. Rao"), adminToken);
        assertEquals(200, deptCreate.statusCode());
        long deptId = json(deptCreate).path("data").path("id").asLong();

        HttpResponse<String> tempDeptCreate = call("POST", "/departments",
                Map.of("name", "Temp Dept", "code", "TMP"), adminToken);
        long tempDeptId = json(tempDeptCreate).path("data").path("id").asLong();
        assertEquals(200, call("PUT", "/departments/" + tempDeptId,
                Map.of("name", "Temp Dept Updated", "code", "TMP2"), adminToken).statusCode());
        assertEquals(200, call("DELETE", "/departments/" + tempDeptId, null, adminToken).statusCode());

        long catId = json(call("POST", "/categories",
                Map.of("name", "FullApiHackathon", "description", "API cat"), adminToken))
                .path("data").path("id").asLong();

        long venueId = json(call("POST", "/venues",
                Map.of("name", "Convention Hall Full", "capacity", 400, "location", "Block C"), adminToken))
                .path("data").path("id").asLong();

        // 7. Operator creates & updates event -> submits -> Admin approves -> Operator starts
        HttpResponse<String> evtRes = call("POST", "/events", Map.of(
                "title", "CEOMS Full API Test Expo",
                "description", "End-to-end API workflow",
                "categoryId", catId,
                "departmentId", deptId,
                "venueId", venueId,
                "startDate", LocalDate.now().plusDays(15).toString(),
                "endDate", LocalDate.now().plusDays(16).toString(),
                "capacity", 250,
                "estimatedBudget", 50000
        ), operatorToken);
        assertEquals(200, evtRes.statusCode());
        long eventId = json(evtRes).path("data").path("id").asLong();

        assertEquals(200, call("PUT", "/events/" + eventId, Map.of(
                "title", "CEOMS Full API Test Expo v2",
                "description", "Updated description",
                "categoryId", catId,
                "departmentId", deptId,
                "venueId", venueId,
                "startDate", LocalDate.now().plusDays(15).toString(),
                "capacity", 300
        ), operatorToken).statusCode());

        assertEquals(200, call("POST", "/events/" + eventId + "/submit", null, operatorToken).statusCode());
        assertEquals(200, call("POST", "/events/" + eventId + "/approve", Map.of("comment", "Approved for campus"), adminToken).statusCode());
        assertEquals(200, call("POST", "/events/" + eventId + "/start", null, operatorToken).statusCode());

        // 8. Search, detail & .ics calendar export
        HttpResponse<String> searchRes = call("GET", "/events/search?q=CEOMS", null, null);
        assertEquals(200, searchRes.statusCode());
        assertTrue(searchRes.body().contains("CEOMS Full API Test Expo v2"));

        HttpResponse<String> icsRes = call("GET", "/events/" + eventId + "/calendar", null, null);
        assertEquals(200, icsRes.statusCode());
        assertTrue(icsRes.body().contains("BEGIN:VCALENDAR"));

        // 9. Registration, Attendance, Expenses & Bills
        assertEquals(200, call("POST", "/registrations", Map.of("eventId", eventId), studentToken).statusCode());
        assertEquals(200, call("GET", "/registrations/my", null, studentToken).statusCode());
        assertEquals(200, call("GET", "/registrations/event/" + eventId, null, operatorToken).statusCode());

        assertEquals(200, call("POST", "/attendance/check-in",
                Map.of("eventId", eventId, "type", "STUDENT", "method", "MANUAL"), studentToken).statusCode());
        assertEquals(200, call("GET", "/attendance/my", null, studentToken).statusCode());
        assertEquals(200, call("GET", "/attendance/event/" + eventId, null, operatorToken).statusCode());

        assertEquals(200, call("POST", "/expenses",
                Map.of("eventId", eventId, "category", "FOOD", "amount", 2500, "description", "Refreshments"), operatorToken).statusCode());
        assertEquals(200, call("GET", "/expenses/event/" + eventId, null, operatorToken).statusCode());
        assertEquals(200, call("GET", "/bills", null, operatorToken).statusCode());

        // 10. Dashboards, Notifications, Audit, Complete/Archive/Restore, Change Password & Logout
        assertEquals(200, call("GET", "/dashboard/admin", null, adminToken).statusCode());
        assertEquals(200, call("GET", "/dashboard/operator", null, operatorToken).statusCode());
        assertEquals(200, call("GET", "/dashboard/student", null, studentToken).statusCode());
        assertEquals(200, call("GET", "/notifications", null, operatorToken).statusCode());
        assertEquals(200, call("PUT", "/notifications/read-all", null, operatorToken).statusCode());
        assertEquals(200, call("GET", "/audit", null, adminToken).statusCode());

        assertEquals(200, call("POST", "/events/" + eventId + "/complete", null, operatorToken).statusCode());
        assertEquals(200, call("POST", "/events/" + eventId + "/archive", null, adminToken).statusCode());
        assertEquals(200, call("POST", "/events/" + eventId + "/restore", null, adminToken).statusCode());

        assertEquals(200, call("POST", "/auth/change-password",
                Map.of("currentPassword", "ApiTest@123", "newPassword", "NewApiTest@123"), studentToken).statusCode());
        String studentNewToken = login("api.student@ceoms.edu", "NewApiTest@123");
        assertEquals(200, call("POST", "/auth/logout", null, studentNewToken).statusCode());
    }
}
