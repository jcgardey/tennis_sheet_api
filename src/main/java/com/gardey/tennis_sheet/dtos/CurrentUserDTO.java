package com.gardey.tennis_sheet.dtos;

import com.gardey.tennis_sheet.models.Role;

import java.util.Set;

public record CurrentUserDTO(Long id, Long personId, String name, String email, Set<Role> roles) {
}
