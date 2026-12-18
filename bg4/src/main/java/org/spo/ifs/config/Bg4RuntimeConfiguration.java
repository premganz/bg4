package org.spo.ifs.config;

public final class Bg4RuntimeConfiguration {

    private Bg4RuntimeConfiguration() {
    }

    public static String profile() {
        return Bg4ProfileAuthenticationProvider.getProfile();
    }

    public static int primaryPort() {
        return port("BG4_PRIMARY_PORT", "bg4.primaryPort",
                "staging".equals(profile()) ? 8189 : 8089);
    }

    public static int secondaryPort() {
        return port("BG4_SECONDARY_PORT", "bg4.secondaryPort",
                "staging".equals(profile()) ? 8190 : 8090);
    }

    public static String primaryCmsPath() {
        return path("BG4_CMS1_DIR", "bg4.cms1Dir", "cms1");
    }

    public static String secondaryCmsPath() {
        return path("BG4_CMS2_DIR", "bg4.cms2Dir", "cms2");
    }

    private static int port(String environmentName, String propertyName,
            int defaultValue) {
        String value = value(environmentName, propertyName);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }

        try {
            int port = Integer.parseInt(value.trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("outside valid range");
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    environmentName + " must be a valid TCP port, got: "
                            + value,
                    exception);
        }
    }

    private static String path(String environmentName, String propertyName,
            String cmsDirectory) {
        String configuredPath = value(environmentName, propertyName);
        if (configuredPath != null && !configuredPath.trim().isEmpty()) {
            return configuredPath.trim();
        }
        return System.getProperty("user.dir")
                + "/src/main/resources/data-cms/" + cmsDirectory;
    }

    private static String value(String environmentName, String propertyName) {
        return System.getProperty(propertyName, System.getenv(environmentName));
    }
}
