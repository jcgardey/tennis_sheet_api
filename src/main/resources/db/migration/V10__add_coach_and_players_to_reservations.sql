ALTER TABLE reservations ADD COLUMN coach_profile_id BIGINT;
ALTER TABLE reservations ADD CONSTRAINT fk_reservations_coach_profiles_id  
    FOREIGN KEY (coach_profile_id) REFERENCES coach_profiles(id);

-- Create reservation_players junction table
CREATE TABLE reservation_players (
    reservation_id BIGINT NOT NULL,
    player_profile_id BIGINT NOT NULL,
    PRIMARY KEY (reservation_id, player_profile_id),
    CONSTRAINT fk_reservation_players_reservation_id FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    CONSTRAINT fk_reservation_players_player_profiles_id FOREIGN KEY (player_profile_id) REFERENCES player_profiles(id) ON DELETE CASCADE
);