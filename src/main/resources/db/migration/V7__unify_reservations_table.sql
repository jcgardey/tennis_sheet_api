-- Add new columns to reservations table
ALTER TABLE reservations ADD COLUMN type VARCHAR(20) NOT NULL DEFAULT 'MATCH';
ALTER TABLE reservations ADD COLUMN description VARCHAR(500);

-- Migrate data from matches table to reservations
UPDATE reservations 
SET description = (
    SELECT player_name 
    FROM matches 
    WHERE matches.id = reservations.id
)
WHERE id IN (SELECT id FROM matches);

-- Drop matches table (data already migrated)
DROP TABLE matches;