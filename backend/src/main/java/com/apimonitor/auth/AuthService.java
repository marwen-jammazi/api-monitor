package com.apimonitor.auth;

import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final GuestRateLimiter guestRateLimiter;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       GuestRateLimiter guestRateLimiter) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.guestRateLimiter = guestRateLimiter;
    }

    public TokenResponse register(CredentialsRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User user = users.save(new User(email, encoder.encode(request.password()), false));
        return jwt.issue(user);
    }

    public TokenResponse login(CredentialsRequest request) {
        User user = users.findByEmail(normalize(request.email()))
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return jwt.issue(user);
    }

    public TokenResponse guest(String clientIp) {
        if (!guestRateLimiter.allow(clientIp)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many demo logins from your network, try again later");
        }
        String email = "guest-" + UUID.randomUUID() + "@guest.invalid";
        // nobody knows this random password, so the account can only be used through its token
        User user = users.save(new User(email, encoder.encode(UUID.randomUUID().toString()), true));
        return jwt.issue(user);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}