package nl.woningmatch.woningmatch.API;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import nl.woningmatch.woningmatch.Preference.Repository.PreferenceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.containers.PostgreSQLContainer;

import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("test")
class PreferenceApiTest {

    private static final String PREFERENCES_URL = "/api/preferences";
    private static final String REGISTER_URL = "/api/auth/register";
    private static final String LOGIN_URL = "/api/auth/login";
    private static final String CSRF_URL = "/api/auth/csrf";

    private static final String PASSWORD = "12345678";

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {

        registry.add(
                "spring.datasource.url",
                POSTGRES::getJdbcUrl
        );

        registry.add(
                "spring.datasource.username",
                POSTGRES::getUsername
        );

        registry.add(
                "spring.datasource.password",
                POSTGRES::getPassword
        );
    }

    @LocalServerPort
    private int port;

    @Autowired
    private PreferenceRepository preferenceRepository;

    @BeforeEach
    void setUp() {

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
    }

    // ==========================================
    // CREATE PREFERENCES
    // ==========================================

    @Test
    @DisplayName("API TC-01.1: Geldige voorkeuren aanmaken geeft 201")
    void createPreferences_WithValidData_ReturnsCreated() {

        // Arrange
        String jwt = registerAndLogin();

        Map<String, Object> body = validPreferenceBody();

        long countBefore = preferenceRepository.count();

        // Act
        Response response = postPreferences(jwt, body);

        // Assert
        response.then()
                .statusCode(201)
                .body("id", notNullValue());

        assertPreferenceResponse(response, body);

        // Controleren of de voorkeuren in de database bestaan
        Long preferenceId = response.jsonPath().getLong("id");

        assertTrue(
                preferenceRepository.existsById(preferenceId)
        );

        assertEquals(
                countBefore + 1,
                preferenceRepository.count()
        );
    }

    @Test
    @DisplayName("API TC-01.2: Dubbele voorkeuren geven 409")
    void createPreferences_WhenPreferencesAlreadyExist_ReturnsConflict() {

        // Arrange
        String jwt = registerAndLogin();

        postPreferences(jwt, validPreferenceBody())
                .then()
                .statusCode(201);

        long countBefore = preferenceRepository.count();

        // Act
        Response response =
                postPreferences(jwt, validPreferenceBody());

        // Assert
        response.then()
                .statusCode(409);

        assertEquals(
                countBefore,
                preferenceRepository.count()
        );
    }

    @ParameterizedTest(name = "Ongeldig veld: {0}, waarde: {1}")
    @MethodSource("invalidPreferenceFields")
    @DisplayName("API TC-01.3: Ongeldige voorkeuren geven 400")
    void createPreferences_WithInvalidData_ReturnsBadRequest(
            String field,
            Object invalidValue
    ) {

        // Arrange
        String jwt = registerAndLogin();

        Map<String, Object> body = validPreferenceBody();

        body.put(field, invalidValue);

        long countBefore = preferenceRepository.count();

        // Act
        Response response = postPreferences(jwt, body);

        // Assert
        response.then()
                .statusCode(400);

        assertEquals(
                countBefore,
                preferenceRepository.count()
        );
    }

    @Test
    @DisplayName("API TC-01.4: Gewichten zijn samen geen 100%")
    void createPreferences_WithInvalidWeights_ReturnsBadRequest() {

        // Arrange
        String jwt = registerAndLogin();

        Map<String, Object> body = validPreferenceBody();

        Map<String, Integer> weights = validWeights();

        // Totaal wordt 90 in plaats van 100
        weights.put("maxRentWeight", 20);

        body.put("weights", weights);

        long countBefore = preferenceRepository.count();

        // Act
        Response response = postPreferences(jwt, body);

        // Assert
        response.then()
                .statusCode(400);

        assertEquals(
                countBefore,
                preferenceRepository.count()
        );
    }

    @Test
    @DisplayName("API TC-01.5: Aanmaken zonder JWT geeft 401")
    void createPreferences_WithoutAuthentication_ReturnsUnauthorized() {

        requestWithCsrf(null)
                .body(validPreferenceBody())
                .when()
                .post(PREFERENCES_URL)
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("API TC-01.6: Aanmaken zonder CSRF geeft 403")
    void createPreferences_WithoutCsrf_ReturnsForbidden() {

        // Arrange
        String jwt = registerAndLogin();

        // Act & Assert
        given()
                .contentType(ContentType.JSON)
                .cookie("jwt", jwt)
                .body(validPreferenceBody())
                .when()
                .post(PREFERENCES_URL)
                .then()
                .statusCode(403);
    }

    // ==========================================
    // GET PREFERENCES
    // ==========================================

    @Test
    @DisplayName("API TC-02.1: Eigen voorkeuren ophalen geeft 200")
    void getPreferences_WhenPreferencesExist_ReturnsOk() {

        // Arrange
        String jwt = registerAndLogin();

        Map<String, Object> body = validPreferenceBody();

        Response created = postPreferences(jwt, body);

        created.then()
                .statusCode(201);

        Long preferenceId = created.jsonPath().getLong("id");

        // Act
        Response response = getPreferences(jwt);

        // Assert
        response.then()
                .statusCode(200);

        assertEquals(
                preferenceId,
                response.jsonPath().getLong("id")
        );

        assertPreferenceResponse(response, body);
    }

    @Test
    @DisplayName("API TC-02.2: Geen voorkeuren gevonden geeft 404")
    void getPreferences_WhenPreferencesDoNotExist_ReturnsNotFound() {

        // Arrange
        String jwt = registerAndLogin();

        // Act & Assert
        getPreferences(jwt)
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("API TC-02.3: Ophalen zonder JWT geeft 401")
    void getPreferences_WithoutAuthentication_ReturnsUnauthorized() {

        given()
                .when()
                .get(PREFERENCES_URL)
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("API TC-02.4: Gebruikers kunnen alleen eigen voorkeuren ophalen")
    void getPreferences_ShouldOnlyReturnOwnPreferences() {

        // Arrange
        String jwtUserA = registerAndLogin();
        String jwtUserB = registerAndLogin();

        Map<String, Object> bodyUserA = validPreferenceBody();

        bodyUserA.put("preferredLocation", "Tilburg");

        Map<String, Object> bodyUserB = validPreferenceBody();

        bodyUserB.put("preferredLocation", "Eindhoven");

        Response createdA = postPreferences(jwtUserA, bodyUserA);

        createdA.then().statusCode(201);

        // Gebruiker B heeft nog geen voorkeuren
        getPreferences(jwtUserB)
                .then()
                .statusCode(404);

        Response createdB = postPreferences(jwtUserB, bodyUserB);

        createdB.then().statusCode(201);

        // Act
        Response responseA = getPreferences(jwtUserA);
        Response responseB = getPreferences(jwtUserB);

        // Assert
        responseA.then()
                .statusCode(200)
                .body("preferredLocation", equalTo("Tilburg"));

        responseB.then()
                .statusCode(200)
                .body("preferredLocation", equalTo("Eindhoven"));

        assertEquals(
                createdA.jsonPath().getLong("id"),
                responseA.jsonPath().getLong("id")
        );

        assertEquals(
                createdB.jsonPath().getLong("id"),
                responseB.jsonPath().getLong("id")
        );

        assertNotEquals(
                responseA.jsonPath().getLong("id"),
                responseB.jsonPath().getLong("id")
        );

        assertPreferenceResponse(responseA, bodyUserA);
        assertPreferenceResponse(responseB, bodyUserB);
    }

    // ==========================================
    // UPDATE PREFERENCES
    // ==========================================

    @Test
    @DisplayName("API TC-03.1: Geldige voorkeuren wijzigen geeft 200")
    void updatePreferences_WithValidData_ReturnsOk() {

        // Arrange
        String jwt = registerAndLogin();

        Response created =
                postPreferences(jwt, validPreferenceBody());

        created.then()
                .statusCode(201);

        Long preferenceId = created.jsonPath().getLong("id");

        Map<String, Object> updatedBody =
                updatedPreferenceBody();

        long countBefore = preferenceRepository.count();

        // Act
        Response response = putPreferences(jwt, updatedBody);

        // Assert
        response.then()
                .statusCode(200);

        assertPreferenceResponse(response, updatedBody);

        // De voorkeuren behouden hetzelfde ID
        assertEquals(
                preferenceId,
                response.jsonPath().getLong("id")
        );

        // Er mag geen nieuwe rij worden aangemaakt
        assertEquals(
                countBefore,
                preferenceRepository.count()
        );
    }

    @Test
    @DisplayName("API TC-03.2: Niet-bestaande voorkeuren wijzigen geeft 404")
    void updatePreferences_WhenPreferencesDoNotExist_ReturnsNotFound() {

        // Arrange
        String jwt = registerAndLogin();

        // Act & Assert
        putPreferences(jwt, updatedPreferenceBody())
                .then()
                .statusCode(404);
    }

    @ParameterizedTest(name = "Ongeldig veld: {0}, waarde: {1}")
    @MethodSource("invalidPreferenceFields")
    @DisplayName("API TC-03.3: Ongeldige wijzigingen geven 400")
    void updatePreferences_WithInvalidData_ReturnsBadRequest(
            String field,
            Object invalidValue
    ) {

        // Arrange
        String jwt = registerAndLogin();

        Map<String, Object> originalBody =
                validPreferenceBody();

        postPreferences(jwt, originalBody)
                .then()
                .statusCode(201);

        Map<String, Object> updatedBody =
                updatedPreferenceBody();

        updatedBody.put(field, invalidValue);

        // Act
        Response response =
                putPreferences(jwt, updatedBody);

        // Assert
        response.then()
                .statusCode(400);

        // De oorspronkelijke gegevens mogen niet veranderen
        Response currentPreferences = getPreferences(jwt);

        currentPreferences.then()
                .statusCode(200);

        assertPreferenceResponse(
                currentPreferences,
                originalBody
        );
    }

    @Test
    @DisplayName("API TC-03.4: Wijzigen met ongeldige gewichten geeft 400")
    void updatePreferences_WithInvalidWeights_ReturnsBadRequest() {

        // Arrange
        String jwt = registerAndLogin();

        Map<String, Object> originalBody =
                validPreferenceBody();

        postPreferences(jwt, originalBody)
                .then()
                .statusCode(201);

        Map<String, Object> updatedBody =
                updatedPreferenceBody();

        Map<String, Integer> weights = validWeights();

        // Totaal wordt 110 in plaats van 100
        weights.put("maxRentWeight", 40);

        updatedBody.put("weights", weights);

        // Act
        Response response =
                putPreferences(jwt, updatedBody);

        // Assert
        response.then()
                .statusCode(400);

        Response currentPreferences = getPreferences(jwt);

        currentPreferences.then()
                .statusCode(200);

        assertPreferenceResponse(
                currentPreferences,
                originalBody
        );
    }

    @Test
    @DisplayName("API TC-03.5: Wijzigen zonder JWT geeft 401")
    void updatePreferences_WithoutAuthentication_ReturnsUnauthorized() {

        requestWithCsrf(null)
                .body(updatedPreferenceBody())
                .when()
                .put(PREFERENCES_URL)
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("API TC-03.6: Wijzigen zonder CSRF geeft 403")
    void updatePreferences_WithoutCsrf_ReturnsForbidden() {

        // Arrange
        String jwt = registerAndLogin();

        Map<String, Object> originalBody =
                validPreferenceBody();

        postPreferences(jwt, originalBody)
                .then()
                .statusCode(201);

        // Act
        given()
                .contentType(ContentType.JSON)
                .cookie("jwt", jwt)
                .body(updatedPreferenceBody())
                .when()
                .put(PREFERENCES_URL)
                .then()
                .statusCode(403);

        // Assert: voorkeuren zijn niet gewijzigd
        Response currentPreferences = getPreferences(jwt);

        currentPreferences.then()
                .statusCode(200);

        assertPreferenceResponse(
                currentPreferences,
                originalBody
        );
    }

    @Test
    @DisplayName("API TC-03.7: Gewijzigde voorkeuren worden opgeslagen")
    void updatePreferences_ShouldPersistChangesInDatabase() {

        // Arrange
        String jwt = registerAndLogin();

        Response created =
                postPreferences(jwt, validPreferenceBody());

        created.then()
                .statusCode(201);

        Long preferenceId = created.jsonPath().getLong("id");

        Map<String, Object> updatedBody =
                updatedPreferenceBody();

        // Act
        putPreferences(jwt, updatedBody)
                .then()
                .statusCode(200);

        // Assert: nieuwe HTTP-request
        Response response = getPreferences(jwt);

        response.then()
                .statusCode(200);

        assertPreferenceResponse(response, updatedBody);

        assertEquals(
                preferenceId,
                response.jsonPath().getLong("id")
        );

        // Rechtstreeks controleren in PostgreSQL
        var savedPreference = preferenceRepository
                .findById(preferenceId)
                .orElseThrow();

        assertAll(
                () -> assertEquals(
                        "Eindhoven",
                        savedPreference.getPreferredLocation()
                ),

                () -> assertEquals(
                        3,
                        savedPreference.getMinBedrooms()
                ),

                () -> assertEquals(
                        90,
                        savedPreference.getMinArea()
                ),

                () -> assertEquals(
                        "A",
                        savedPreference.getEnergyLabel()
                ),

                () -> assertFalse(
                        savedPreference.getParkingRequired()
                ),

                () -> assertTrue(
                        savedPreference.getBalconyRequired()
                ),

                () -> assertEquals(
                        20,
                        savedPreference.getWeights()
                                .getMaxRentWeight()
                )
        );
    }

    @Test
    @DisplayName("API TC-03.8: Wijzigen heeft geen invloed op andere gebruikers")
    void updatePreferences_ShouldNotChangeOtherUsersPreferences() {

        // Arrange
        String jwtUserA = registerAndLogin();
        String jwtUserB = registerAndLogin();

        Map<String, Object> bodyUserA =
                validPreferenceBody();

        Map<String, Object> bodyUserB =
                validPreferenceBody();

        bodyUserB.put("preferredLocation", "Amsterdam");

        postPreferences(jwtUserA, bodyUserA)
                .then()
                .statusCode(201);

        postPreferences(jwtUserB, bodyUserB)
                .then()
                .statusCode(201);

        Map<String, Object> updatedBody =
                updatedPreferenceBody();

        // Act: gebruiker A wijzigt zijn voorkeuren
        putPreferences(jwtUserA, updatedBody)
                .then()
                .statusCode(200);

        // Assert
        Response responseA = getPreferences(jwtUserA);
        Response responseB = getPreferences(jwtUserB);

        responseA.then()
                .statusCode(200);

        responseB.then()
                .statusCode(200);

        assertPreferenceResponse(
                responseA,
                updatedBody
        );

        assertPreferenceResponse(
                responseB,
                bodyUserB
        );
    }

    // ==========================================
    // PARAMETERIZED TEST DATA
    // ==========================================

    private static Stream<Arguments> invalidPreferenceFields() {

        return Stream.of(

                Arguments.of("maxRent", -100),

                Arguments.of("maxRent", 0),

                Arguments.of("maxRent", null),

                Arguments.of("preferredLocation", ""),

                Arguments.of("preferredLocation", null),

                Arguments.of("minBedrooms", -1),

                Arguments.of("minBedrooms", null),

                Arguments.of("minArea", 0),

                Arguments.of("minArea", null),

                Arguments.of("energyLabel", ""),

                Arguments.of("energyLabel", null),

                Arguments.of("parkingRequired", null),

                Arguments.of("balconyRequired", null),

                Arguments.of("weights", null)
        );
    }

    // ==========================================
    // HTTP REQUEST HELPERS
    // ==========================================

    private Response postPreferences(
            String jwt,
            Map<String, Object> body
    ) {

        return requestWithCsrf(jwt)
                .body(body)
                .when()
                .post(PREFERENCES_URL);
    }

    private Response getPreferences(String jwt) {

        return given()
                .cookie("jwt", jwt)
                .when()
                .get(PREFERENCES_URL);
    }

    private Response putPreferences(
            String jwt,
            Map<String, Object> body
    ) {

        return requestWithCsrf(jwt)
                .body(body)
                .when()
                .put(PREFERENCES_URL);
    }

    // ==========================================
    // AUTHENTICATION HELPERS
    // ==========================================

    private String registerAndLogin() {

        String email =
                "test-" + UUID.randomUUID() + "@example.com";

        Map<String, Object> registerBody = Map.of(
                "name", "Henk",
                "dateOfBirth", "2002-05-23",
                "location", "Tilburg",
                "email", email,
                "password", PASSWORD
        );

        // Registreren
        requestWithCsrf(null)
                .body(registerBody)
                .when()
                .post(REGISTER_URL)
                .then()
                .statusCode(201);

        Map<String, Object> loginBody = Map.of(
                "email", email,
                "password", PASSWORD
        );

        // Inloggen
        Response loginResponse = requestWithCsrf(null)
                .body(loginBody)
                .when()
                .post(LOGIN_URL);

        loginResponse.then()
                .statusCode(200);

        // JWT ophalen uit de HttpOnly-cookie
        String jwt = loginResponse.getCookie("jwt");

        assertNotNull(jwt);
        assertFalse(jwt.isBlank());

        return jwt;
    }

    private RequestSpecification requestWithCsrf(String jwt) {

        RequestSpecification csrfRequest = given();

        if (jwt != null) {
            csrfRequest.cookie("jwt", jwt);
        }

        Response response = csrfRequest
                .when()
                .get(CSRF_URL);

        response.then()
                .statusCode(200);

        String csrfToken = response.asString();

        String csrfCookie =
                response.getCookie("XSRF-TOKEN");

        assertNotNull(csrfCookie);
        assertFalse(csrfToken.isBlank());

        RequestSpecification request = given()
                .contentType(ContentType.JSON)
                .cookie("XSRF-TOKEN", csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken);

        if (jwt != null) {
            request.cookie("jwt", jwt);
        }

        return request;
    }

    // ==========================================
    // PREFERENCE TEST DATA
    // ==========================================

    private static Map<String, Object> validPreferenceBody() {

        Map<String, Object> body = new HashMap<>();

        body.put("maxRent", 1200.00);
        body.put("preferredLocation", "Tilburg");
        body.put("minBedrooms", 2);
        body.put("minArea", 65);
        body.put("energyLabel", "B");
        body.put("parkingRequired", true);
        body.put("balconyRequired", false);
        body.put("weights", validWeights());

        return body;
    }

    private static Map<String, Object> updatedPreferenceBody() {

        Map<String, Object> body = new HashMap<>();

        body.put("maxRent", 1500.00);
        body.put("preferredLocation", "Eindhoven");
        body.put("minBedrooms", 3);
        body.put("minArea", 90);
        body.put("energyLabel", "A");
        body.put("parkingRequired", false);
        body.put("balconyRequired", true);

        body.put("weights", Map.of(
                "maxRentWeight", 20,
                "locationWeight", 20,
                "bedroomsWeight", 20,
                "areaWeight", 10,
                "energyLabelWeight", 10,
                "parkingWeight", 10,
                "balconyWeight", 10
        ));

        return body;
    }

    private static Map<String, Integer> validWeights() {

        Map<String, Integer> weights = new HashMap<>();

        weights.put("maxRentWeight", 30);
        weights.put("locationWeight", 25);
        weights.put("bedroomsWeight", 15);
        weights.put("areaWeight", 10);
        weights.put("energyLabelWeight", 10);
        weights.put("parkingWeight", 5);
        weights.put("balconyWeight", 5);

        return weights;
    }

    // ==========================================
    // ASSERTION HELPER
    // ==========================================

    private void assertPreferenceResponse(
            Response response,
            Map<String, Object> expected
    ) {

        response.then()
                .body("id", notNullValue())

                .body(
                        "maxRent",
                        equalTo(
                                ((Number) expected.get("maxRent"))
                                        .floatValue()
                        )
                )

                .body(
                        "preferredLocation",
                        equalTo(expected.get("preferredLocation"))
                )

                .body(
                        "minBedrooms",
                        equalTo(expected.get("minBedrooms"))
                )

                .body(
                        "minArea",
                        equalTo(expected.get("minArea"))
                )

                .body(
                        "energyLabel",
                        equalTo(expected.get("energyLabel"))
                )

                .body(
                        "parkingRequired",
                        equalTo(expected.get("parkingRequired"))
                )

                .body(
                        "balconyRequired",
                        equalTo(expected.get("balconyRequired"))
                );

        Map<?, ?> expectedWeights =
                (Map<?, ?>) expected.get("weights");

        expectedWeights.forEach((key, value) ->
                response.then()
                        .body(
                                "weights." + key,
                                equalTo(value)
                        )
        );
    }
}