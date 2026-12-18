package com.gardey.tennis_sheet.models;

/**
 * Roles aren't stored: {@link User#getRoles()} derives them from the admin flag and
 * the person's profiles, so a user can be a player and a coach at the same time.
 */
public enum Role {
    ADMIN,
    COACH,
    PLAYER;

    public String authority() {
        return "ROLE_" + name();
    }
}
