package com.acme.invites.web;

import com.acme.invites.domain.Meeting;
import com.acme.invites.queue.EmailMessageDispatcher;
import com.acme.invites.repository.MeetingRepository;
import com.acme.invites.repository.ParticipantRepository;
import com.acme.invites.web.dto.CreateMeetingRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional //done for db reset
class MeetingControllerIT {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("invites")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none"); // use Flyway
    }

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MeetingRepository meetingRepository;

    @Autowired private ParticipantRepository participantRepository;

    @MockBean EmailMessageDispatcher dispatcher; // Don't actually send AMQP

    @Test
    void createsMeeting_andPersistsWithParticipants() throws Exception {
        List<String> emails =
                IntStream.range(0, 520)
                        .mapToObj(i -> "user" + i + "@example.com")
                        .toList();

        CreateMeetingRequest req =
                new CreateMeetingRequest(
                        "Test Subject",
                        "Test Description",
                        ZonedDateTime.now().plusDays(1),
                        ZonedDateTime.now().plusDays(1).plusHours(1),
                        "organizer@example.com",
                        emails);

        mvc.perform(
                        post("/meetings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        // use custom fetch-join method to avoid LazyInitializationException
        List<Meeting> all = meetingRepository.findAllWithParticipants();
        assertThat(all).hasSize(1);

        Meeting m = all.get(0);
        assertThat(m.getOrganizerEmail()).isEqualTo("organizer@example.com");
        assertThat(m.getSubject()).isEqualTo("Test Subject");
        assertThat(m.getParticipants()).hasSize(520);
        assertThat(m.getParticipants().stream().map(p -> p.getEmail()))
                .contains("user0@example.com", "user519@example.com");
    }

    @Test
    void rejectsMeeting_whenEndTimeBeforeStartTime() throws Exception {
        CreateMeetingRequest bad =
                new CreateMeetingRequest(
                        "Broken Time",
                        "End time is before start time",
                        ZonedDateTime.now().plusDays(1),
                        ZonedDateTime.now().plusDays(1).minusHours(1), // ❌ end < start
                        "someone@example.com",
                        List.of("test@example.com"));

        mvc.perform(
                        post("/meetings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[?(@.field == 'global')].message").value("endsAt must be after startsAt"));
    }

    @Test
    void returnsParticipantsForMeetingId() throws Exception {
        // Arrange: create meeting
        List<String> emails = List.of("a@example.com", "b@example.com");
        CreateMeetingRequest req = new CreateMeetingRequest(
                "Subject", "Description",
                ZonedDateTime.now().plusDays(1),
                ZonedDateTime.now().plusDays(1).plusHours(1),
                "organizer@example.com",
                emails);

        mvc.perform(post("/meetings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        Meeting meeting = meetingRepository.findAllWithParticipants().get(0);

        // Act + Assert
        mvc.perform(get("/meetings/" + meeting.getId() + "/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.email == 'a@example.com')]").exists())
                .andExpect(jsonPath("$[?(@.email == 'b@example.com')]").exists())
                .andExpect(jsonPath("$[*].status", everyItem(is("PENDING"))));
    }

    @Test
    void returns404WhenMeetingNotFoundById() throws Exception {
        mvc.perform(get("/meetings/9999/participants"))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsFullMeetingDetailsByUid() throws Exception {
        // Arrange
        List<String> emails = List.of("alice@example.com", "bob@example.com");
        CreateMeetingRequest req = new CreateMeetingRequest(
                "Demo Meeting", "Team sync",
                ZonedDateTime.now().plusDays(2),
                ZonedDateTime.now().plusDays(2).plusHours(2),
                "lead@example.com",
                emails);

        mvc.perform(post("/meetings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        Meeting m = meetingRepository.findAllWithParticipants().get(0);

        // Act + Assert
        mvc.perform(get("/meetings/meetings/" + m.getUid()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value(m.getUid().toString()))
                .andExpect(jsonPath("$.subject").value("Demo Meeting"))
                .andExpect(jsonPath("$.description").value("Team sync"))
                .andExpect(jsonPath("$.organizerEmail").value("lead@example.com"))
                .andExpect(jsonPath("$.participants.length()").value(2))
                .andExpect(jsonPath("$.participants[?(@.email == 'alice@example.com')]").exists())
                .andExpect(jsonPath("$.participants[?(@.email == 'bob@example.com')]").exists());
    }

    @Test
    void returns404WhenMeetingNotFoundByUid() throws Exception {
        mvc.perform(get("/meetings/meetings/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

}
