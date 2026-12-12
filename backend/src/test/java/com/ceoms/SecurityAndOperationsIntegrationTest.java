package com.ceoms;

import com.ceoms.entity.*;
import com.ceoms.entity.enums.EventStatus;
import com.ceoms.entity.enums.NotificationType;
import com.ceoms.entity.enums.RoleType;
import com.ceoms.repository.*;
import com.ceoms.service.impl.EventService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndOperationsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private EventCategoryRepository categoryRepository;
    @Autowired private VenueRepository venueRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private EventService eventService;

    @BeforeEach
    void seedRoles() {
        for (RoleType rt : RoleType.values()) {
            roleRepository.findByName(rt)
                    .orElseGet(() -> roleRepository.save(Role.builder().name(rt).build()));
        }
    }

    private String registerAndGetToken(String email, String firstName, String lastName) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "firstName", firstName,
                "lastName", lastName,
                "email", email,
                "password", "Test@1234"
        ));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(content().string(not(containsString("Test@1234"))))
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }

    @Test
    @DisplayName("Notifications markRead blocks cross-user IDOR with 403 Forbidden")
    void notificationsMarkReadEnforcesOwnership() throws Exception {
        String tokenA = registerAndGetToken("owner.student@ceoms.edu", "Owner", "Student");
        String tokenB = registerAndGetToken("other.student@ceoms.edu", "Other", "Student");

        User owner = userRepository.findByEmail("owner.student@ceoms.edu").orElseThrow();
        Notification n = notificationRepository.save(Notification.builder()
                .user(owner)
                .title("Private Notice")
                .message("Only owner can read")
                .type(NotificationType.GENERAL)
                .read(false)
                .build());

        mockMvc.perform(put("/api/v1/notifications/" + n.getId() + "/read")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/notifications/" + n.getId() + "/read")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertTrue(notificationRepository.findById(n.getId()).orElseThrow().getRead());
    }

    @Test
    @DisplayName("Public event listing excludes DRAFT events and falls back safely on unknown sortBy")
    void publicEventsExcludeDraftsAndAllowlistSortBy() throws Exception {
        registerAndGetToken("organizer.seed@ceoms.edu", "Org", "User");
        User organizer = userRepository.findByEmail("organizer.seed@ceoms.edu").orElseThrow();
        EventCategory cat = categoryRepository.save(EventCategory.builder().name("Workshops-Test").build());
        Venue venue = venueRepository.save(Venue.builder().name("Auditorium Test").capacity(150).build());

        Event draft = eventRepository.save(Event.builder()
                .eventCode("EVT-DRAFT-001")
                .title("Secret Draft Event")
                .description("Draft internal")
                .category(cat)
                .venue(venue)
                .organizer(organizer)
                .startDate(LocalDate.now().plusDays(10))
                .capacity(100)
                .status(EventStatus.DRAFT)
                .build());

        Event approved = eventRepository.save(Event.builder()
                .eventCode("EVT-APP-001")
                .title("Public Approved Event\nWith Control;Chars,Here")
                .description("Line1\nLine2;Semi,Comma")
                .category(cat)
                .venue(venue)
                .organizer(organizer)
                .startDate(LocalDate.now().plusDays(12))
                .capacity(100)
                .status(EventStatus.APPROVED)
                .build());

        mockMvc.perform(get("/api/v1/events?sortBy=nonExistentField"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Public Approved Event")))
                .andExpect(content().string(not(containsString("Secret Draft Event"))));

        mockMvc.perform(get("/api/v1/events/" + draft.getId()))
                .andExpect(status().is4xxClientError());

        String ics = eventService.generateIcsCalendar(approved.getId());
        assertTrue(ics.contains("SUMMARY:Public Approved Event\\nWith Control\\;Chars\\,Here"));
        assertTrue(ics.contains("DESCRIPTION:Line1\\nLine2\\;Semi\\,Comma"));
    }

    @Test
    @DisplayName("Operations endpoints serialize cleanly with open-in-view disabled")
    void operationsEndpointsSerializeCleanlyWithOpenInViewFalse() throws Exception {
        String studentToken = registerAndGetToken("ops.student@ceoms.edu", "Ops", "Student");

        mockMvc.perform(get("/api/v1/registrations/my")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/attendance/my")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
