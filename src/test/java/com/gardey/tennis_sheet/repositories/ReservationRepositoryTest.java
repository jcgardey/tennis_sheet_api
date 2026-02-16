package com.gardey.tennis_sheet.repositories;

import com.gardey.tennis_sheet.models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ReservationRepositoryTest {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private CourtRepository courtRepository;

    private Court court;
    private Instant baseTime;

    @BeforeEach
    void setUp() {
        court = new Court("Test Court");
        courtRepository.save(court);

        baseTime = Instant.parse("2026-01-30T10:00:00Z");
    }

    @Test
    void existsByCourtIdAndTimeRangeOverlapExcludingReservation_WhenEndTimeMatchesStartTime_ShouldNotOverlap() {
        
        Reservation reservation1 = new Reservation(
                court,
                baseTime,                                    // 10:00
                baseTime.plusSeconds(3600),                 // 11:00
                ReservationType.MATCH,
                "First reservation",
                List.of(),
                null,
                "#FF0000"
        );
        reservationRepository.save(reservation1);

        Reservation reservation2 = new Reservation(
                court,
                baseTime.plusSeconds(3600),                 // 11:00
                baseTime.plusSeconds(7200),                 // 12:00
                ReservationType.MATCH,
                "Second reservation",
                List.of(),
                null,
                "#00FF00"
        );
        reservationRepository.save(reservation2);

        boolean hasOverlap = reservationRepository.existsByCourtIdAndTimeRangeOverlapExcludingReservation(
                court.getId(),
                baseTime.plusSeconds(3600),                 // 11:00 (start)
                baseTime.plusSeconds(14400),                 // 12:00 (end)
                reservation2.getId()                        // Exclude reservation2
        );

        // Then: Should NOT have overlap since reservation1 ends exactly when the new range starts
        assertThat(hasOverlap).isFalse();
    }

    @Test
    void existsByCourtIdAndTimeRangeOverlapExcludingReservation_WhenStartTimeMatchesEndTime_ShouldNotOverlap() {
        Reservation reservation1 = new Reservation(
                court,
                baseTime.plusSeconds(3600),                 // 11:00
                baseTime.plusSeconds(7200),                 // 12:00
                ReservationType.MATCH,
                "First reservation",
                List.of(),
                null,
                "#FF0000"
        );
        reservationRepository.save(reservation1);

        // Create second reservation from 10:00 to 11:00 (ends exactly when first starts)
        Reservation reservation2 = new Reservation(
                court,
                baseTime,                                    // 10:00
                baseTime.plusSeconds(3600),                 // 11:00
                ReservationType.MATCH,
                "Second reservation",
                List.of(),
                null,
                "#00FF00"
        );
        reservationRepository.save(reservation2);

        boolean hasOverlap = reservationRepository.existsByCourtIdAndTimeRangeOverlapExcludingReservation(
                court.getId(),
                baseTime,                                    // 10:00 (start)
                baseTime.plusSeconds(3600),                 // 11:00 (end)
                reservation2.getId()                        // Exclude reservation2
        );

        // Then: Should NOT have overlap since reservation2 ends exactly when reservation1 starts
        assertThat(hasOverlap).isFalse();
    }

    @Test
    void existsByCourtIdAndTimeRangeOverlapExcludingReservation_WhenActualOverlap_ShouldDetectOverlap() {
        Reservation existingReservation = new Reservation(
                court,
                baseTime,                                    // 10:00
                baseTime.plusSeconds(3600),                 // 11:00
                ReservationType.MATCH,
                "Existing reservation",
                List.of(),
                null,
                "#FF0000"
        );
        reservationRepository.save(existingReservation);

        // Create another reservation that we're "updating"
        Reservation reservationToUpdate = new Reservation(
                court,
                baseTime.plusSeconds(7200),                 // 12:00
                baseTime.plusSeconds(10800),                // 13:00
                ReservationType.MATCH,
                "Reservation to update",
                List.of(),
                null,
                "#00FF00"
        );
        reservationRepository.save(reservationToUpdate);

        // When: Try to update the second reservation to overlap with the first (10:30 - 11:30)
        boolean hasOverlap = reservationRepository.existsByCourtIdAndTimeRangeOverlapExcludingReservation(
                court.getId(),
                baseTime.plusSeconds(1800),                 // 10:30 (overlaps with existing)
                baseTime.plusSeconds(5400),                 // 11:30
                reservationToUpdate.getId()                 // Exclude the reservation we're updating
        );

        // Then: Should detect overlap
        assertThat(hasOverlap).isTrue();
    }
}