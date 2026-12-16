package nl.woningmatch.woningmatch.API;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import nl.woningmatch.woningmatch.Property.Repository.PropertyRepository;
import nl.woningmatch.woningmatch.User.Model.UserModel;
import nl.woningmatch.woningmatch.User.Repository.UserRepository;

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

import java.util.UUID;

import static io.restassured.RestAssured.given;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("test")
class MatchingApiTest {

    private static final String MATCHING_URL = "/api/matching";
    private static final String PROPERTIES_URL = "/api/properties";
    private static final String PREFERENCES_URL = "/api/preferences";
    private static final String REGISTER_URL = "/api/auth/register";
    private static final String LOGIN_URL = "/api/auth/login";
    private static final String CSRF_URL = "/api/auth/csrf";

    private static final String NAME = "Henk";
    private static final String DATE_OF_BIRTH = "2002-05-23";
    private static final String LOCATION = "Tilburg";
    private static final String PASSWORD = "12345678";

    private static final double DELTA = 0.000001;

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void databaseProperties(
            DynamicPropertyRegistry registry) {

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
    private UserRepository userRepository;

    @Autowired
    private PropertyRepository propertyRepository;

    @BeforeEach
    void setUp() {

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;

        // Iedere test begint zonder bestaande woningen.
        propertyRepository.deleteAll();
    }


    // API TC-01.1: Matching ophalen als USER.

    @Test
    @DisplayName("API TC-01.1: USER retrieves sorted matches")
    void getMatches_AsUser_ReturnsSortedMatches() {

        // Arrange
        String adminJwt = registerAndLogin("ADMIN");
        String userJwt = registerAndLogin("USER");

        createPreferences(
                userJwt,
                preferenceBody("Tilburg")
        );

        Long propertyAId = createProperty(
                adminJwt,
                propertyBody(
                        "Woning A",
                        "1250.00",
                        "Tilburg",
                        2,
                        80,
                        "B",
                        true,
                        false
                )
        );

        Long propertyBId = createProperty(
                adminJwt,
                propertyBody(
                        "Woning B",
                        "1000.00",
                        "Tilburg",
                        3,
                        80,
                        "A",
                        true,
                        true
                )
        );

        Long propertyCId = createProperty(
                adminJwt,
                propertyBody(
                        "Woning C",
                        "2000.00",
                        "Eindhoven",
                        3,
                        80,
                        "A",
                        true,
                        true
                )
        );

        // Act
        Response response = getMatches(userJwt);

        // Assert
        response.then()
                .statusCode(200)
                .body("$", hasSize(3))
                .body("[0].property.title", equalTo("Woning B"))
                .body("[1].property.title", equalTo("Woning A"))
                .body("[2].property.title", equalTo("Woning C"))
                .body("[0].criterionScores", hasSize(7))
                .body("[1].criterionScores", hasSize(7))
                .body("[2].criterionScores", hasSize(7));

        assertMatch(response, 0, propertyBId, 100.0);
        assertMatch(response, 1, propertyAId, 82.5);
        assertMatch(response, 2, propertyCId, 60.0);

        // Controleer ook de details van één criterium.
        response.then()
                .body(
                        "[1].criterionScores[0].criterion",
                        equalTo("RENT")
                )
                .body(
                        "[1].criterionScores[0].weight",
                        equalTo(30)
                );

        assertEquals(
                0.8,
                response.jsonPath().getDouble(
                        "[1].criterionScores[0].score"
                ),
                DELTA
        );

        assertEquals(
                24.0,
                response.jsonPath().getDouble(
                        "[1].criterionScores[0].contribution"
                ),
                DELTA
        );
    }


    // API TC-01.2: Matching ophalen als ADMIN.

    @Test
    @DisplayName("API TC-01.2: ADMIN retrieves matches")
    void getMatches_AsAdmin_ReturnsMatches() {

        // Arrange
        String adminJwt = registerAndLogin("ADMIN");

        createPreferences(
                adminJwt,
                preferenceBody("Tilburg")
        );

        Long propertyId = createProperty(
                adminJwt,
                matchingPropertyBody("Tilburg")
        );

        // Act
        Response response = getMatches(adminJwt);

        // Assert
        response.then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].criterionScores", hasSize(7));

        assertMatch(response, 0, propertyId, 100.0);
    }


    // API TC-01.3: Matching zonder authenticatie.

    @Test
    @DisplayName("API TC-01.3: Matching without JWT returns 401")
    void getMatches_WithoutAuthentication_ReturnsUnauthorized() {

        given()
                .when()
                .get(MATCHING_URL)
                .then()
                .statusCode(401);
    }


    // API TC-01.4: Gebruiker zonder woonvoorkeuren.

    @Test
    @DisplayName("API TC-01.4: Missing preferences returns 404")
    void getMatches_WithoutPreferences_ReturnsNotFound() {

        // Arrange
        String userJwt = registerAndLogin("USER");

        // Act & Assert
        getMatches(userJwt)
                .then()
                .statusCode(404);
    }


    // API TC-01.5: Geen woningen beschikbaar.

    @Test
    @DisplayName("API TC-01.5: No properties returns empty list")
    void getMatches_WithoutProperties_ReturnsEmptyList() {

        // Arrange
        String userJwt = registerAndLogin("USER");

        createPreferences(
                userJwt,
                preferenceBody("Tilburg")
        );

        assertEquals(0, propertyRepository.count());

        // Act & Assert
        getMatches(userJwt)
                .then()
                .statusCode(200)
                .body("$", hasSize(0));
    }


    // API TC-01.6: Persoonlijke matchingresultaten.

    @Test
    @DisplayName("API TC-01.6: Users receive personalized matches")
    void getMatches_DifferentUsers_ReturnsPersonalizedMatches() {

        // Arrange
        String adminJwt = registerAndLogin("ADMIN");

        String userAJwt = registerAndLogin("USER");
        String userBJwt = registerAndLogin("USER");

        createPreferences(
                userAJwt,
                preferenceBody("Tilburg")
        );

        createPreferences(
                userBJwt,
                preferenceBody("Eindhoven")
        );

        Long tilburgPropertyId = createProperty(
                adminJwt,
                matchingPropertyBody("Tilburg")
        );

        Long eindhovenPropertyId = createProperty(
                adminJwt,
                matchingPropertyBody("Eindhoven")
        );

        // Act
        Response responseA = getMatches(userAJwt);
        Response responseB = getMatches(userBJwt);

        // Assert
        responseA.then()
                .statusCode(200)
                .body("$", hasSize(2));

        responseB.then()
                .statusCode(200)
                .body("$", hasSize(2));

        // Gebruiker A geeft de voorkeur aan Tilburg.
        assertMatch(
                responseA,
                0,
                tilburgPropertyId,
                100.0
        );

        assertMatch(
                responseA,
                1,
                eindhovenPropertyId,
                75.0
        );

        // Gebruiker B geeft de voorkeur aan Eindhoven.
        assertMatch(
                responseB,
                0,
                eindhovenPropertyId,
                100.0
        );

        assertMatch(
                responseB,
                1,
                tilburgPropertyId,
                75.0
        );
    }


    // ==========================================
    // HTTP REQUEST HELPERS
    // ==========================================

    private Response getMatches(String jwt) {

        return given()
                .cookie("jwt", jwt)
                .when()
                .get(MATCHING_URL);
    }

    private void createPreferences(
            String jwt,
            String body) {

        requestWithCsrf(jwt)
                .body(body)
                .when()
                .post(PREFERENCES_URL)
                .then()
                .statusCode(201);
    }

    private Long createProperty(
            String jwt,
            String body) {

        Response response = requestWithCsrf(jwt)
                .body(body)
                .when()
                .post(PROPERTIES_URL);

        response.then()
                .statusCode(201);

        return response.jsonPath().getLong("id");
    }


    // ==========================================
    // ASSERTION HELPERS
    // ==========================================

    private void assertMatch(
            Response response,
            int index,
            Long expectedPropertyId,
            double expectedMatchScore) {

        Long actualPropertyId =
                response.jsonPath().getLong(
                        "[" + index + "].property.id"
                );

        double actualMatchScore =
                response.jsonPath().getDouble(
                        "[" + index + "].matchScore"
                );

        assertEquals(
                expectedPropertyId,
                actualPropertyId
        );

        assertEquals(
                expectedMatchScore,
                actualMatchScore,
                DELTA
        );
    }


    // ==========================================
    // AUTHENTICATION HELPERS
    // ==========================================

    private String registerAndLogin(String role) {

        String email = uniqueEmail();

        // Registreren.
        requestWithCsrf(null)
                .body(registerBody(email))
                .when()
                .post(REGISTER_URL)
                .then()
                .statusCode(201);

        // Indien nodig de gebruiker ADMIN maken.
        if ("ADMIN".equals(role)) {

            UserModel user = userRepository
                    .findByEmail(email)
                    .orElseThrow();

            user.setRole("ADMIN");

            userRepository.saveAndFlush(user);
        }

        // Inloggen nadat de rol is ingesteld.
        Response response = requestWithCsrf(null)
                .body(loginBody(email))
                .when()
                .post(LOGIN_URL);

        response.then()
                .statusCode(200)
                .body("role", equalTo(role));

        String jwt = response.getCookie("jwt");

        assertNotNull(jwt);
        assertFalse(jwt.isBlank());

        return jwt;
    }

    private RequestSpecification requestWithCsrf(
            String jwt) {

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

    private String uniqueEmail() {

        return "test-" + UUID.randomUUID() + "@example.com";
    }


    // ==========================================
    // AUTHENTICATION TEST DATA
    // ==========================================

    private String registerBody(String email) {

        return """
                {
                    "name": "%s",
                    "dateOfBirth": "%s",
                    "location": "%s",
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(
                NAME,
                DATE_OF_BIRTH,
                LOCATION,
                email,
                PASSWORD
        );
    }

    private String loginBody(String email) {

        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(
                email,
                PASSWORD
        );
    }


    // ==========================================
    // PREFERENCE TEST DATA
    // ==========================================

    private String preferenceBody(String location) {

        return """
                {
                    "maxRent": 1000.00,
                    "preferredLocation": "%s",
                    "minBedrooms": 3,
                    "minArea": 80,
                    "energyLabel": "A",
                    "parkingRequired": true,
                    "balconyRequired": true,
                    "weights": {
                        "maxRentWeight": 30,
                        "locationWeight": 25,
                        "bedroomsWeight": 15,
                        "areaWeight": 10,
                        "energyLabelWeight": 10,
                        "parkingWeight": 5,
                        "balconyWeight": 5
                    }
                }
                """.formatted(location);
    }


    // ==========================================
    // PROPERTY TEST DATA
    // ==========================================

    private String matchingPropertyBody(String location) {

        return propertyBody(
                "Woning in " + location,
                "1000.00",
                location,
                3,
                80,
                "A",
                true,
                true
        );
    }

    private String propertyBody(
            String title,
            String rent,
            String location,
            int bedrooms,
            int area,
            String energyLabel,
            boolean parking,
            boolean balcony) {

        return """
                {
                    "title": "%s",
                    "description": "Woning voor matchingtest",
                    "address": "Stationsstraat 10",
                    "rent": %s,
                    "location": "%s",
                    "bedrooms": %d,
                    "area": %d,
                    "energyLabel": "%s",
                    "parking": %b,
                    "balcony": %b
                }
                """.formatted(
                title,
                rent,
                location,
                bedrooms,
                area,
                energyLabel,
                parking,
                balcony
        );
    }
}