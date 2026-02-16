package com.gardey.tennis_sheet.services;

import com.gardey.tennis_sheet.dtos.CreateReservationRequestDTO;
import com.gardey.tennis_sheet.dtos.UpdateReservationRequestDTO;
import com.gardey.tennis_sheet.dtos.ReservationDTO;
import com.gardey.tennis_sheet.exceptions.ReservationConflictException;
import com.gardey.tennis_sheet.exceptions.ValidationException;
import com.gardey.tennis_sheet.exceptions.ResourceNotFoundException;
import com.gardey.tennis_sheet.models.*;
import com.gardey.tennis_sheet.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private PlayerProfileRepository playerProfileRepository;

    @Mock
    private CoachProfileRepository coachProfileRepository;

    @Mock
    private AppConfigurationRepository configurationRepository;

    @InjectMocks
    private ReservationService reservationService;

    private Court court;
    private Person player1;
    private Person coach;
    private PlayerProfile playerProfile1;
    private CoachProfile coachProfile;

    @BeforeEach
    void setUp() {
        court = new Court(1L, "Center Court");
        player1 = new Person(1L, "John Doe", "john@example.com", "+1234567890");
        coach = new Person(3L, "Coach Mike", "mike@example.com", "+5555555555");
        playerProfile1 = new PlayerProfile(player1);
        coachProfile = new CoachProfile(coach);
    }

    @Test
    void createReservation_Match_WithDescriptionOnly_ShouldSucceed() throws Exception {
        // Given
        CreateReservationRequestDTO request = new CreateReservationRequestDTO(
                1L,
                Instant.parse("2026-01-20T10:00:00Z"),
                60L,
                ReservationType.MATCH,
                "Singles practice",
                null,
                null
        );

        when(courtRepository.existsById(1L)).thenReturn(true);
        when(courtRepository.findById(1L)).thenReturn(Optional.of(court));
        when(reservationRepository.existsByCourtIdAndTimeRangeOverlap(any(), any(), any())).thenReturn(false);
        when(configurationRepository.findValueByKey(AppConfiguration.ConfigurationKey.MATCH_DEFAULT_COLOR_CODE))
                .thenReturn(Optional.of("#FF0000"));
        
        Reservation savedReservation = new Reservation(
                1L,
                court,
                request.start(),
                request.start().plusSeconds(request.durationMinutes() * 60),
                request.type(),
                request.description(),
                List.of(),
                null,
                "#FF0000"
        );
        when(reservationRepository.save(any(Reservation.class))).thenReturn(savedReservation);

        ReservationDTO result = reservationService.createReservation(1L, request);

        assertThat(result.type()).isEqualTo(ReservationType.MATCH);
        assertThat(result.description()).isEqualTo("Singles practice");
        assertThat(result.players()).isEmpty();
        assertThat(result.coach()).isNull();
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void createReservation_Match_WithCoach_ShouldFail() {
        CreateReservationRequestDTO request = new CreateReservationRequestDTO(
                1L,
                Instant.parse("2026-01-20T10:00:00Z"),
                60L,
                ReservationType.MATCH,
                "Match with coach",
                List.of(1L),
                3L // Coach not allowed for matches
        );

        when(courtRepository.existsById(1L)).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> reservationService.createReservation(1L, request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("For matches: coach must be null");
    }

    @Test
    void createReservation_Match_WithoutPlayersOrDescription_ShouldFail() {
        CreateReservationRequestDTO request = new CreateReservationRequestDTO(
                1L,
                Instant.parse("2026-01-20T10:00:00Z"),
                60L,
                ReservationType.MATCH,
                null,
                null,
                null
        );

        when(courtRepository.existsById(1L)).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> reservationService.createReservation(1L, request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("For matches: either players or description is required");
    }

    @Test
    void createReservation_Lesson_WithCoachAndPlayers_ShouldSucceed() throws Exception {
        // Given
        CreateReservationRequestDTO request = new CreateReservationRequestDTO(
                1L,
                Instant.parse("2026-01-20T10:00:00Z"),
                90L,
                ReservationType.LESSON,
                "Beginner lesson",
                List.of(1L),
                3L
        );

        when(courtRepository.existsById(1L)).thenReturn(true);
        when(courtRepository.findById(1L)).thenReturn(Optional.of(court));
        when(playerProfileRepository.findByPersonId(1L)).thenReturn(Optional.of(playerProfile1));
        when(coachProfileRepository.findByPersonId(3L)).thenReturn(Optional.of(coachProfile));
        when(reservationRepository.existsByCourtIdAndTimeRangeOverlap(any(), any(), any())).thenReturn(false);
        when(configurationRepository.findValueByKey(AppConfiguration.ConfigurationKey.MATCH_DEFAULT_COLOR_CODE))
                .thenReturn(Optional.of("#FF0000"));
        
        Reservation savedReservation = new Reservation(
                1L,
                court,
                request.start(),
                request.start().plusSeconds(request.durationMinutes() * 60),
                request.type(),
                request.description(),
                List.of(playerProfile1),
                coachProfile,
                "#FF0000"
        );
        when(reservationRepository.save(any(Reservation.class))).thenReturn(savedReservation);

        ReservationDTO result = reservationService.createReservation(1L, request);

        assertThat(result.type()).isEqualTo(ReservationType.LESSON);
        assertThat(result.description()).isEqualTo("Beginner lesson");
        assertThat(result.players()).hasSize(1);
        assertThat(result.coach()).isNotNull();
        assertThat(result.coach().name()).isEqualTo("Coach Mike");
        verify(reservationRepository).save(any(Reservation.class));
    }

    @Test
    void createReservation_Lesson_WithoutCoach_ShouldFail() {
        CreateReservationRequestDTO request = new CreateReservationRequestDTO(
                1L,
                Instant.parse("2026-01-20T10:00:00Z"),
                90L,
                ReservationType.LESSON,
                "Lesson without coach",
                List.of(1L),
                null // Coach required for lessons
        );

        when(courtRepository.existsById(1L)).thenReturn(true);

        assertThatThrownBy(() -> reservationService.createReservation(1L, request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("For lessons: coach is required");
    }

    @Test
    void createReservation_Lesson_WithoutPlayers_ShouldFail() {
        // Given
        CreateReservationRequestDTO request = new CreateReservationRequestDTO(
                1L,
                Instant.parse("2026-01-20T10:00:00Z"),
                90L,
                ReservationType.LESSON,
                "Lesson without players",
                null, // Players required for lessons
                3L
        );

        when(courtRepository.existsById(1L)).thenReturn(true);

        assertThatThrownBy(() -> reservationService.createReservation(1L, request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("For lessons: at least one player is required");
    }

    @Test
    void createReservation_WhenTimeConflicts_ShouldThrowConflictException() {
        CreateReservationRequestDTO request = new CreateReservationRequestDTO(
                1L,
                Instant.parse("2026-01-20T10:00:00Z"),
                60L,
                ReservationType.MATCH,
                "Conflicting match",
                null,
                null
        );

        when(courtRepository.existsById(1L)).thenReturn(true);
        when(reservationRepository.existsByCourtIdAndTimeRangeOverlap(any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> reservationService.createReservation(1L, request))
                .isInstanceOf(ReservationConflictException.class);
    }

    @Test
    void getReservationsForCourtOnDate_WhenCourtNotFound_ShouldThrowResourceNotFoundException() {
        when(courtRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> reservationService.getReservationsForCourtOnDate(1L, LocalDate.parse("2026-01-20")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Court not found with id: 1");
    }

    @Test
    void getReservationsForCourtOnDate_ShouldReturnReservations() {
        // Given
        when(courtRepository.existsById(1L)).thenReturn(true);

        
        Reservation reservation = new Reservation(
            1L,
            court,
            Instant.parse("2026-01-20T10:00:00Z"),
            Instant.parse("2026-01-20T11:00:00Z"),
            ReservationType.MATCH,
            "Test match",
            List.of(),
            null,
            "#FF0000"
        );
        
        when(reservationRepository.findByCourtIdAndStartBetween(eq(1L), any(), any()))
                .thenReturn(List.of(reservation));

        // When
        List<ReservationDTO> result = reservationService.getReservationsForCourtOnDate(1L, LocalDate.parse("2026-01-20"));

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(1L);
        assertThat(result.get(0).type()).isEqualTo(ReservationType.MATCH);
        assertThat(result.get(0).description()).isEqualTo("Test match");
    }

    @Test
    void updateReservation_Match_ShouldSucceed() {
        // Given
        Long reservationId = 1L;
        Long courtId = 1L;
        UpdateReservationRequestDTO request = new UpdateReservationRequestDTO(
                Instant.parse("2026-01-20T11:00:00Z"),
                90L,
                ReservationType.MATCH,
                "Updated match description",
                List.of(1L),
                null,
                courtId
        );

        Reservation existingReservation = new Reservation(
                reservationId,
                court,
                Instant.parse("2026-01-20T10:00:00Z"),
                Instant.parse("2026-01-20T11:00:00Z"),
                ReservationType.MATCH,
                "Original description",
                List.of(),
                null,
                "#FF0000"
        );

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(existingReservation));
        when(courtRepository.existsById(courtId)).thenReturn(true);
        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(playerProfileRepository.findByPersonId(1L)).thenReturn(Optional.of(playerProfile1));
        when(reservationRepository.existsByCourtIdAndTimeRangeOverlapExcludingReservation(any(), any(), any(), any())).thenReturn(false);

        ReservationDTO result = reservationService.updateReservation(reservationId, request);

        assertThat(result.type()).isEqualTo(ReservationType.MATCH);
        assertThat(result.description()).isEqualTo("Updated match description");
    }

    @Test
    void updateReservation_Lesson_ShouldSucceed() {
        // Given
        Long reservationId = 1L;
        Long courtId = 1L;
        UpdateReservationRequestDTO request = new UpdateReservationRequestDTO(
                Instant.parse("2026-01-20T11:00:00Z"),
                90L,
                ReservationType.LESSON,
                "Updated lesson description",
                List.of(1L),
                3L,
                courtId
        );

        Reservation existingReservation = new Reservation(
                reservationId,
                court,
                Instant.parse("2026-01-20T10:00:00Z"),
                Instant.parse("2026-01-20T11:00:00Z"),
                ReservationType.LESSON,
                "Original lesson",
                List.of(playerProfile1),
                coachProfile,
                "#00FF00"
        );

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(existingReservation));
        when(courtRepository.existsById(courtId)).thenReturn(true);
        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(playerProfileRepository.findByPersonId(1L)).thenReturn(Optional.of(playerProfile1));
        when(coachProfileRepository.findByPersonId(3L)).thenReturn(Optional.of(coachProfile));
        when(reservationRepository.existsByCourtIdAndTimeRangeOverlapExcludingReservation(any(), any(), any(), any())).thenReturn(false);

        ReservationDTO result = reservationService.updateReservation(reservationId, request);

        assertThat(result.type()).isEqualTo(ReservationType.LESSON);
        assertThat(result.description()).isEqualTo("Updated lesson description");
    }

    @Test
    void updateReservation_WhenReservationNotFound_ShouldThrowResourceNotFoundException() {
        // Given
        Long reservationId = 999L;
        Long courtId = 1L;
        UpdateReservationRequestDTO request = new UpdateReservationRequestDTO(
                Instant.parse("2026-01-20T11:00:00Z"),
                90L,
                ReservationType.MATCH,
                "Updated description",
                null,
                null,
                courtId
        );

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.updateReservation(reservationId, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Reservation not found with id: " + reservationId);
    }

    @Test
    void updateReservation_WhenCourtChanges_ShouldSucceed() {
        // Given
        Long reservationId = 1L;
        Long newCourtId = 2L; // Different court
        UpdateReservationRequestDTO request = new UpdateReservationRequestDTO(
                Instant.parse("2026-01-20T11:00:00Z"),
                90L,
                ReservationType.MATCH,
                "Updated description",
                List.of(1L),
                null,
                newCourtId
        );

        Reservation existingReservation = new Reservation(
                reservationId,
                court, // court has id = 1L
                Instant.parse("2026-01-20T10:00:00Z"),
                Instant.parse("2026-01-20T11:00:00Z"),
                ReservationType.MATCH,
                "Original description",
                List.of(),
                null,
                "#FF0000"
        );

        Court newCourt = new Court(newCourtId, "Court 2");

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(existingReservation));
        when(courtRepository.existsById(newCourtId)).thenReturn(true);
        when(courtRepository.findById(newCourtId)).thenReturn(Optional.of(newCourt));
        when(playerProfileRepository.findByPersonId(1L)).thenReturn(Optional.of(playerProfile1));
        when(reservationRepository.existsByCourtIdAndTimeRangeOverlapExcludingReservation(any(), any(), any(), any())).thenReturn(false);

        // When
        ReservationDTO result = reservationService.updateReservation(reservationId, request);

        // Then
        assertThat(result.type()).isEqualTo(ReservationType.MATCH);
        assertThat(result.description()).isEqualTo("Updated description");
        verify(courtRepository).findById(newCourtId);
    }

    @Test
    void updateReservation_WhenTimeConflicts_ShouldThrowConflictException() {
        // Given
        Long reservationId = 1L;
        Long courtId = 1L;
        UpdateReservationRequestDTO request = new UpdateReservationRequestDTO(
                Instant.parse("2026-01-20T11:00:00Z"),
                90L,
                ReservationType.MATCH,
                "Updated description",
                List.of(1L),
                null,
                courtId
                
        );

        Reservation existingReservation = new Reservation(
                reservationId,
                court,
                Instant.parse("2026-01-20T10:00:00Z"),
                Instant.parse("2026-01-20T11:00:00Z"),
                ReservationType.MATCH,
                "Original description",
                List.of(),
                null,
                "#FF0000"
        );

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(existingReservation));
        when(courtRepository.existsById(courtId)).thenReturn(true);
        when(reservationRepository.existsByCourtIdAndTimeRangeOverlapExcludingReservation(any(), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> reservationService.updateReservation(reservationId, request))
                .isInstanceOf(ReservationConflictException.class);
    }

    @Test
    void updateReservation_Match_WithCoach_ShouldFail() {
        // Given
        Long reservationId = 1L;
        Long courtId = 1L;
        UpdateReservationRequestDTO request = new UpdateReservationRequestDTO(
                Instant.parse("2026-01-20T11:00:00Z"),
                90L,
                ReservationType.MATCH,
                "Updated match",
                List.of(1L),
                3L, // Coach should not be allowed for matches
                courtId
        );

        Reservation existingReservation = new Reservation(
                reservationId,
                court,
                Instant.parse("2026-01-20T10:00:00Z"),
                Instant.parse("2026-01-20T11:00:00Z"),
                ReservationType.MATCH,
                "Original description",
                List.of(),
                null,
                "#FF0000"
        );

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(existingReservation));
        when(courtRepository.existsById(courtId)).thenReturn(true);

        assertThatThrownBy(() -> reservationService.updateReservation(reservationId, request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("For matches: coach must be null");
    }

    @Test
    void updateReservation_Lesson_WithoutCoach_ShouldFail() {
       
        Long reservationId = 1L;
        Long courtId = 1L;
        UpdateReservationRequestDTO request = new UpdateReservationRequestDTO(
                Instant.parse("2026-01-20T11:00:00Z"),
                90L,
                ReservationType.LESSON,
                "Updated lesson",
                List.of(1L),
                null, // Coach is required for lessons
                courtId
        );

        Reservation existingReservation = new Reservation(
                reservationId,
                court,
                Instant.parse("2026-01-20T10:00:00Z"),
                Instant.parse("2026-01-20T11:00:00Z"),
                ReservationType.LESSON,
                "Original lesson",
                List.of(playerProfile1),
                coachProfile,
                "#00FF00"
        );

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(existingReservation));
        when(courtRepository.existsById(courtId)).thenReturn(true);

        assertThatThrownBy(() -> reservationService.updateReservation(reservationId, request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("For lessons: coach is required");
    }

}
