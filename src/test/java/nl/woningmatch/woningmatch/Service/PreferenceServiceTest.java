package nl.woningmatch.woningmatch.Service;

import nl.woningmatch.woningmatch.Preference.Model.PreferenceModel;
import nl.woningmatch.woningmatch.Preference.Model.PreferenceWeights;
import nl.woningmatch.woningmatch.Preference.Repository.PreferenceRepository;
import nl.woningmatch.woningmatch.Preference.Service.PreferenceService;
import nl.woningmatch.woningmatch.User.Model.UserModel;
import nl.woningmatch.woningmatch.User.Repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PreferenceServiceTest {

    @Mock
    private PreferenceRepository preferenceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserModel user;

    @InjectMocks
    private PreferenceService preferenceService;

    private static final Long USER_ID = 1L;

    private PreferenceModel preference;

    @BeforeEach
    void setUp() {

        preference = createValidPreference();
    }

    // CREATE PREFERENCES

    @Test
    void createPreferences_ShouldCreatePreferences() {

        // Arrange
        when(preferenceRepository.existsByUserId(USER_ID))
                .thenReturn(false);

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(preferenceRepository.save(any(PreferenceModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        PreferenceModel result = preferenceService.createPreferences(USER_ID, preference);

        // Assert
        ArgumentCaptor<PreferenceModel> captor = ArgumentCaptor.forClass(PreferenceModel.class);

        verify(preferenceRepository).save(captor.capture());

        PreferenceModel savedPreference = captor.getValue();

        assertAll(
                () -> assertSame(user, savedPreference.getUser()),
                () -> assertEquals(
                        preference.getMaxRent(),
                        savedPreference.getMaxRent()
                ),
                () -> assertEquals(
                        preference.getPreferredLocation(),
                        savedPreference.getPreferredLocation()
                ),
                () -> assertEquals(
                        preference.getMinBedrooms(),
                        savedPreference.getMinBedrooms()
                ),
                () -> assertEquals(
                        preference.getMinArea(),
                        savedPreference.getMinArea()
                ),
                () -> assertEquals(
                        preference.getEnergyLabel(),
                        savedPreference.getEnergyLabel()
                ),
                () -> assertEquals(
                        preference.getParkingRequired(),
                        savedPreference.getParkingRequired()
                ),
                () -> assertEquals(
                        preference.getBalconyRequired(),
                        savedPreference.getBalconyRequired()
                ),
                () -> assertSame(
                        preference.getWeights(),
                        savedPreference.getWeights()
                ),
                () -> assertSame(savedPreference, result)
        );

        verify(preferenceRepository).existsByUserId(USER_ID);
        verify(userRepository).findById(USER_ID);
    }

    @Test
    void createPreferences_ShouldThrowConflict_WhenPreferencesAlreadyExist() {

        // Arrange
        when(preferenceRepository.existsByUserId(USER_ID)).thenReturn(true);

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.createPreferences(USER_ID, preference)
        );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        assertEquals("Gebruiker heeft al woonvoorkeuren", exception.getReason());

        verify(preferenceRepository).existsByUserId(USER_ID);

        verify(preferenceRepository, never()).save(any(PreferenceModel.class));

        verifyNoInteractions(userRepository);
    }

    @Test
    void createPreferences_ShouldThrowNotFound_WhenUserDoesNotExist() {

        // Arrange
        when(preferenceRepository.existsByUserId(USER_ID)).thenReturn(false);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.createPreferences(USER_ID, preference));

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        assertEquals("Gebruiker niet gevonden", exception.getReason());

        verify(userRepository).findById(USER_ID);

        verify(preferenceRepository, never()).save(any(PreferenceModel.class));
    }

    // GET PREFERENCES

    @Test
    void getPreferences_ShouldReturnPreferences() {

        // Arrange
        when(preferenceRepository.findByUserId(USER_ID)).thenReturn(Optional.of(preference));

        // Act
        PreferenceModel result = preferenceService.getPreferences(USER_ID);

        // Assert
        assertSame(preference, result);

        verify(preferenceRepository).findByUserId(USER_ID);
    }

    @Test
    void getPreferences_ShouldThrowNotFound_WhenPreferencesDoNotExist() {

        // Arrange
        when(preferenceRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.getPreferences(USER_ID)
        );

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        assertEquals("Geen woonvoorkeuren gevonden", exception.getReason());

        verify(preferenceRepository).findByUserId(USER_ID);
    }

    // UPDATE PREFERENCES

    @Test
    void updatePreferences_ShouldUpdateExistingPreferences() {

        // Arrange
        PreferenceModel existingPreference = new PreferenceModel(
                user,
                new BigDecimal("1200.00"),
                "Tilburg",
                2,
                65,
                "B",
                true,
                false,
                createValidWeights()
        );

        PreferenceWeights newWeights = new PreferenceWeights(
                20, 20, 20, 10, 10, 10, 10
        );

        PreferenceModel updatedPreference = new PreferenceModel(
                null,
                new BigDecimal("1500.00"),
                "Eindhoven",
                3,
                90,
                "A",
                false,
                true,
                newWeights
        );

        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(existingPreference));

        // Act
        PreferenceModel result = preferenceService.updatePreferences(USER_ID, updatedPreference);

        // Assert
        assertAll(
                () -> assertSame(existingPreference, result),
                () -> assertSame(user, result.getUser()),
                () -> assertEquals(new BigDecimal("1500.00"), result.getMaxRent()),
                () -> assertEquals("Eindhoven", result.getPreferredLocation()),
                () -> assertEquals(3, result.getMinBedrooms()),
                () -> assertEquals(90, result.getMinArea()),
                () -> assertEquals("A", result.getEnergyLabel()),
                () -> assertFalse(result.getParkingRequired()),
                () -> assertTrue(result.getBalconyRequired()),
                () -> assertSame(newWeights, result.getWeights())
        );

        verify(preferenceRepository).findByUserId(USER_ID);

        verify(preferenceRepository, never())
                .save(any(PreferenceModel.class));
    }

    @Test
    void updatePreferences_ShouldThrowNotFound_WhenPreferencesDoNotExist() {

        // Arrange
        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.updatePreferences(USER_ID,preference)
        );

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        assertEquals("Geen woonvoorkeuren gevonden", exception.getReason());

        verify(preferenceRepository).findByUserId(USER_ID);
    }

    // PREFERENCE VALIDATION

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPreferences")
    void createPreferences_ShouldThrowBadRequest_WhenPreferencesAreInvalid(
            String testName,
            PreferenceModel invalidPreference,
            String expectedMessage
    ) {

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.createPreferences(USER_ID, invalidPreference)
        );

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(preferenceRepository, userRepository);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPreferences")
    void updatePreferences_ShouldThrowBadRequest_WhenPreferencesAreInvalid(
            String testName,
            PreferenceModel invalidPreference,
            String expectedMessage
    ) {

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.updatePreferences(USER_ID, invalidPreference)
        );

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(preferenceRepository, userRepository);
    }

    // WEIGHT VALIDATION

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidWeights")
    void createPreferences_ShouldThrowBadRequest_WhenWeightsAreInvalid(
            String testName,
            PreferenceWeights invalidWeights,
            String expectedMessage
    ) {

        // Arrange
        PreferenceModel invalidPreference = new PreferenceModel(
                null,
                new BigDecimal("1200.00"),
                "Tilburg",
                2,
                65,
                "B",
                true,
                false,
                invalidWeights
        );

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.createPreferences(USER_ID, invalidPreference)
        );

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(preferenceRepository, userRepository);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidWeights")
    void updatePreferences_ShouldThrowBadRequest_WhenWeightsAreInvalid(
            String testName,
            PreferenceWeights invalidWeights,
            String expectedMessage
    ) {

        // Arrange
        PreferenceModel invalidPreference = new PreferenceModel(
                null,
                new BigDecimal("1200.00"),
                "Tilburg",
                2,
                65,
                "B",
                true,
                false,
                invalidWeights
        );

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.updatePreferences(
                        USER_ID,
                        invalidPreference
                )
        );

        // Assert
        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals(
                expectedMessage,
                exception.getReason()
        );

        verifyNoInteractions(
                preferenceRepository,
                userRepository
        );
    }

    // ==========================================
    // TEST DATA
    // ==========================================

    private static Stream<Arguments> invalidPreferences() {

        return Stream.of(

                Arguments.of(
                        "Voorkeuren zijn null",
                        null,
                        "Woonvoorkeuren zijn verplicht"
                ),

                Arguments.of(
                        "Huurprijs is null",
                        createPreference(
                                null, "Tilburg", 2, 65,
                                "B", true, false
                        ),
                        "Ongeldige maximale huurprijs"
                ),

                Arguments.of(
                        "Huurprijs is negatief",
                        createPreference(
                                new BigDecimal("-100"), "Tilburg",
                                2, 65, "B", true, false
                        ),
                        "Ongeldige maximale huurprijs"
                ),

                Arguments.of(
                        "Huurprijs is nul",
                        createPreference(
                                BigDecimal.ZERO, "Tilburg",
                                2, 65, "B", true, false
                        ),
                        "Ongeldige maximale huurprijs"
                ),

                Arguments.of(
                        "Huurprijs heeft meer dan twee decimalen",
                        createPreference(
                                new BigDecimal("1200.123"), "Tilburg",
                                2, 65, "B", true, false
                        ),
                        "Ongeldige maximale huurprijs"
                ),

                Arguments.of(
                        "Huurprijs heeft meer dan acht cijfers voor de komma",
                        createPreference(
                                new BigDecimal("100000000.00"), "Tilburg",
                                2, 65, "B", true, false
                        ),
                        "Ongeldige maximale huurprijs"
                ),

                Arguments.of(
                        "Locatie is null",
                        createPreference(
                                new BigDecimal("1200.00"), null,
                                2, 65, "B", true, false
                        ),
                        "Voorkeurslocatie is verplicht"
                ),

                Arguments.of(
                        "Locatie is leeg",
                        createPreference(
                                new BigDecimal("1200.00"), "",
                                2, 65, "B", true, false
                        ),
                        "Voorkeurslocatie is verplicht"
                ),

                Arguments.of(
                        "Locatie bevat alleen spaties",
                        createPreference(
                                new BigDecimal("1200.00"), "   ",
                                2, 65, "B", true, false
                        ),
                        "Voorkeurslocatie is verplicht"
                ),

                Arguments.of(
                        "Aantal slaapkamers is null",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                null, 65, "B", true, false
                        ),
                        "Minimum slaapkamers moet 0 of hoger zijn"
                ),

                Arguments.of(
                        "Aantal slaapkamers is negatief",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                -1, 65, "B", true, false
                        ),
                        "Minimum slaapkamers moet 0 of hoger zijn"
                ),

                Arguments.of(
                        "Oppervlakte is null",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, null, "B", true, false
                        ),
                        "Minimum oppervlakte moet groter zijn dan 0"
                ),

                Arguments.of(
                        "Oppervlakte is nul",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, 0, "B", true, false
                        ),
                        "Minimum oppervlakte moet groter zijn dan 0"
                ),

                Arguments.of(
                        "Oppervlakte is negatief",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, -10, "B", true, false
                        ),
                        "Minimum oppervlakte moet groter zijn dan 0"
                ),

                Arguments.of(
                        "Energielabel is null",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, 65, null, true, false
                        ),
                        "Energielabel is verplicht"
                ),

                Arguments.of(
                        "Energielabel is leeg",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, 65, "", true, false
                        ),
                        "Energielabel is verplicht"
                ),

                Arguments.of(
                        "Energielabel bevat alleen spaties",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, 65, "   ", true, false
                        ),
                        "Energielabel is verplicht"
                ),

                Arguments.of(
                        "Parkeervoorkeur is null",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, 65, "B", null, false
                        ),
                        "Parkeren en balkon moeten ingevuld zijn"
                ),

                Arguments.of(
                        "Balkonvoorkeur is null",
                        createPreference(
                                new BigDecimal("1200.00"), "Tilburg",
                                2, 65, "B", true, null
                        ),
                        "Parkeren en balkon moeten ingevuld zijn"
                )
        );
    }

    private static Stream<Arguments> invalidWeights() {

        return Stream.of(

                Arguments.of(
                        "Gewichten zijn null",
                        null,
                        "Gewichten zijn verplicht"
                ),

                Arguments.of(
                        "Een gewicht is null",
                        new PreferenceWeights(
                                null, 25, 15, 10, 10, 5, 5
                        ),
                        "Elk gewicht moet tussen 0 en 100 liggen"
                ),

                Arguments.of(
                        "Een gewicht is negatief",
                        new PreferenceWeights(
                                -1, 31, 30, 20, 10, 5, 5
                        ),
                        "Elk gewicht moet tussen 0 en 100 liggen"
                ),

                Arguments.of(
                        "Een gewicht is groter dan 100",
                        new PreferenceWeights(
                                101, 0, 0, 0, 0, 0, 0
                        ),
                        "Elk gewicht moet tussen 0 en 100 liggen"
                ),

                Arguments.of(
                        "Totaal van gewichten is lager dan 100",
                        new PreferenceWeights(
                                29, 25, 15, 10, 10, 5, 5
                        ),
                        "De gewichten moeten samen 100% zijn"
                ),

                Arguments.of(
                        "Totaal van gewichten is hoger dan 100",
                        new PreferenceWeights(
                                31, 25, 15, 10, 10, 5, 5
                        ),
                        "De gewichten moeten samen 100% zijn"
                ),

                Arguments.of(
                        "Alle gewichten zijn nul",
                        new PreferenceWeights(
                                0, 0, 0, 0, 0, 0, 0
                        ),
                        "De gewichten moeten samen 100% zijn"
                )
        );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private static PreferenceModel createValidPreference() {

        return createPreference(
                new BigDecimal("1200.00"),
                "Tilburg",
                2,
                65,
                "B",
                true,
                false
        );
    }

    private static PreferenceModel createPreference(
            BigDecimal maxRent,
            String location,
            Integer bedrooms,
            Integer area,
            String energyLabel,
            Boolean parking,
            Boolean balcony
    ) {

        return new PreferenceModel(
                null,
                maxRent,
                location,
                bedrooms,
                area,
                energyLabel,
                parking,
                balcony,
                createValidWeights()
        );
    }

    private static PreferenceWeights createValidWeights() {

        return new PreferenceWeights(
                30,
                25,
                15,
                10,
                10,
                5,
                5
        );
    }
}