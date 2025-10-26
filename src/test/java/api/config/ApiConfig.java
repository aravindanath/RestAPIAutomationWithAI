package api.config;

import io.restassured.RestAssured;

/**
 * API configuration helper. Sets Rest Assured base URI and common settings.
 *
 * Note: The real API base URL should be provided by the caller using the
 * system property "api.baseUrl", e.g. -Dapi.baseUrl=https://api.example.com
 */
public class ApiConfig {
    public static final String BASE_URL = System.getProperty("api.baseUrl", "https://thinking-tester-contact-list.herokuapp.com/contacts");

    public static void init() {
        RestAssured.baseURI = BASE_URL;
        // Additional global configuration could be added here (timeouts, proxies, logging)
    }
}

