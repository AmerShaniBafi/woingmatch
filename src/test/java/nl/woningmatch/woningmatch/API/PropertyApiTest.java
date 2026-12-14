package nl.woningmatch.woningmatch.API;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import nl.woningmatch.woningmatch.Property.Repository.PropertyRepository;
import nl.woningmatch.woningmatch.Property.Repository.PropertyImageRepository;
import nl.woningmatch.woningmatch.Storage.Model.UploadedImage;
import nl.woningmatch.woningmatch.Storage.Service.CloudinaryService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.multipart.MultipartFile;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Base64;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class PropertyApiTest {
//API_URL
    private static final String PROPERTIES_URL = "/api/properties";
    private static final String REGISTER_URL = "/api/auth/register";
    private static final String LOGIN_URL = "/api/auth/login";
    private static final String CSRF_URL = "/api/auth/csrf";

    //Gebruiker gegevens
    private static final String NAME = "Henk";
    private static final String DATE_OF_BIRTH = "2002-05-23";
    private static final String LOCATION = "Tilburg";
    private static final String PASSWORD = "12345678";

    //woning gegevens
    private static final String TITLE = "Ruime woning";
    private static final String DESCRIPTION = "Woning nabij het centrum";
    private static final String ADDRESS = "Stationsstraat 10";
    private static final double RENT = 1250.00;
    private static final int BEDROOMS = 3;
    private static final int AREA = 95;
    private static final String ENERGY_LABEL = "A";
    private static final boolean PARKING = true;
    private static final boolean BALCONY = false;

    private static final String IMAGE_URL = "https://example.com/woning.png";

    private static final byte[] IMAGE_BYTES = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR1sAAAAASUVORK5CYII=");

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
    private PropertyRepository propertyRepository;

    @Autowired
    private PropertyImageRepository propertyImageRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
    }

    // Woning toevoegen

    @Test
    @DisplayName("API TC-01.1: Woning toevoegen als ADMIN geeft 201")
    void createProperty_AsAdmin_ReturnsCreated() {
        String jwt = registerAndLogin("ADMIN");

        Response response = postProperty(jwt, validPropertyBody());

        response.then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("title", equalTo(TITLE))
                .body("description", equalTo(DESCRIPTION))
                .body("address", equalTo(ADDRESS))
                .body("rent", equalTo((float) RENT))
                .body("location", equalTo(LOCATION))
                .body("bedrooms", equalTo(BEDROOMS))
                .body("area", equalTo(AREA))
                .body("energyLabel", equalTo(ENERGY_LABEL))
                .body("parking", equalTo(PARKING))
                .body("balcony", equalTo(BALCONY));

        long propertyId = response.jsonPath().getLong("id");

        assertTrue(propertyRepository.existsById(propertyId));
    }

    @Test
    @DisplayName("API TC-01.2: Woning toevoegen als USER geeft 403")
    void createProperty_AsUser_ReturnsForbidden() {
        String jwt = registerAndLogin("USER");
        long countBefore = propertyRepository.count();

        postProperty(jwt, validPropertyBody())
                .then()
                .statusCode(403);

        assertEquals(countBefore, propertyRepository.count());
    }

    // Woningen ophalen

    @Test
    @DisplayName("API TC-02.1: Alle woningen ophalen geeft 200")
    void getAllProperties_ReturnsProperties() {
        String adminJwt = registerAndLogin("ADMIN");
        String userJwt = registerAndLogin("USER");

        long firstId = createProperty(adminJwt);
        long secondId = createProperty(adminJwt);

        given()
                .cookie("jwt", userJwt)
                .when()
                .get(PROPERTIES_URL)
                .then()
                .statusCode(200)
                .body("id", hasItems((int) firstId, (int) secondId));
    }

    @Test
    @DisplayName("API TC-02.2: Specifieke woning ophalen geeft 200")
    void getProperty_ReturnsProperty() {
        String adminJwt = registerAndLogin("ADMIN");
        String userJwt = registerAndLogin("USER");

        long propertyId = createProperty(adminJwt);

        getProperty(userJwt, propertyId)
                .then()
                .statusCode(200)
                .body("id", equalTo((int) propertyId))
                .body("title", equalTo(TITLE))
                .body("description", equalTo(DESCRIPTION))
                .body("address", equalTo(ADDRESS))
                .body("rent", equalTo((float) RENT))
                .body("location", equalTo(LOCATION))
                .body("bedrooms", equalTo(BEDROOMS))
                .body("area", equalTo(AREA))
                .body("energyLabel", equalTo(ENERGY_LABEL))
                .body("parking", equalTo(PARKING))
                .body("balcony", equalTo(BALCONY));
    }

    // Woning wijzigen

    @Test
    @DisplayName("API TC-03.1: Woning wijzigen als ADMIN geeft 200")
    void updateProperty_AsAdmin_ReturnsUpdatedProperty() {
        String jwt = registerAndLogin("ADMIN");
        long propertyId = createProperty(jwt);

        String body = updatedPropertyBody();

        putProperty(jwt, propertyId, body)
                .then()
                .statusCode(200)
                .body("id", equalTo((int) propertyId))
                .body("title", equalTo("Appartement"))
                .body("description", equalTo("Modern appartement"))
                .body("address", equalTo("Kerkstraat 20"))
                .body("rent", equalTo(1500.00f))
                .body("location", equalTo("Eindhoven"))
                .body("bedrooms", equalTo(2))
                .body("area", equalTo(80))
                .body("energyLabel", equalTo("B"))
                .body("parking", equalTo(false))
                .body("balcony", equalTo(true));

        // Controleren of de wijzigingen zijn opgeslagen.

        getProperty(jwt, propertyId)
                .then()
                .statusCode(200)
                .body("title", equalTo("Appartement"))
                .body("description", equalTo("Modern appartement"))
                .body("address", equalTo("Kerkstraat 20"))
                .body("rent", equalTo(1500.00f))
                .body("location", equalTo("Eindhoven"))
                .body("bedrooms", equalTo(2))
                .body("area", equalTo(80))
                .body("energyLabel", equalTo("B"))
                .body("parking", equalTo(false))
                .body("balcony", equalTo(true));
    }

    @Test
    @DisplayName("API TC-03.2: Woning wijzigen als USER geeft 403")
    void updateProperty_AsUser_ReturnsForbidden() {
        String adminJwt = registerAndLogin("ADMIN");
        String userJwt = registerAndLogin("USER");

        long propertyId = createProperty(adminJwt);

        putProperty(userJwt, propertyId, updatedPropertyBody())
                .then()
                .statusCode(403);

        assertEquals(
                TITLE,
                propertyRepository.findById(propertyId)
                        .orElseThrow()
                        .getTitle()
        );
    }

    // Woning verwijderen

    @Test
    @DisplayName("API TC-04.1: Woning verwijderen als ADMIN geeft 204")
    void deleteProperty_AsAdmin_ReturnsNoContent() {
        String jwt = registerAndLogin("ADMIN");
        long propertyId = createProperty(jwt);

        deleteProperty(jwt, propertyId)
                .then()
                .statusCode(204);

        assertFalse(propertyRepository.existsById(propertyId));
    }

    @Test
    @DisplayName("API TC-04.2: Woning verwijderen als USER geeft 403")
    void deleteProperty_AsUser_ReturnsForbidden() {
        String adminJwt = registerAndLogin("ADMIN");
        String userJwt = registerAndLogin("USER");

        long propertyId = createProperty(adminJwt);

        deleteProperty(userJwt, propertyId)
                .then()
                .statusCode(403);

        assertTrue(propertyRepository.existsById(propertyId));
    }

    // Foto toevoegen

    @Test
    @DisplayName("API TC-05.1: Foto toevoegen als ADMIN geeft 201")
    void addImage_AsAdmin_ReturnsCreated() {
        String jwt = registerAndLogin("ADMIN");
        long propertyId = createProperty(jwt);

        mockImageUpload();

        Response response = postImage(jwt, propertyId);

        response.then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("imageUrl", equalTo(IMAGE_URL))
                .body("displayOrder", equalTo(0));

        long imageId = response.jsonPath().getLong("id");

        assertTrue(
                propertyImageRepository
                        .findByIdAndPropertyId(imageId, propertyId)
                        .isPresent()
        );

        getProperty(jwt, propertyId)
                .then()
                .statusCode(200)
                .body("images.id", hasItems((int) imageId))
                .body("images.imageUrl", hasItems(IMAGE_URL));
    }

    @Test
    @DisplayName("API TC-05.2: Foto toevoegen als USER geeft 403")
    void addImage_AsUser_ReturnsForbidden() {
        String adminJwt = registerAndLogin("ADMIN");
        String userJwt = registerAndLogin("USER");

        long propertyId = createProperty(adminJwt);
        long countBefore = propertyImageRepository.count();

        postImage(userJwt, propertyId)
                .then()
                .statusCode(403);

        assertEquals(countBefore, propertyImageRepository.count());
    }

    // Foto verwijderen

    @Test
    @DisplayName("API TC-06.1: Foto verwijderen als ADMIN geeft 204")
    void deleteImage_AsAdmin_ReturnsNoContent() {
        String jwt = registerAndLogin("ADMIN");

        long propertyId = createProperty(jwt);
        long imageId = createImage(jwt, propertyId);

        deleteImage(jwt, propertyId, imageId)
                .then()
                .statusCode(204);

        assertFalse(propertyImageRepository.existsById(imageId));
        assertTrue(propertyRepository.existsById(propertyId));
    }

    @Test
    @DisplayName("API TC-06.2: Foto verwijderen als USER geeft 403")
    void deleteImage_AsUser_ReturnsForbidden() {
        String adminJwt = registerAndLogin("ADMIN");
        String userJwt = registerAndLogin("USER");

        long propertyId = createProperty(adminJwt);
        long imageId = createImage(adminJwt, propertyId);

        deleteImage(userJwt, propertyId, imageId)
                .then()
                .statusCode(403);

        assertTrue(propertyImageRepository.existsById(imageId));
    }

    // Property helpers

    private Response postProperty(String jwt, String body) {
        return requestWithCsrf(jwt)
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(PROPERTIES_URL);
    }

    private Response getProperty(String jwt, long propertyId) {
        return given()
                .cookie("jwt", jwt)
                .when()
                .get(PROPERTIES_URL + "/" + propertyId);
    }

    private Response putProperty(String jwt, long propertyId, String body) {
        return requestWithCsrf(jwt)
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .put(PROPERTIES_URL + "/" + propertyId);
    }

    private Response deleteProperty(String jwt, long propertyId) {
        return requestWithCsrf(jwt)
                .when()
                .delete(PROPERTIES_URL + "/" + propertyId);
    }

    private long createProperty(String jwt) {
        return postProperty(jwt, validPropertyBody())
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");
    }

    // Image helpers

    private Response postImage(String jwt, long propertyId) {
        return requestWithCsrf(jwt)
                .multiPart("file", "woning.png", IMAGE_BYTES, "image/png")
                .when()
                .post(PROPERTIES_URL + "/" + propertyId + "/images");
    }

    private Response deleteImage(
            String jwt, long propertyId, long imageId) {

        return requestWithCsrf(jwt)
                .when()
                .delete(PROPERTIES_URL + "/" + propertyId
                        + "/images/" + imageId);
    }

    private long createImage(String jwt, long propertyId) {
        mockImageUpload();

        return postImage(jwt, propertyId)
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");
    }

    private void mockImageUpload() {
        String publicId = "test-image-" + UUID.randomUUID();

        when(cloudinaryService.uploadImage(
                any(MultipartFile.class), anyString()))
                .thenReturn(new UploadedImage(IMAGE_URL, publicId));
    }

    // Authentication helpers

    private String registerAndLogin(String role) {
        String email = uniqueEmail();

        requestWithCsrf(null)
                .contentType(ContentType.JSON)
                .body(registerBody(email))
                .when()
                .post(REGISTER_URL)
                .then()
                .statusCode(201);

        if ("ADMIN".equals(role)) {
            UserModel user = userRepository
                    .findByEmail(email)
                    .orElseThrow();

            user.setRole("ADMIN");
            userRepository.saveAndFlush(user);
        }

        String jwt = requestWithCsrf(null)
                .contentType(ContentType.JSON)
                .body(loginBody(email))
                .when()
                .post(LOGIN_URL)
                .then()
                .statusCode(200)
                .body("role", equalTo(role))
                .extract()
                .cookie("jwt");

        assertNotNull(jwt);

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

        response.then().statusCode(200);

        String csrfToken = response.asString();
        String csrfCookie = response.getCookie("XSRF-TOKEN");

        RequestSpecification request = given()
                .cookie("XSRF-TOKEN", csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken);

        if (jwt != null) {
            request.cookie("jwt", jwt);
        }

        return request;
    }

    private static String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@example.com";
    }

    private static String registerBody(String email) {
        return """
                {
                    "name": "%s",
                    "dateOfBirth": "%s",
                    "location": "%s",
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(NAME, DATE_OF_BIRTH, LOCATION, email, PASSWORD);
    }

    private static String loginBody(String email) {
        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, PASSWORD);
    }

    // Property test data

    private static String validPropertyBody() {
        return propertyBody(TITLE, DESCRIPTION, ADDRESS, RENT, LOCATION, BEDROOMS, AREA, ENERGY_LABEL, PARKING, BALCONY);
    }

    private static String updatedPropertyBody() {
        return propertyBody(
                "Appartement",
                "Modern appartement",
                "Kerkstraat 20",
                1500.00,
                "Eindhoven",
                2,
                80,
                "B",
                false,
                true
        );
    }

    private static String propertyBody(
            String title,
            String description,
            String address,
            double rent,
            String location,
            int bedrooms,
            int area,
            String energyLabel,
            boolean parking,
            boolean balcony) {

        return """
                {
                    "title": "%s",
                    "description": "%s",
                    "address": "%s",
                    "rent": %s,
                    "location": "%s",
                    "bedrooms": %d,
                    "area": %d,
                    "energyLabel": "%s",
                    "parking": %b,
                    "balcony": %b
                }
                """.formatted(title, description, address, rent, location, bedrooms, area, energyLabel, parking, balcony);
    }
}