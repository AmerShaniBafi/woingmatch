package nl.woningmatch.woningmatch.API;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import nl.woningmatch.woningmatch.Preference.Repository.PreferenceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.containers.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class PreferenceApiTest {

    private static final String PREFERENCES_URL = "/api/preferences";
    private static final String REGISTER_URL = "/api/auth/register";
    private static final String LOGIN_URL = "/api/auth/login";
    private static final String CSRF_URL = "/api/auth/csrf";

    // Gebruikersgegevens

    private static final String NAME = "Henk";
    private static final String DATE_OF_BIRTH = "2002-05-23";
    private static final String LOCATION = "Tilburg";
    private static final String PASSWORD = "12345678";

    // Woonvoorkeuren

    private static final double MAX_RENT = 1200.00;
    private static final String PREFERRED_LOCATION = "Tilburg";
    private static final int MIN_BEDROOMS = 2;
    private static final int MIN_AREA = 65;
    private static final String ENERGY_LABEL = "B";
    private static final boolean PARKING_REQUIRED = true;
    private static final boolean BALCONY_REQUIRED = false;

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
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

    // Voorkeuren aanmaken

    @Test
    @DisplayName("API TC-01.1: Succesvol voorkeuren aanmaken geeft 201")
    void createPreferences_WithValidData_ReturnsCreated() {
        String jwt = registerAndLogin();

        Response response = postPreferences(jwt, validPreferenceBody());

        response.then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("maxRent", equalTo((float) MAX_RENT))
                .body("preferredLocation", equalTo(PREFERRED_LOCATION))
                .body("minBedrooms", equalTo(MIN_BEDROOMS))
                .body("minArea", equalTo(MIN_AREA))
                .body("energyLabel", equalTo(ENERGY_LABEL))
                .body("parkingRequired", equalTo(PARKING_REQUIRED))
                .body("balconyRequired", equalTo(BALCONY_REQUIRED))
                .body("weights.maxRentWeight", equalTo(30))
                .body("weights.locationWeight", equalTo(25))
                .body("weights.bedroomsWeight", equalTo(15))
                .body("weights.areaWeight", equalTo(10))
                .body("weights.energyLabelWeight", equalTo(10))
                .body("weights.parkingWeight", equalTo(5))
                .body("weights.balconyWeight", equalTo(5));

        Long preferenceId = response.jsonPath().getLong("id");

        assertTrue(preferenceRepository.existsById(preferenceId));
    }

    @Test
    @DisplayName("API TC-01.2: Dubbele voorkeuren aanmaken geeft 409")
    void createPreferences_WithExistingPreferences_ReturnsConflict() {
        String jwt = registerAndLogin();

        String requestBody = validPreferenceBody();

        postPreferences(jwt, requestBody)
                .then()
                .statusCode(201);

        long countBefore = preferenceRepository.count();

        postPreferences(jwt, requestBody)
                .then()
                .statusCode(409);

        assertEquals(countBefore, preferenceRepository.count());
    }

    @Test
    @DisplayName("API TC-01.3: Voorkeuren aanmaken zonder JWT geeft 401")
    void createPreferences_WithoutAuthentication_ReturnsUnauthorized() {
        requestWithCsrf()
                .body(validPreferenceBody())
                .when()
                .post(PREFERENCES_URL)
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("API TC-01.4: Voorkeuren aanmaken zonder CSRF geeft 403")
    void createPreferences_WithoutCsrf_ReturnsForbidden() {
        String jwt = registerAndLogin();

        given()
                .contentType(ContentType.JSON)
                .cookie("jwt", jwt)
                .body(validPreferenceBody())
                .when()
                .post(PREFERENCES_URL)
                .then()
                .statusCode(403);

        getPreferences(jwt)
                .then()
                .statusCode(404);
    }

    // Voorkeuren ophalen

    @Test
    @DisplayName("API TC-02.1: Succesvol voorkeuren ophalen geeft 200")
    void getPreferences_WithExistingPreferences_ReturnsOk() {
        String jwt = registerAndLogin();

        Response created = postPreferences(jwt, validPreferenceBody());

        created.then()
                .statusCode(201);

        Long preferenceId = created.jsonPath().getLong("id");

        Response response = getPreferences(jwt);

        response.then()
                .statusCode(200)
                .body("maxRent", equalTo((float) MAX_RENT))
                .body("preferredLocation", equalTo(PREFERRED_LOCATION))
                .body("minBedrooms", equalTo(MIN_BEDROOMS))
                .body("minArea", equalTo(MIN_AREA))
                .body("energyLabel", equalTo(ENERGY_LABEL))
                .body("parkingRequired", equalTo(PARKING_REQUIRED))
                .body("balconyRequired", equalTo(BALCONY_REQUIRED))
                .body("weights.maxRentWeight", equalTo(30))
                .body("weights.locationWeight", equalTo(25))
                .body("weights.bedroomsWeight", equalTo(15))
                .body("weights.areaWeight", equalTo(10))
                .body("weights.energyLabelWeight", equalTo(10))
                .body("weights.parkingWeight", equalTo(5))
                .body("weights.balconyWeight", equalTo(5));

        assertEquals(preferenceId, response.jsonPath().getLong("id"));
    }

    @Test
    @DisplayName("API TC-02.2: Geen voorkeuren gevonden geeft 404")
    void getPreferences_WithoutExistingPreferences_ReturnsNotFound() {
        String jwt = registerAndLogin();

        getPreferences(jwt)
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("API TC-02.3: Voorkeuren ophalen zonder JWT geeft 401")
    void getPreferences_WithoutAuthentication_ReturnsUnauthorized() {
        given()
                .when()
                .get(PREFERENCES_URL)
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("API TC-02.4: Gebruiker kan alleen eigen voorkeuren ophalen")
    void getPreferences_ShouldOnlyReturnOwnPreferences() {
        String jwtUserA = registerAndLogin();
        String jwtUserB = registerAndLogin();

        Response createdA = postPreferences(
                jwtUserA,
                validPreferenceBody()
        );

        createdA.then()
                .statusCode(201);

        // Gebruiker B heeft nog geen voorkeuren

        getPreferences(jwtUserB)
                .then()
                .statusCode(404);

        Response createdB = postPreferences(
                jwtUserB,
                updatedPreferenceBody()
        );

        createdB.then()
                .statusCode(201);

        Response responseA = getPreferences(jwtUserA);

        responseA.then()
                .statusCode(200)
                .body("preferredLocation", equalTo("Tilburg"))
                .body("maxRent", equalTo(1200.0f));

        Response responseB = getPreferences(jwtUserB);

        responseB.then()
                .statusCode(200)
                .body("preferredLocation", equalTo("Eindhoven"))
                .body("maxRent", equalTo(1500.0f));

        assertEquals(
                createdA.jsonPath().getLong("id"),
                responseA.jsonPath().getLong("id")
        );

        assertEquals(
                createdB.jsonPath().getLong("id"),
                responseB.jsonPath().getLong("id")
        );
    }

    // Voorkeuren wijzigen

    @Test
    @DisplayName("API TC-03.1: Succesvol voorkeuren wijzigen geeft 200")
    void updatePreferences_WithValidData_ReturnsOk() {
        String jwt = registerAndLogin();

        Response created = postPreferences(jwt, validPreferenceBody());

        created.then()
                .statusCode(201);

        Long preferenceId = created.jsonPath().getLong("id");

        long countBefore = preferenceRepository.count();

        Response response = putPreferences(jwt, updatedPreferenceBody());

        response.then()
                .statusCode(200)
                .body("maxRent", equalTo(1500.0f))
                .body("preferredLocation", equalTo("Eindhoven"))
                .body("minBedrooms", equalTo(3))
                .body("minArea", equalTo(90))
                .body("energyLabel", equalTo("A"))
                .body("parkingRequired", equalTo(false))
                .body("balconyRequired", equalTo(true))
                .body("weights.maxRentWeight", equalTo(20))
                .body("weights.locationWeight", equalTo(20))
                .body("weights.bedroomsWeight", equalTo(20))
                .body("weights.areaWeight", equalTo(10))
                .body("weights.energyLabelWeight", equalTo(10))
                .body("weights.parkingWeight", equalTo(10))
                .body("weights.balconyWeight", equalTo(10));

        // Controleren dat dezelfde voorkeuren zijn gewijzigd

        assertEquals(preferenceId, response.jsonPath().getLong("id"));

        assertEquals(countBefore, preferenceRepository.count());

        // Controleren of de wijzigingen daadwerkelijk zijn opgeslagen

        var savedPreference = preferenceRepository
                .findById(preferenceId)
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("1500.00")
                        .compareTo(savedPreference.getMaxRent())
        );

        assertEquals("Eindhoven", savedPreference.getPreferredLocation());
        assertEquals(3, savedPreference.getMinBedrooms());
        assertEquals(90, savedPreference.getMinArea());
        assertEquals("A", savedPreference.getEnergyLabel());
        assertFalse(savedPreference.getParkingRequired());
        assertTrue(savedPreference.getBalconyRequired());

        assertEquals(20, savedPreference.getWeights().getMaxRentWeight());
        assertEquals(20, savedPreference.getWeights().getLocationWeight());
        assertEquals(20, savedPreference.getWeights().getBedroomsWeight());
        assertEquals(10, savedPreference.getWeights().getAreaWeight());
        assertEquals(10, savedPreference.getWeights().getEnergyLabelWeight());
        assertEquals(10, savedPreference.getWeights().getParkingWeight());
        assertEquals(10, savedPreference.getWeights().getBalconyWeight());
    }

    @Test
    @DisplayName("API TC-03.2: Niet-bestaande voorkeuren wijzigen geeft 404")
    void updatePreferences_WithoutExistingPreferences_ReturnsNotFound() {
        String jwt = registerAndLogin();

        putPreferences(jwt, updatedPreferenceBody())
                .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("API TC-03.3: Voorkeuren wijzigen zonder JWT geeft 401")
    void updatePreferences_WithoutAuthentication_ReturnsUnauthorized() {
        requestWithCsrf()
                .body(updatedPreferenceBody())
                .when()
                .put(PREFERENCES_URL)
                .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("API TC-03.4: Voorkeuren wijzigen zonder CSRF geeft 403")
    void updatePreferences_WithoutCsrf_ReturnsForbidden() {
        String jwt = registerAndLogin();

        postPreferences(jwt, validPreferenceBody())
                .then()
                .statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .cookie("jwt", jwt)
                .body(updatedPreferenceBody())
                .when()
                .put(PREFERENCES_URL)
                .then()
                .statusCode(403);

        // De oorspronkelijke voorkeuren blijven ongewijzigd

        getPreferences(jwt)
                .then()
                .statusCode(200)
                .body("maxRent", equalTo((float) MAX_RENT))
                .body("preferredLocation", equalTo(PREFERRED_LOCATION))
                .body("minBedrooms", equalTo(MIN_BEDROOMS))
                .body("minArea", equalTo(MIN_AREA))
                .body("energyLabel", equalTo(ENERGY_LABEL))
                .body("parkingRequired", equalTo(PARKING_REQUIRED))
                .body("balconyRequired", equalTo(BALCONY_REQUIRED))
                .body("weights.maxRentWeight", equalTo(30))
                .body("weights.locationWeight", equalTo(25))
                .body("weights.bedroomsWeight", equalTo(15))
                .body("weights.areaWeight", equalTo(10))
                .body("weights.energyLabelWeight", equalTo(10))
                .body("weights.parkingWeight", equalTo(5))
                .body("weights.balconyWeight", equalTo(5));
    }

    @Test
    @DisplayName("API TC-03.5: Wijzigen heeft geen invloed op andere gebruikers")
    void updatePreferences_ShouldNotChangeOtherUsersPreferences() {
        String jwtUserA = registerAndLogin();
        String jwtUserB = registerAndLogin();

        postPreferences(jwtUserA, validPreferenceBody())
                .then()
                .statusCode(201);

        postPreferences(jwtUserB, validPreferenceBody())
                .then()
                .statusCode(201);

        // Gebruiker A wijzigt zijn voorkeuren

        putPreferences(jwtUserA, updatedPreferenceBody())
                .then()
                .statusCode(200);

        // Controleren of gebruiker A de nieuwe voorkeuren heeft

        getPreferences(jwtUserA)
                .then()
                .statusCode(200)
                .body("maxRent", equalTo(1500.0f))
                .body("preferredLocation", equalTo("Eindhoven"))
                .body("minBedrooms", equalTo(3))
                .body("minArea", equalTo(90))
                .body("energyLabel", equalTo("A"))
                .body("parkingRequired", equalTo(false))
                .body("balconyRequired", equalTo(true))
                .body("weights.maxRentWeight", equalTo(20))
                .body("weights.locationWeight", equalTo(20))
                .body("weights.bedroomsWeight", equalTo(20))
                .body("weights.areaWeight", equalTo(10))
                .body("weights.energyLabelWeight", equalTo(10))
                .body("weights.parkingWeight", equalTo(10))
                .body("weights.balconyWeight", equalTo(10));

        // Controleren of gebruiker B zijn oorspronkelijke voorkeuren heeft

        getPreferences(jwtUserB)
                .then()
                .statusCode(200)
                .body("maxRent", equalTo((float) MAX_RENT))
                .body("preferredLocation", equalTo(PREFERRED_LOCATION))
                .body("minBedrooms", equalTo(MIN_BEDROOMS))
                .body("minArea", equalTo(MIN_AREA))
                .body("energyLabel", equalTo(ENERGY_LABEL))
                .body("parkingRequired", equalTo(PARKING_REQUIRED))
                .body("balconyRequired", equalTo(BALCONY_REQUIRED))
                .body("weights.maxRentWeight", equalTo(30))
                .body("weights.locationWeight", equalTo(25))
                .body("weights.bedroomsWeight", equalTo(15))
                .body("weights.areaWeight", equalTo(10))
                .body("weights.energyLabelWeight", equalTo(10))
                .body("weights.parkingWeight", equalTo(5))
                .body("weights.balconyWeight", equalTo(5));
    }

    // Preference helpers

    private Response postPreferences(String jwt, String body) {
        return requestWithCsrf()
                .cookie("jwt", jwt)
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

    private Response putPreferences(String jwt, String body) {
        return requestWithCsrf()
                .cookie("jwt", jwt)
                .body(body)
                .when()
                .put(PREFERENCES_URL);
    }

    // Auth helpers

    private Response postRegister(String body) {
        return requestWithCsrf()
                .body(body)
                .when()
                .post(REGISTER_URL);
    }

    private Response postLogin(String body) {
        return requestWithCsrf()
                .body(body)
                .when()
                .post(LOGIN_URL);
    }

    /**
     * Registreert een unieke testgebruiker, logt deze in
     * en retourneert de JWT-cookie.
     */
    private String registerAndLogin() {
        String email = uniqueEmail();

        postRegister(registerBody(
                NAME,
                DATE_OF_BIRTH,
                LOCATION,
                email,
                PASSWORD
        ))
                .then()
                .statusCode(201);

        Response response = postLogin(loginBody(email, PASSWORD));

        response.then()
                .statusCode(200);

        String jwt = response.getCookie("jwt");

        assertNotNull(jwt);
        assertFalse(jwt.isBlank());

        return jwt;
    }

    /**
     * Haalt een CSRF-token op en geeft een request terug
     * met de vereiste cookie en header voor POST- en PUT-requests.
     */
    private RequestSpecification requestWithCsrf() {
        Response response = given()
                .when()
                .get(CSRF_URL);

        response.then().statusCode(200);

        String csrfToken = response.asString();
        String csrfCookie = response.getCookie("XSRF-TOKEN");

        return given()
                .contentType(ContentType.JSON)
                .cookie("XSRF-TOKEN", csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken);
    }

    private static String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@example.com";
    }

    // Auth request bodies

    private static String registerBody(String name, String dateOfBirth, String location, String email, String password)
    {
        return """
                {
                    "name": "%s",
                    "dateOfBirth": "%s",
                    "location": "%s",
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(
                name,
                dateOfBirth,
                location,
                email,
                password
        );
    }

    private static String loginBody(String email, String password)
    {
        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }

    // Preference request bodies

    private static String validPreferenceBody()
    {
        return preferenceBody(
                MAX_RENT,
                PREFERRED_LOCATION,
                MIN_BEDROOMS,
                MIN_AREA,
                ENERGY_LABEL,
                PARKING_REQUIRED,
                BALCONY_REQUIRED,
                30, 25, 15, 10, 10, 5, 5
        );
    }

    private static String updatedPreferenceBody() {
        return preferenceBody(
                1500.00,
                "Eindhoven",
                3,
                90,
                "A",
                false,
                true,
                20, 20, 20, 10, 10, 10, 10
        );
    }

    private static String preferenceBody(
            double maxRent,
            String preferredLocation,
            int minBedrooms,
            int minArea,
            String energyLabel,
            boolean parkingRequired,
            boolean balconyRequired,
            int maxRentWeight,
            int locationWeight,
            int bedroomsWeight,
            int areaWeight,
            int energyLabelWeight,
            int parkingWeight,
            int balconyWeight) {

        return """
                {
                    "maxRent": %s,
                    "preferredLocation": "%s",
                    "minBedrooms": %d,
                    "minArea": %d,
                    "energyLabel": "%s",
                    "parkingRequired": %b,
                    "balconyRequired": %b,
                    "weights": {
                        "maxRentWeight": %d,
                        "locationWeight": %d,
                        "bedroomsWeight": %d,
                        "areaWeight": %d,
                        "energyLabelWeight": %d,
                        "parkingWeight": %d,
                        "balconyWeight": %d
                    }
                }
                """.formatted(
                maxRent,
                preferredLocation,
                minBedrooms,
                minArea,
                energyLabel,
                parkingRequired,
                balconyRequired,
                maxRentWeight,
                locationWeight,
                bedroomsWeight,
                areaWeight,
                energyLabelWeight,
                parkingWeight,
                balconyWeight
        );
    }
}