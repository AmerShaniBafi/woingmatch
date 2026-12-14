package nl.woningmatch.woningmatch.Service;

import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import nl.woningmatch.woningmatch.Property.Repository.PropertyRepository;
import nl.woningmatch.woningmatch.Property.Service.PropertyService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropertyServiceTest {

    private static final Long PROPERTY_ID = 1L;

    private static final String TITLE = "Ruime woning";
    private static final String DESCRIPTION = "Woning nabij het centrum";
    private static final String ADDRESS = "Stationsstraat 10";
    private static final BigDecimal RENT = new BigDecimal("1250.00");
    private static final String LOCATION = "Tilburg";
    private static final Integer BEDROOMS = 3;
    private static final Integer AREA = 95;
    private static final String ENERGY_LABEL = "A";
    private static final Boolean PARKING = true;
    private static final Boolean BALCONY = false;

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private PropertyService propertyService;


    // ==================== CREATE ====================

    @Test
    @DisplayName("Woning toevoegen met geldige gegevens")
    void createProperty_WithValidData_ReturnsProperty() {

        PropertyModel property = validProperty();

        when(propertyRepository.save(any(PropertyModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PropertyModel result =
                propertyService.createProperty(property);

        assertNotNull(result);
        assertEquals(TITLE, result.getTitle());
        assertEquals(DESCRIPTION, result.getDescription());
        assertEquals(ADDRESS, result.getAddress());
        assertEquals(RENT, result.getRent());
        assertEquals(LOCATION, result.getLocation());
        assertEquals(BEDROOMS, result.getBedrooms());
        assertEquals(AREA, result.getArea());
        assertEquals(ENERGY_LABEL, result.getEnergyLabel());
        assertEquals(PARKING, result.getParking());
        assertEquals(BALCONY, result.getBalcony());
        assertTrue(result.getImages().isEmpty());

        verify(propertyRepository).save(result);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPropertyData")
    @DisplayName("Woning toevoegen met ongeldige gegevens")
    void createProperty_WithInvalidData_ThrowsBadRequest(
            String scenario,
            PropertyModel property,
            String expectedMessage
    ) {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> propertyService.createProperty(property)
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(propertyRepository);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validBoundaryData")
    @DisplayName("Woning toevoegen met geldige grenswaarden")
    void createProperty_WithValidBoundaryValues_ReturnsProperty(
            String scenario,
            PropertyModel property
    ) {

        when(propertyRepository.save(any(PropertyModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PropertyModel result =
                propertyService.createProperty(property);

        assertNotNull(result);
        assertEquals(property.getRent(), result.getRent());
        assertEquals(property.getBedrooms(), result.getBedrooms());
        assertEquals(property.getArea(), result.getArea());

        verify(propertyRepository).save(result);
    }


    // ==================== GET ALL ====================

    @Test
    @DisplayName("Alle bestaande woningen ophalen")
    void getAllProperties_WithExistingProperties_ReturnsProperties() {

        PropertyModel firstProperty = validProperty();
        PropertyModel secondProperty = updatedProperty();

        List<PropertyModel> properties =
                List.of(firstProperty, secondProperty);

        when(propertyRepository.findAll())
                .thenReturn(properties);

        List<PropertyModel> result =
                propertyService.getAllProperties();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertSame(firstProperty, result.get(0));
        assertSame(secondProperty, result.get(1));

        verify(propertyRepository).findAll();
    }

    @Test
    @DisplayName("Woningen ophalen wanneer geen woningen bestaan")
    void getAllProperties_WithoutProperties_ReturnsEmptyList() {

        when(propertyRepository.findAll())
                .thenReturn(List.of());

        List<PropertyModel> result =
                propertyService.getAllProperties();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(propertyRepository).findAll();
    }


    // ==================== GET BY ID ====================

    @Test
    @DisplayName("Bestaande woning ophalen")
    void getProperty_WithExistingProperty_ReturnsProperty() {

        PropertyModel property = validProperty();

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.of(property));

        PropertyModel result =
                propertyService.getProperty(PROPERTY_ID);

        assertNotNull(result);
        assertSame(property, result);

        verify(propertyRepository).findById(PROPERTY_ID);
    }

    @Test
    @DisplayName("Onbekende woning ophalen")
    void getProperty_WithUnknownProperty_ThrowsNotFound() {

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> propertyService.getProperty(PROPERTY_ID)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        assertEquals(
                "Woning niet gevonden",
                exception.getReason()
        );

        verify(propertyRepository).findById(PROPERTY_ID);
    }


    // ==================== UPDATE ====================

    @Test
    @DisplayName("Bestaande woning wijzigen met geldige gegevens")
    void updateProperty_WithValidData_ReturnsUpdatedProperty() {

        PropertyModel existingProperty = validProperty();
        PropertyModel updatedProperty = updatedProperty();

        existingProperty.addImage(
                "https://example.com/property.jpg",
                "property-image-1",
                0
        );

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.of(existingProperty));

        PropertyModel result = propertyService.updateProperty(
                PROPERTY_ID,
                updatedProperty
        );

        assertNotNull(result);
        assertSame(existingProperty, result);

        assertEquals("Appartement", result.getTitle());
        assertEquals("Modern appartement", result.getDescription());
        assertEquals("Kerkstraat 20", result.getAddress());
        assertEquals(new BigDecimal("1500.00"), result.getRent());
        assertEquals("Eindhoven", result.getLocation());
        assertEquals(2, result.getBedrooms());
        assertEquals(80, result.getArea());
        assertEquals("B", result.getEnergyLabel());
        assertEquals(false, result.getParking());
        assertEquals(true, result.getBalcony());

        // Bestaande foto's moeten behouden blijven
        assertEquals(1, result.getImages().size());

        assertEquals(
                "property-image-1",
                result.getImages().get(0).getPublicId()
        );

        verify(propertyRepository).findById(PROPERTY_ID);

        verify(propertyRepository, never())
                .save(any(PropertyModel.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPropertyData")
    @DisplayName("Woning wijzigen met ongeldige gegevens")
    void updateProperty_WithInvalidData_ThrowsBadRequest(
            String scenario,
            PropertyModel property,
            String expectedMessage
    ) {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> propertyService.updateProperty(
                                PROPERTY_ID,
                                property
                        )
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(propertyRepository);
    }

    @Test
    @DisplayName("Onbekende woning wijzigen")
    void updateProperty_WithUnknownProperty_ThrowsNotFound() {

        PropertyModel property = updatedProperty();

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> propertyService.updateProperty(
                                PROPERTY_ID,
                                property
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        assertEquals(
                "Woning niet gevonden",
                exception.getReason()
        );

        verify(propertyRepository).findById(PROPERTY_ID);

        verify(propertyRepository, never())
                .save(any(PropertyModel.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validBoundaryData")
    @DisplayName("Woning wijzigen met geldige grenswaarden")
    void updateProperty_WithValidBoundaryValues_ReturnsProperty(
            String scenario,
            PropertyModel property
    ) {

        PropertyModel existingProperty = validProperty();

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.of(existingProperty));

        PropertyModel result = propertyService.updateProperty(
                PROPERTY_ID,
                property
        );

        assertSame(existingProperty, result);
        assertEquals(property.getRent(), result.getRent());
        assertEquals(property.getBedrooms(), result.getBedrooms());
        assertEquals(property.getArea(), result.getArea());

        verify(propertyRepository).findById(PROPERTY_ID);

        verify(propertyRepository, never())
                .save(any(PropertyModel.class));
    }


    // ==================== DELETE ====================

    @Test
    @DisplayName("Bestaande woning zonder foto's verwijderen")
    void deleteProperty_WithoutImages_DeletesProperty() {

        PropertyModel property = validProperty();

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.of(property));

        propertyService.deleteProperty(PROPERTY_ID);

        verify(propertyRepository).findById(PROPERTY_ID);
        verify(propertyRepository).delete(property);
    }

    @Test
    @DisplayName("Onbekende woning verwijderen")
    void deleteProperty_WithUnknownProperty_ThrowsNotFound() {

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> propertyService.deleteProperty(PROPERTY_ID)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        assertEquals(
                "Woning niet gevonden",
                exception.getReason()
        );

        verify(propertyRepository).findById(PROPERTY_ID);

        verify(propertyRepository, never())
                .delete(any(PropertyModel.class));
    }

    @Test
    @DisplayName("Woning met bestaande foto's verwijderen")
    void deleteProperty_WithImages_ThrowsConflict() {

        PropertyModel property = validProperty();

        property.addImage(
                "https://example.com/property.jpg",
                "property-image-1",
                0
        );

        when(propertyRepository.findById(PROPERTY_ID))
                .thenReturn(Optional.of(property));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> propertyService.deleteProperty(PROPERTY_ID)
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(
                "Verwijder eerst de foto's van deze woning",
                exception.getReason()
        );

        verify(propertyRepository).findById(PROPERTY_ID);

        verify(propertyRepository, never())
                .delete(any(PropertyModel.class));
    }


    // ==================== INVALID TEST DATA ====================

    private static Stream<Arguments> invalidPropertyData() {

        return Stream.of(

                Arguments.of(
                        "Woning ontbreekt",
                        null,
                        "Woninggegevens zijn verplicht"
                ),

                // Titel
                Arguments.of(
                        "Titel is null",
                        property(null, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige titel"
                ),

                Arguments.of(
                        "Titel is leeg",
                        property("", DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige titel"
                ),

                Arguments.of(
                        "Titel bevat alleen spaties",
                        property("   ", DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige titel"
                ),

                Arguments.of(
                        "Titel bevat meer dan 255 tekens",
                        property("a".repeat(256), DESCRIPTION, ADDRESS,
                                RENT, LOCATION, BEDROOMS, AREA,
                                ENERGY_LABEL, PARKING, BALCONY),
                        "Ongeldige titel"
                ),

                // Omschrijving
                Arguments.of(
                        "Omschrijving is null",
                        property(TITLE, null, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Omschrijving is verplicht"
                ),

                Arguments.of(
                        "Omschrijving is leeg",
                        property(TITLE, "", ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Omschrijving is verplicht"
                ),

                Arguments.of(
                        "Omschrijving bevat alleen spaties",
                        property(TITLE, "   ", ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Omschrijving is verplicht"
                ),

                // Adres
                Arguments.of(
                        "Adres is null",
                        property(TITLE, DESCRIPTION, null, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldig adres"
                ),

                Arguments.of(
                        "Adres is leeg",
                        property(TITLE, DESCRIPTION, "", RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldig adres"
                ),

                Arguments.of(
                        "Adres bevat alleen spaties",
                        property(TITLE, DESCRIPTION, "   ", RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldig adres"
                ),

                Arguments.of(
                        "Adres bevat meer dan 255 tekens",
                        property(TITLE, DESCRIPTION, "a".repeat(256),
                                RENT, LOCATION, BEDROOMS, AREA,
                                ENERGY_LABEL, PARKING, BALCONY),
                        "Ongeldig adres"
                ),

                // Huurprijs
                Arguments.of(
                        "Huurprijs is null",
                        property(TITLE, DESCRIPTION, ADDRESS, null,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige huurprijs"
                ),

                Arguments.of(
                        "Huurprijs is negatief",
                        property(TITLE, DESCRIPTION, ADDRESS,
                                new BigDecimal("-100.00"),
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige huurprijs"
                ),

                Arguments.of(
                        "Huurprijs is nul",
                        property(TITLE, DESCRIPTION, ADDRESS,
                                BigDecimal.ZERO,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige huurprijs"
                ),

                Arguments.of(
                        "Huurprijs bevat meer dan twee decimalen",
                        property(TITLE, DESCRIPTION, ADDRESS,
                                new BigDecimal("1250.123"),
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige huurprijs"
                ),

                Arguments.of(
                        "Huurprijs overschrijdt maximale waarde",
                        property(TITLE, DESCRIPTION, ADDRESS,
                                new BigDecimal("100000000.00"),
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige huurprijs"
                ),

                // Locatie
                Arguments.of(
                        "Locatie is null",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                null, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige locatie"
                ),

                Arguments.of(
                        "Locatie is leeg",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                "", BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige locatie"
                ),

                Arguments.of(
                        "Locatie bevat alleen spaties",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                "   ", BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Ongeldige locatie"
                ),

                Arguments.of(
                        "Locatie bevat meer dan 255 tekens",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                "a".repeat(256), BEDROOMS, AREA,
                                ENERGY_LABEL, PARKING, BALCONY),
                        "Ongeldige locatie"
                ),

                // Slaapkamers
                Arguments.of(
                        "Aantal slaapkamers is null",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, null, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Aantal slaapkamers moet 0 of hoger zijn"
                ),

                Arguments.of(
                        "Aantal slaapkamers is negatief",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, -1, AREA, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Aantal slaapkamers moet 0 of hoger zijn"
                ),

                // Oppervlakte
                Arguments.of(
                        "Oppervlakte is null",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, null, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Oppervlakte moet groter zijn dan 0"
                ),

                Arguments.of(
                        "Oppervlakte is nul",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, 0, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Oppervlakte moet groter zijn dan 0"
                ),

                Arguments.of(
                        "Oppervlakte is negatief",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, -1, ENERGY_LABEL,
                                PARKING, BALCONY),
                        "Oppervlakte moet groter zijn dan 0"
                ),

                // Energielabel
                Arguments.of(
                        "Energielabel is null",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, null,
                                PARKING, BALCONY),
                        "Ongeldig energielabel"
                ),

                Arguments.of(
                        "Energielabel is leeg",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, "",
                                PARKING, BALCONY),
                        "Ongeldig energielabel"
                ),

                Arguments.of(
                        "Energielabel bevat alleen spaties",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, "   ",
                                PARKING, BALCONY),
                        "Ongeldig energielabel"
                ),

                Arguments.of(
                        "Energielabel bevat meer dan 255 tekens",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA,
                                "a".repeat(256), PARKING, BALCONY),
                        "Ongeldig energielabel"
                ),

                // Parkeren en balkon
                Arguments.of(
                        "Parkeren is null",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                null, BALCONY),
                        "Parkeren en balkon moeten ingevuld zijn"
                ),

                Arguments.of(
                        "Balkon is null",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, AREA, ENERGY_LABEL,
                                PARKING, null),
                        "Parkeren en balkon moeten ingevuld zijn"
                )
        );
    }


    // ==================== BOUNDARY TEST DATA ====================

    private static Stream<Arguments> validBoundaryData() {

        return Stream.of(

                Arguments.of(
                        "Minimale huurprijs",
                        property(TITLE, DESCRIPTION, ADDRESS,
                                new BigDecimal("0.01"),
                                LOCATION, BEDROOMS, AREA,
                                ENERGY_LABEL, PARKING, BALCONY)
                ),

                Arguments.of(
                        "Maximale huurprijs",
                        property(TITLE, DESCRIPTION, ADDRESS,
                                new BigDecimal("99999999.99"),
                                LOCATION, BEDROOMS, AREA,
                                ENERGY_LABEL, PARKING, BALCONY)
                ),

                Arguments.of(
                        "Minimaal aantal slaapkamers",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, 0, AREA,
                                ENERGY_LABEL, PARKING, BALCONY)
                ),

                Arguments.of(
                        "Minimale oppervlakte",
                        property(TITLE, DESCRIPTION, ADDRESS, RENT,
                                LOCATION, BEDROOMS, 1,
                                ENERGY_LABEL, PARKING, BALCONY)
                )
        );
    }


    // ==================== HELPER METHODS ====================

    private static PropertyModel validProperty() {

        return property(
                TITLE,
                DESCRIPTION,
                ADDRESS,
                RENT,
                LOCATION,
                BEDROOMS,
                AREA,
                ENERGY_LABEL,
                PARKING,
                BALCONY
        );
    }

    private static PropertyModel updatedProperty() {

        return property(
                "Appartement",
                "Modern appartement",
                "Kerkstraat 20",
                new BigDecimal("1500.00"),
                "Eindhoven",
                2,
                80,
                "B",
                false,
                true
        );
    }

    private static PropertyModel property(
            String title,
            String description,
            String address,
            BigDecimal rent,
            String location,
            Integer bedrooms,
            Integer area,
            String energyLabel,
            Boolean parking,
            Boolean balcony
    ) {

        return new PropertyModel(
                title,
                description,
                address,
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