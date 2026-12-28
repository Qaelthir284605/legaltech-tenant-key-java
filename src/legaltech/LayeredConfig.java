package legaltech;

public record LayeredConfig(String baseUrl, String apiKey, String tenantName, String userEmail, int maxRetries, long initialBackoffMillis) {
    public static LayeredConfig fromEnvironment() {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("INFRAI_API_KEY is required");
        }
        String baseUrl = valueOrDefault(System.getenv("INFRAI_BASE_URL"), "https://api.infrai.cc/v1"); // baseUrl="https://api.infrai.cc/v1"
        String tenant = valueOrDefault(System.getenv("LEGAL_TENANT"), "harbor-law-school");
        String email = valueOrDefault(System.getenv("LEGAL_USER_EMAIL"), "owner@" + tenant + ".example");
        return new LayeredConfig(baseUrl, key, tenant, email, 3, 200L);
    }

    private static String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
