package org.spo.ifs.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

public class Bg4RuntimeConfigurationTest {

    @After
    public void clearProperties() {
        System.clearProperty("bg4.profile");
        System.clearProperty("bg4.primaryPort");
        System.clearProperty("bg4.secondaryPort");
        System.clearProperty("bg4.cms1Dir");
        System.clearProperty("bg4.cms2Dir");
    }

    @Test
    public void usesDevelopmentDefaultsWithoutAProfile() {
        assertEquals("development", Bg4RuntimeConfiguration.profile());
        assertEquals(8089, Bg4RuntimeConfiguration.primaryPort());
        assertEquals(8090, Bg4RuntimeConfiguration.secondaryPort());
        assertTrue(Bg4RuntimeConfiguration.primaryCmsPath().endsWith(
                "/src/main/resources/data-cms/cms1"));
        assertTrue(Bg4RuntimeConfiguration.secondaryCmsPath().endsWith(
                "/src/main/resources/data-cms/cms2"));
    }

    @Test
    public void usesStagingPortDefaults() {
        System.setProperty("bg4.profile", "staging");

        assertEquals(8189, Bg4RuntimeConfiguration.primaryPort());
        assertEquals(8190, Bg4RuntimeConfiguration.secondaryPort());
    }

    @Test
    public void allowsProfileValuesToBeOverridden() {
        System.setProperty("bg4.profile", "production");
        System.setProperty("bg4.primaryPort", "9089");
        System.setProperty("bg4.secondaryPort", "9090");
        System.setProperty("bg4.cms1Dir", "/srv/bg4/cms1");
        System.setProperty("bg4.cms2Dir", "/srv/bg4/cms2");

        assertEquals(9089, Bg4RuntimeConfiguration.primaryPort());
        assertEquals(9090, Bg4RuntimeConfiguration.secondaryPort());
        assertEquals("/srv/bg4/cms1",
                Bg4RuntimeConfiguration.primaryCmsPath());
        assertEquals("/srv/bg4/cms2",
                Bg4RuntimeConfiguration.secondaryCmsPath());
    }
}
