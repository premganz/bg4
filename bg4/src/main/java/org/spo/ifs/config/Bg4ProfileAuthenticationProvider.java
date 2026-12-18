package org.spo.ifs.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public class Bg4ProfileAuthenticationProvider implements AuthenticationProvider {

    private static final String PROFILE_PROPERTY = "bg4.profile";
    private static final String PROFILE_ENVIRONMENT_VARIABLE = "BG4_PROFILE";
    private static final String ADMIN_USERNAME = "admin";

    private final Set<String> passwordHashes;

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
        String suppliedHash = hashPrefix(password);

        if (!constantTimeEquals(ADMIN_USERNAME, username)
                || !containsHash(passwordHashes, suppliedHash)) {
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

    private static Set<String> loadPasswordHashes(String profile) {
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

        Set<String> hashes = new HashSet<>();
        for (String key : properties.stringPropertyNames()) {
            String hash = properties.getProperty(key);
            if (!key.matches("auth[0-9]+")
                    || hash == null
                    || !hash.matches("(?i)([0-9a-f]{10}|[0-9a-f]{64})")) {
                throw new IllegalStateException(
                        "Invalid SHA-256 hash or 10-character prefix for "
                                + key + " in " + resourceName);
            }
            hashes.add(hash.substring(0, 10).toLowerCase());
        }
        if (hashes.isEmpty()) {
            throw new IllegalStateException(
                    "No password hashes configured in " + resourceName);
        }
        return hashes;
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

    private static boolean containsHash(Set<String> expectedHashes,
            String suppliedHash) {
        boolean matched = false;
        for (String expectedHash : expectedHashes) {
            matched |= constantTimeEquals(expectedHash, suppliedHash);
        }
        return matched;
    }
}
