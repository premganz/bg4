package org.spo.ifs.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Properties;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public class Bg4ProfileAuthenticationProvider implements AuthenticationProvider {

    private static final String PROFILE_PROPERTY = "bg4.profile";
    private static final String PROFILE_ENVIRONMENT_VARIABLE = "BG4_PROFILE";

    private final Properties passwordHashes;

    public Bg4ProfileAuthenticationProvider() {
        passwordHashes = loadPasswordHashes(getProfile());
    }

    public static String getProfile() {
        String profile = System.getProperty(
                PROFILE_PROPERTY,
                System.getenv(PROFILE_ENVIRONMENT_VARIABLE));
        if (profile == null || profile.trim().isEmpty()) {
            return "development";
        }
        return profile.trim().toLowerCase();
    }

    public static boolean authenticationRequired() {
        String profile = getProfile();
        return !"development".equals(profile) && !"dev".equals(profile);
    }

    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {
        String username = authentication.getName();
        String password = String.valueOf(authentication.getCredentials());
        String expectedHash = passwordHashes.getProperty(username);

        if (expectedHash == null
                || !constantTimeEquals(expectedHash.substring(0, 10).toLowerCase(),
                        hashPrefix(username + password))) {
            throw new BadCredentialsException("Invalid username or password");
        }

        return new UsernamePasswordAuthenticationToken(
                username,
                null,
                java.util.Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_USER")));
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class
                .isAssignableFrom(authentication);
    }

    private static Properties loadPasswordHashes(String profile) {
        String resourceName = "/security-" + profile + ".properties";
        Properties properties = new Properties();

        try (InputStream input = Bg4ProfileAuthenticationProvider.class
                .getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new IllegalStateException(
                        "Missing security configuration: " + resourceName);
            }
            properties.load(input);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Cannot load security configuration: " + resourceName,
                    exception);
        }

        for (String username : properties.stringPropertyNames()) {
            String hash = properties.getProperty(username);
            if (username.trim().isEmpty()
                    || hash == null
                    || !hash.matches("(?i)([0-9a-f]{10}|[0-9a-f]{64})")) {
                throw new IllegalStateException(
                        "Invalid SHA-256 hash or 10-character prefix for user "
                                + username + " in " + resourceName);
            }
        }
        if (properties.isEmpty()) {
            throw new IllegalStateException(
                    "No password hashes configured in " + resourceName);
        }
        return properties;
    }

    static String hashPrefix(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(
                    input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(64);
            for (byte value : bytes) {
                hex.append(String.format("%02x", value & 0xff));
            }
            return hex.substring(0, 10);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is not available", exception);
        }
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = actual.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, actualBytes);
    }
}
