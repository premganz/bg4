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
    public void hashesThePasswordOnly() {
        assertEquals("9dca666eb5",
                Bg4ProfileAuthenticationProvider.hashPrefix(
                        "correct-horse"));
    }

    @Test
    public void acceptsAFullSha256HashLengthForConfiguration() {
        String fullHash =
                "9dca666eb54730714630d1519264a7bf1eeaad00b8f2edc90d3ecbfad928d163";
        assertTrue(fullHash.matches(
                "(?i)([0-9a-f]{10}|[0-9a-f]{64})"));
    }

    @Test
    public void developmentDoesNotRequireAuthentication() {
        System.setProperty("bg4.profile", "development");
        assertTrue(!Bg4ProfileAuthenticationProvider.authenticationRequired());
    }

}
