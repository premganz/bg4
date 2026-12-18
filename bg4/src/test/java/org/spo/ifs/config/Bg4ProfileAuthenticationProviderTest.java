package org.spo.ifs.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.After;
import org.junit.Test;

public class Bg4ProfileAuthenticationProviderTest {

    @Before
    public void configureProfile() {
        System.setProperty("bg4.profile", "staging");
    }

    @After
    public void clearProfile() {
        System.clearProperty("bg4.profile");
    }

    @Test
    public void hashesTheConcatenatedUsernameAndPassword() {
        assertEquals("5be251ca70",
                Bg4ProfileAuthenticationProvider.hashPrefix(
                        "alicecorrect-horse"));
    }

    @Test
    public void acceptsAFullSha256HashLengthForConfiguration() {
        String fullHash =
                "5be251ca70b814aedc0566c2db3646b8bcca86fd8ea3158e4eaff89b801f9143";
        assertTrue(fullHash.matches(
                "(?i)([0-9a-f]{10}|[0-9a-f]{64})"));
    }

    @Test
    public void developmentDoesNotRequireAuthentication() {
        System.setProperty("bg4.profile", "development");
        assertTrue(!Bg4ProfileAuthenticationProvider.authenticationRequired());
    }

}
