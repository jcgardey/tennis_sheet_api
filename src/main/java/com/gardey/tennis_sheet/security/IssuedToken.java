package com.gardey.tennis_sheet.security;

public record IssuedToken(String token, long expiresIn) {
}
