package com.gardey.tennis_sheet.dtos;

public record AuthResponseDTO(String accessToken, String tokenType, long expiresIn, CurrentUserDTO user) {

    public static final String BEARER = "Bearer";
}
