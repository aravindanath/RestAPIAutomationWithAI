package api.tests;

import api.config.ApiConfig;
import api.config.ApiEndpoints;
import api.pojo.*;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * TestNG test class using Rest Assured to test Add User, Log In and Add Contact APIs.
 *
 * Notes and assumptions:
 * - Base URL is read from system property 'api.baseUrl' or defaults to https://api.example.com
 *   You can override when running tests: -Dapi.baseUrl=https://your.api.host
 * - Endpoints are assumed to be '/api/addUser', '/api/login', '/api/addContact'.
 *   If the real endpoints are different, update `ApiEndpoints` constants.
 * - Tests cover positive, negative and edge cases as requested.
 * - This class uses POJOs in `api.pojo` for response deserialization. For requests, maps are used
 *   to avoid requiring builder() factory methods on request POJOs.
 */
public class UserApiTests {

    // Test data shared across tests
    private static String testUserEmail;
    private static String testUserPassword = "P@ssw0rd!123";
    private static String testUserId;
    private static String authToken; // returned by login

    @BeforeClass
    public void setup() {
        // Initialize Rest Assured base URI
        ApiConfig.init();
        // Generate a unique test email to avoid collisions
        testUserEmail = "resttest+" + Instant.now().getEpochSecond() + "@example.com";

        // Attempt to create a baseline test user for login/contact tests. If the call fails
        // the dependent tests will still run and assert failure conditions.
        try {
            Map<String, Object> user = makeUserMap("rest_test_user", testUserEmail, testUserPassword, "9999999999");

            Response resp = given()
                    .contentType("application/json")
                    .body(user)
                    .when()
                    .post(ApiEndpoints.ADD_USER);

            if (resp != null && (resp.getStatusCode() == 201 || resp.getStatusCode() == 200)) {
                UserResponse ur = resp.as(UserResponse.class);
                testUserId = ur.getId();
            }
        } catch (Exception e) {
            // keep fields null — tests will assert appropriately
            System.err.println("[setup] Could not create baseline user: " + e.getMessage());
        }
    }

    // --------------------------- Add User tests ---------------------------

    @Test(description = "Add User - Positive: Verify adding a user with valid data (POST /api/addUser)")
    public void addUser_positive() {
        Map<String, Object> req = makeUserMap(
                "automation_user",
                "automation+" + Instant.now().getEpochSecond() + "@example.com",
                "SecureP@ss123",
                "8887776666"
        );

        Response response = given()
                .contentType("application/json")
                .body(req)
                .when()
                .post(ApiEndpoints.ADD_USER);

        // Expected: 201 Created (or 200 OK depending on API). Assert that we received success code
        int status = response.getStatusCode();
        Assert.assertTrue(status == 201 || status == 200, "Expected 201 or 200 but got " + status);

        // Deserialize and assert response fields
        UserResponse ur = response.as(UserResponse.class);
        Assert.assertNotNull(ur, "Response should deserialize to UserResponse");
        Assert.assertNotNull(ur.getId(), "New user should have an ID");
        Assert.assertEquals(ur.getEmail(), req.get("email"), "Returned email should match request");
    }

    @Test(description = "Add User - Negative: Missing required field (email) should return 4xx")
    public void addUser_negative_missingEmail() {
        Map<String, Object> req = makeUserMap(
                "no_email_user",
                null,
                "Pass1234",
                "7776665555"
        );

        Response response = given()
                .contentType("application/json")
                .body(req)
                .when()
                .post(ApiEndpoints.ADD_USER);

        int status = response.getStatusCode();
        // Expecting validation error 400 Bad Request
        Assert.assertTrue(status == 400 || (status >= 400 && status < 500), "Expected 4xx client error but got " + status);

        // Assert presence of an error message if API returns one
        try {
            UserResponse ur = response.as(UserResponse.class);
            Assert.assertTrue(ur.getMessage() != null && !ur.getMessage().isEmpty(), "Expected an error message in response");
        } catch (Exception ignored) {
            // If deserialization fails, we still accept a 4xx status as validation
        }
    }

    @Test(description = "Add User - Edge: Very long username / special characters")
    public void addUser_edge_longUsername() {
        String longUsername = "u".repeat(500); // 500 chars

        Map<String, Object> req = makeUserMap(
                longUsername,
                "longuser+" + Instant.now().getEpochSecond() + "@example.com",
                "EdgeP@ss1",
                "1112223333"
        );

        Response response = given()
                .contentType("application/json")
                .body(req)
                .when()
                .post(ApiEndpoints.ADD_USER);

        int status = response.getStatusCode();
        // Edge: API may accept or reject long input; assert that we get either success or a clear validation error
        Assert.assertTrue(status == 201 || status == 200 || (status >= 400 && status < 500), "Unexpected status code: " + status);

        // If success, ensure id returned; if validation error, ensure message present
        if (status == 201 || status == 200) {
            UserResponse ur = response.as(UserResponse.class);
            Assert.assertNotNull(ur.getId(), "Expected ID on successful creation");
        } else {
            try {
                UserResponse ur = response.as(UserResponse.class);
                Assert.assertTrue(ur.getMessage() != null && !ur.getMessage().isEmpty(), "Expected validation message");
            } catch (Exception ignored) {
            }
        }
    }

    // --------------------------- Login tests ---------------------------

    @Test(description = "Login - Positive: Verify login with valid credentials (POST /api/login)")
    public void login_positive() {
        // Use the test user created in setup if available; otherwise create a new one inline
        String email = testUserEmail;
        String password = testUserPassword;

        if (email == null) {
            // create an ad-hoc user for login
            email = "loginuser+" + Instant.now().getEpochSecond() + "@example.com";
            password = "LoginP@ss123";
            Map<String, Object> newUser = makeUserMap("login_user", email, password, "6665554444");

            given().contentType("application/json").body(newUser).when().post(ApiEndpoints.ADD_USER);
        }

        Map<String, Object> req = makeLoginMap(email, password);

        Response response = given()
                .contentType("application/json")
                .body(req)
                .when()
                .post(ApiEndpoints.LOGIN);

        int status = response.getStatusCode();
        Assert.assertTrue(status == 200 || status == 201, "Expected successful login status but got " + status);

        LoginResponse lr = response.as(LoginResponse.class);
        Assert.assertNotNull(lr.getToken(), "Login should return an auth token");

        // Save token for other tests
        authToken = lr.getToken();
    }

    @Test(description = "Login - Negative: Invalid password should return 401 Unauthorized")
    public void login_negative_invalidPassword() {
        Map<String, Object> req = makeLoginMap(
                testUserEmail == null ? "nonexistent@example.com" : testUserEmail,
                "wrongPassword"
        );

        Response response = given()
                .contentType("application/json")
                .body(req)
                .when()
                .post(ApiEndpoints.LOGIN);

        int status = response.getStatusCode();
        Assert.assertTrue(status == 401 || (status >= 400 && status < 500), "Expected 401 or other client error but got " + status);
    }

    @Test(description = "Login - Edge: Very long password / special chars")
    public void login_edge_longPassword() {
        String longPass = "P@" + "p".repeat(1000);
        Map<String, Object> req = makeLoginMap(
                testUserEmail == null ? "edgeuser@example.com" : testUserEmail,
                longPass
        );

        Response response = given()
                .contentType("application/json")
                .body(req)
                .when()
                .post(ApiEndpoints.LOGIN);

        int status = response.getStatusCode();
        // Expect either authentication failure or server-side validation
        Assert.assertTrue(status == 401 || (status >= 400 && status < 600), "Unexpected status code: " + status);
    }

    // --------------------------- Add Contact tests ---------------------------

    @Test(description = "Add Contact - Positive: Add a contact for a user with valid auth token")
    public void addContact_positive() {
        // Ensure we have an auth token; attempt to login if missing
        if (authToken == null) {
            login_positive();
            Assert.assertNotNull(authToken, "Auth token required for addContact_positive");
        }

        // Use a userId if available, otherwise rely on token (API-dependent)
        String ownerId = testUserId != null ? testUserId : "";

        Map<String, Object> req = makeContactMap(
                ownerId,
                "John Doe",
                "johndoe+" + Instant.now().getEpochSecond() + "@example.com",
                "1231231234",
                "123 Test St"
        );

        Response response = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + authToken)
                .body(req)
                .when()
                .post(ApiEndpoints.ADD_CONTACT);

        int status = response.getStatusCode();
        Assert.assertTrue(status == 201 || status == 200, "Expected success but got " + status);

        ContactResponse cr = response.as(ContactResponse.class);
        Assert.assertNotNull(cr.getId(), "Contact should have an ID after successful creation");
    }

    @Test(description = "Add Contact - Negative: Missing required fields (name) should return 4xx")
    public void addContact_negative_missingName() {
        if (authToken == null) {
            login_positive();
            Assert.assertNotNull(authToken, "Auth token required for addContact_negative_missingName");
        }

        Map<String, Object> req = makeContactMap(
                testUserId == null ? "" : testUserId,
                null,
                "no_name+" + Instant.now().getEpochSecond() + "@example.com",
                "0001112222",
                "Unknown"
        );

        Response response = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + authToken)
                .body(req)
                .when()
                .post(ApiEndpoints.ADD_CONTACT);

        int status = response.getStatusCode();
        Assert.assertTrue(status >= 400 && status < 500, "Expected client error for missing name but got " + status);
    }

    @Test(description = "Add Contact - Edge: Special characters and extremely long address")
    public void addContact_edge_longAddress() {
        if (authToken == null) {
            login_positive();
            Assert.assertNotNull(authToken, "Auth token required for addContact_edge_longAddress");
        }

        String longAddress = "Addr ".repeat(500); // long address
        Map<String, Object> req = makeContactMap(
                testUserId == null ? "" : testUserId,
                "Special Chars !@#$%^&*()_+",
                "special+" + Instant.now().getEpochSecond() + "@example.com",
                "9998887777",
                longAddress
        );

        Response response = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + authToken)
                .body(req)
                .when()
                .post(ApiEndpoints.ADD_CONTACT);

        int status = response.getStatusCode();
        // API may accept or reject; ensure we receive a clear success or validation error
        Assert.assertTrue(status == 201 || status == 200 || (status >= 400 && status < 500), "Unexpected status: " + status);
    }

    // --- Helper factory methods to avoid requiring builder() on request POJOs ---

    private Map<String, Object> makeUserMap(String username, String email, String password, String phone) {
        Map<String, Object> m = new HashMap<>();
        if (username != null) m.put("username", username);
        if (email != null) m.put("email", email);
        if (password != null) m.put("password", password);
        if (phone != null) m.put("phone", phone);
        return m;
    }

    private Map<String, Object> makeLoginMap(String emailOrPhone, String password) {
        Map<String, Object> m = new HashMap<>();
        if (emailOrPhone != null) m.put("emailOrPhone", emailOrPhone);
        if (password != null) m.put("password", password);
        return m;
    }

    private Map<String, Object> makeContactMap(String userId, String name, String email, String phone, String address) {
        Map<String, Object> m = new HashMap<>();
        if (userId != null) m.put("userId", userId);
        if (name != null) m.put("name", name);
        if (email != null) m.put("email", email);
        if (phone != null) m.put("phone", phone);
        if (address != null) m.put("address", address);
        return m;
    }
}
