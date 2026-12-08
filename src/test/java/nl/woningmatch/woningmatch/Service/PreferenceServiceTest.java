package nl.woningmatch.woningmatch.Service;

import nl.woningmatch.woningmatch.Preference.Model.PreferenceModel;
import nl.woningmatch.woningmatch.Preference.Model.PreferenceWeights;
import nl.woningmatch.woningmatch.Preference.Repository.PreferenceRepository;
import nl.woningmatch.woningmatch.Preference.Service.PreferenceService;
import nl.woningmatch.woningmatch.User.Model.UserModel;
import nl.woningmatch.woningmatch.User.Repository.UserRepository;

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
import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreferenceServiceTest {

    private static final Long USER_ID = 1L;

    private static final BigDecimal MAX_RENT = new BigDecimal("1200.00");
    private static final String LOCATION = "Tilburg";
    private static final Integer MIN_BEDROOMS = 2;
    private static final Integer MIN_AREA = 65;
    private static final String ENERGY_LABEL = "B";
    private static final Boolean PARKING_REQUIRED = true;
    private static final Boolean BALCONY_REQUIRED = false;

    @Mock
    private PreferenceRepository preferenceRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private PreferenceService preferenceService;

    // Voorkeuren aanmaken

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("invalidPreferenceData")
    @DisplayName("TC-01.1: Ongeldige voorkeuren aanmaken geeft 400")
    void createPreferences_WithInvalidData_ThrowsBadRequest(String scenario, PreferenceModel preference, String expectedMessage)
    {
        ResponseStatusException exception = assertCreationRejected(preference, HttpStatus.BAD_REQUEST);

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(preferenceRepository, userRepository);
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("invalidWeightsData")
    @DisplayName("TC-01.2: Aanmaken met ongeldige gewichten geeft 400")
    void createPreferences_WithInvalidWeights_ThrowsBadRequest(String scenario, PreferenceWeights weights, String expectedMessage)
    {
        PreferenceModel preference = preference(
                MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED,
                weights
        );

        ResponseStatusException exception = assertCreationRejected(preference, HttpStatus.BAD_REQUEST);

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(preferenceRepository, userRepository);
    }

    @Test
    @DisplayName("TC-01.3: Geldige voorkeuren worden opgeslagen")
    void createPreferences_WithValidData_ReturnsPreferences() {
        PreferenceModel preference = validPreference();
        UserModel user = createUser();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(preferenceRepository.save(any(PreferenceModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PreferenceModel result =
                preferenceService.createPreferences(USER_ID, preference);

        assertNotNull(result);
        assertSame(user, result.getUser());

        assertEquals(MAX_RENT, result.getMaxRent());
        assertEquals(LOCATION, result.getPreferredLocation());
        assertEquals(MIN_BEDROOMS, result.getMinBedrooms());
        assertEquals(MIN_AREA, result.getMinArea());
        assertEquals(ENERGY_LABEL, result.getEnergyLabel());
        assertEquals(PARKING_REQUIRED, result.getParkingRequired());
        assertEquals(BALCONY_REQUIRED, result.getBalconyRequired());

        assertEquals(30, result.getWeights().getMaxRentWeight());
        assertEquals(25, result.getWeights().getLocationWeight());
        assertEquals(15, result.getWeights().getBedroomsWeight());
        assertEquals(10, result.getWeights().getAreaWeight());
        assertEquals(10, result.getWeights().getEnergyLabelWeight());
        assertEquals(5, result.getWeights().getParkingWeight());
        assertEquals(5, result.getWeights().getBalconyWeight());

        verify(preferenceRepository).existsByUserId(USER_ID);
        verify(userRepository).findById(USER_ID);
        verify(preferenceRepository).save(result);
    }

    @Test
    @DisplayName("TC-01.4: Bestaande voorkeuren aanmaken geeft 409")
    void createPreferences_WithExistingPreferences_ThrowsConflict() {
        PreferenceModel preference = validPreference();

        when(preferenceRepository.existsByUserId(USER_ID))
                .thenReturn(true);

        ResponseStatusException exception = assertCreationRejected(preference, HttpStatus.CONFLICT);

        assertEquals("Gebruiker heeft al woonvoorkeuren", exception.getReason());

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("TC-01.5: Onbekende gebruiker geeft 404")
    void createPreferences_WithUnknownUser_ThrowsNotFound() {
        PreferenceModel preference = validPreference();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertCreationRejected(preference, HttpStatus.NOT_FOUND);

        assertEquals("Gebruiker niet gevonden", exception.getReason());

        verify(userRepository).findById(USER_ID);
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("validBoundaryData")
    @DisplayName("TC-01.6: Geldige grenswaarden worden geaccepteerd")
    void createPreferences_WithValidBoundaryValues_ReturnsPreferences(String scenario, PreferenceModel preference) {

        UserModel user = createUser();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(preferenceRepository.save(any(PreferenceModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PreferenceModel result = preferenceService.createPreferences(USER_ID, preference);

        assertNotNull(result);
        assertSame(user, result.getUser());
        assertEquals(preference.getMaxRent(), result.getMaxRent());
        assertEquals(preference.getMinBedrooms(), result.getMinBedrooms());
        assertEquals(preference.getMinArea(), result.getMinArea());
        assertSame(preference.getWeights(), result.getWeights());

        verify(preferenceRepository).save(result);
    }

    // Voorkeuren ophalen

    @Test
    @DisplayName("TC-02.1: Bestaande voorkeuren worden opgehaald")
    void getPreferences_WithExistingPreferences_ReturnsPreferences() {
        PreferenceModel preference = existingPreference();

        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(preference));

        PreferenceModel result = preferenceService.getPreferences(USER_ID);

        assertNotNull(result);
        assertSame(preference, result);

        verify(preferenceRepository).findByUserId(USER_ID);
    }

    @Test
    @DisplayName("TC-02.2: Geen voorkeuren gevonden geeft 404")
    void getPreferences_WithoutExistingPreferences_ThrowsNotFound() {
        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.getPreferences(USER_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Geen woonvoorkeuren gevonden", exception.getReason());

        verify(preferenceRepository).findByUserId(USER_ID);
    }

    // Voorkeuren wijzigen

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("invalidPreferenceData")
    @DisplayName("TC-03.1: Ongeldige voorkeuren wijzigen geeft 400")
    void updatePreferences_WithInvalidData_ThrowsBadRequest(String scenario, PreferenceModel preference, String expectedMessage)
    {
        ResponseStatusException exception = assertUpdateRejected(preference, HttpStatus.BAD_REQUEST);

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(preferenceRepository, userRepository);
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("invalidWeightsData")
    @DisplayName("TC-03.2: Wijzigen met ongeldige gewichten geeft 400")
    void updatePreferences_WithInvalidWeights_ThrowsBadRequest(String scenario, PreferenceWeights weights, String expectedMessage)
    {
        PreferenceModel preference = preference(
                MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED,
                weights
        );

        ResponseStatusException exception = assertUpdateRejected(preference, HttpStatus.BAD_REQUEST);

        assertEquals(expectedMessage, exception.getReason());

        verifyNoInteractions(preferenceRepository, userRepository);
    }

    @Test
    @DisplayName("TC-03.3: Geldige wijzigingen worden toegepast")
    void updatePreferences_WithValidData_ReturnsUpdatedPreferences() {
        PreferenceModel existing = existingPreference();
        PreferenceModel updated = updatedPreference();

        UserModel originalUser = existing.getUser();

        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(existing));

        PreferenceModel result = preferenceService.updatePreferences(USER_ID, updated);

        assertNotNull(result);
        assertSame(existing, result);
        assertSame(originalUser, result.getUser());

        assertEquals(new BigDecimal("1500.00"), result.getMaxRent());
        assertEquals("Eindhoven", result.getPreferredLocation());
        assertEquals(3, result.getMinBedrooms());
        assertEquals(90, result.getMinArea());
        assertEquals("A", result.getEnergyLabel());
        assertEquals(false, result.getParkingRequired());
        assertEquals(true, result.getBalconyRequired());

        assertEquals(20, result.getWeights().getMaxRentWeight());
        assertEquals(20, result.getWeights().getLocationWeight());
        assertEquals(20, result.getWeights().getBedroomsWeight());
        assertEquals(10, result.getWeights().getAreaWeight());
        assertEquals(10, result.getWeights().getEnergyLabelWeight());
        assertEquals(10, result.getWeights().getParkingWeight());
        assertEquals(10, result.getWeights().getBalconyWeight());

        verify(preferenceRepository).findByUserId(USER_ID);
        verify(preferenceRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-03.4: Niet-bestaande voorkeuren wijzigen geeft 404")
    void updatePreferences_WithoutExistingPreferences_ThrowsNotFound() {
        PreferenceModel preference = updatedPreference();

        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertUpdateRejected(preference, HttpStatus.NOT_FOUND);

        assertEquals("Geen woonvoorkeuren gevonden", exception.getReason());

        verify(preferenceRepository).findByUserId(USER_ID);
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("validBoundaryData")
    @DisplayName("TC-03.5: Wijzigen met geldige grenswaarden wordt geaccepteerd")
    void updatePreferences_WithValidBoundaryValues_ReturnsPreferences(String scenario, PreferenceModel preference)
    {
        PreferenceModel existing = existingPreference();

        when(preferenceRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(existing));

        PreferenceModel result = preferenceService.updatePreferences(USER_ID, preference);

        assertSame(existing, result);
        assertEquals(preference.getMaxRent(), result.getMaxRent());
        assertEquals(preference.getMinBedrooms(), result.getMinBedrooms());
        assertEquals(preference.getMinArea(), result.getMinArea());
        assertSame(preference.getWeights(), result.getWeights());

        verify(preferenceRepository).findByUserId(USER_ID);
        verify(preferenceRepository, never()).save(any());
    }

    // Ongeldige testgegevens

    static Stream<Arguments> invalidPreferenceData() {
        return Stream.of(

                Arguments.of("Woonvoorkeuren ontbreken",
                        null,
                        "Woonvoorkeuren zijn verplicht"),

                Arguments.of("Maximale huurprijs ontbreekt",
                        preference(null, LOCATION, MIN_BEDROOMS, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Ongeldige maximale huurprijs"),

                Arguments.of("Maximale huurprijs is negatief",
                        preference(new BigDecimal("-100.00"), LOCATION,
                                MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL,
                                PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Ongeldige maximale huurprijs"),

                Arguments.of("Maximale huurprijs is nul",
                        preference(BigDecimal.ZERO, LOCATION,
                                MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL,
                                PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Ongeldige maximale huurprijs"),

                Arguments.of("Maximale huurprijs heeft meer dan twee decimalen",
                        preference(new BigDecimal("1200.123"), LOCATION,
                                MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL,
                                PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Ongeldige maximale huurprijs"),

                Arguments.of("Maximale huurprijs heeft meer dan acht cijfers voor de komma",
                        preference(new BigDecimal("100000000.00"), LOCATION,
                                MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL,
                                PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Ongeldige maximale huurprijs"),

                Arguments.of("Voorkeurslocatie ontbreekt",
                        preference(MAX_RENT, null, MIN_BEDROOMS, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Voorkeurslocatie is verplicht"),

                Arguments.of("Voorkeurslocatie is leeg",
                        preference(MAX_RENT, "", MIN_BEDROOMS, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Voorkeurslocatie is verplicht"),

                Arguments.of("Voorkeurslocatie bevat alleen spaties",
                        preference(MAX_RENT, "   ", MIN_BEDROOMS, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Voorkeurslocatie is verplicht"),

                Arguments.of("Minimum slaapkamers ontbreekt",
                        preference(MAX_RENT, LOCATION, null, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Minimum slaapkamers moet 0 of hoger zijn"),

                Arguments.of("Minimum slaapkamers is negatief",
                        preference(MAX_RENT, LOCATION, -1, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Minimum slaapkamers moet 0 of hoger zijn"),

                Arguments.of("Minimum oppervlakte ontbreekt",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, null,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Minimum oppervlakte moet groter zijn dan 0"),

                Arguments.of("Minimum oppervlakte is nul",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, 0,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Minimum oppervlakte moet groter zijn dan 0"),

                Arguments.of("Minimum oppervlakte is negatief",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, -10,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Minimum oppervlakte moet groter zijn dan 0"),

                Arguments.of("Energielabel ontbreekt",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                                null, PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Energielabel is verplicht"),

                Arguments.of("Energielabel is leeg",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                                "", PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Energielabel is verplicht"),

                Arguments.of("Energielabel bevat alleen spaties",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                                "   ", PARKING_REQUIRED, BALCONY_REQUIRED),
                        "Energielabel is verplicht"),

                Arguments.of("Parkeervoorkeur ontbreekt",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                                ENERGY_LABEL, null, BALCONY_REQUIRED),
                        "Parkeren en balkon moeten ingevuld zijn"),

                Arguments.of("Balkonvoorkeur ontbreekt",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, null),
                        "Parkeren en balkon moeten ingevuld zijn")
        );
    }

    static Stream<Arguments> invalidWeightsData() {
        return Stream.of(

                Arguments.of("Gewichten ontbreken",
                        null,
                        "Gewichten zijn verplicht"),

                Arguments.of("Een gewicht ontbreekt",
                        new PreferenceWeights(null, 25, 15, 10, 10, 5, 5),
                        "Elk gewicht moet tussen 0 en 100 liggen"),

                Arguments.of("Een gewicht is negatief",
                        new PreferenceWeights(-1, 31, 30, 20, 10, 5, 5),
                        "Elk gewicht moet tussen 0 en 100 liggen"),

                Arguments.of("Een gewicht is groter dan 100",
                        new PreferenceWeights(101, 0, 0, 0, 0, 0, 0),
                        "Elk gewicht moet tussen 0 en 100 liggen"),

                Arguments.of("Gewichten zijn samen 99 procent",
                        new PreferenceWeights(29, 25, 15, 10, 10, 5, 5),
                        "De gewichten moeten samen 100% zijn"),

                Arguments.of("Gewichten zijn samen 101 procent",
                        new PreferenceWeights(31, 25, 15, 10, 10, 5, 5),
                        "De gewichten moeten samen 100% zijn"),

                Arguments.of("Alle gewichten zijn nul",
                        new PreferenceWeights(0, 0, 0, 0, 0, 0, 0),
                        "De gewichten moeten samen 100% zijn")
        );
    }

    // Geldige grenswaarden

    static Stream<Arguments> validBoundaryData() {
        return Stream.of(

                Arguments.of("Minimale geldige huurprijs",
                        preference(new BigDecimal("0.01"), LOCATION,
                                MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL,
                                PARKING_REQUIRED, BALCONY_REQUIRED)),

                Arguments.of("Maximale geldige huurprijs",
                        preference(new BigDecimal("99999999.99"), LOCATION,
                                MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL,
                                PARKING_REQUIRED, BALCONY_REQUIRED)),

                Arguments.of("Minimum slaapkamers is nul",
                        preference(MAX_RENT, LOCATION, 0, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED)),

                Arguments.of("Minimum oppervlakte is één",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, 1,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED)),

                Arguments.of("Eén gewicht is 100 en de overige zijn nul",
                        preference(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED,
                                new PreferenceWeights(100, 0, 0, 0, 0, 0, 0)))
        );
    }

    // Helpers

    private ResponseStatusException assertCreationRejected(PreferenceModel preference, HttpStatus expectedStatus)
    {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.createPreferences(USER_ID, preference)
        );

        assertEquals(expectedStatus, exception.getStatusCode());

        verify(preferenceRepository, never()).save(any());

        return exception;
    }

    private ResponseStatusException assertUpdateRejected(PreferenceModel preference, HttpStatus expectedStatus)
    {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> preferenceService.updatePreferences(USER_ID, preference)
        );

        assertEquals(expectedStatus, exception.getStatusCode());

        verify(preferenceRepository, never()).save(any());

        return exception;
    }

    private static PreferenceModel validPreference() {
        return preference(
                MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA,
                ENERGY_LABEL, PARKING_REQUIRED, BALCONY_REQUIRED
        );
    }

    private static PreferenceModel existingPreference() {
        return new PreferenceModel(
                createUser(),
                MAX_RENT,
                LOCATION,
                MIN_BEDROOMS,
                MIN_AREA,
                ENERGY_LABEL,
                PARKING_REQUIRED,
                BALCONY_REQUIRED,
                validWeights()
        );
    }

    private static PreferenceModel updatedPreference() {
        return preference(
                new BigDecimal("1500.00"),
                "Eindhoven",
                3,
                90,
                "A",
                false,
                true,
                new PreferenceWeights(20, 20, 20, 10, 10, 10, 10)
        );
    }

    private static PreferenceModel preference(
            BigDecimal maxRent,
            String location,
            Integer bedrooms,
            Integer area,
            String energyLabel,
            Boolean parking,
            Boolean balcony) {

        return preference(
                maxRent, location, bedrooms, area,
                energyLabel, parking, balcony, validWeights()
        );
    }

    private static PreferenceModel preference(
            BigDecimal maxRent,
            String location,
            Integer bedrooms,
            Integer area,
            String energyLabel,
            Boolean parking,
            Boolean balcony,
            PreferenceWeights weights) {

        return new PreferenceModel(
                null,
                maxRent,
                location,
                bedrooms,
                area,
                energyLabel,
                parking,
                balcony,
                weights
        );
    }

    private static PreferenceWeights validWeights() {
        return new PreferenceWeights(30, 25, 15, 10, 10, 5, 5);
    }

    private static UserModel createUser() {
        return new UserModel(
                "Henk",
                LocalDate.of(2002, 5, 23),
                "Tilburg",
                "henk@fontys.nl",
                "hashedPassword",
                "USER"
        );
    }
}