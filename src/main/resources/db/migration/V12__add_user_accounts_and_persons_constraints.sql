-- One account per person
ALTER TABLE user_accounts ADD CONSTRAINT uq_user_accounts_person_id UNIQUE (person_id);

-- Emails identify users at login; PersonService already rejects duplicates (case-insensitive)
ALTER TABLE persons ADD CONSTRAINT uq_persons_email UNIQUE (email);
