package nl.woningmatch.woningmatch.Algorithm;

import nl.woningmatch.woningmatch.Match.Algorithm.MatchScoreCalculator;
import nl.woningmatch.woningmatch.Match.Model.Criterion;
import nl.woningmatch.woningmatch.Match.Model.CriterionScore;
import nl.woningmatch.woningmatch.Match.Model.MatchResult;

import nl.woningmatch.woningmatch.Preference.Model.PreferenceModel;
import nl.woningmatch.woningmatch.Preference.Model.PreferenceWeights;
import nl.woningmatch.woningmatch.Property.Model.PropertyModel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchScoreCalculatorTest {

    private final MatchScoreCalculator calculator = new MatchScoreCalculator();

    private static final double DELTA = 0.000001;

    private static final BigDecimal MAX_RENT = new BigDecimal("1000.00");
    private static final String LOCATION = "Tilburg";
    private static final int MIN_BEDROOMS = 3;
    private static final int MIN_AREA = 80;
    private static final String ENERGY_LABEL = "A";
    private static final boolean PARKING_REQUIRED = true;
    private static final boolean BALCONY_REQUIRED = true;

    private static final int RENT_WEIGHT = 30;
    private static final int LOCATION_WEIGHT = 25;
    private static final int BEDROOMS_WEIGHT = 15;
    private static final int AREA_WEIGHT = 10;
    private static final int ENERGY_LABEL_WEIGHT = 10;
    private static final int PARKING_WEIGHT = 5;
    private static final int BALCONY_WEIGHT = 5;


    // TC-01.1: Volledige overeenkomst

    @Test
    @DisplayName("TC-01.1: Calculate full match")
    void calculate_FullMatch_Returns100Percent() {

        PreferenceModel preference = defaultPreference();
        PropertyModel property = matchingProperty();

        MatchResult result = calculator.calculate(property, preference);

        assertSame(property, result.getProperty());

        assertEquals(100.0, result.getMatchScore(), DELTA);

        assertEquals(7, result.getCriterionScores().size());

        for (Criterion criterion : Criterion.values()) {

            CriterionScore criterionScore = getCriterionScore(result, criterion);

            assertEquals(1.0, criterionScore.getScore(), DELTA);

            assertEquals(criterionScore.getWeight(), criterionScore.getContribution(), DELTA);
        }
    }

    // TC-01.2: Geen overeenkomst

    @Test
    @DisplayName("TC-01.2: Calculate no match")
    void calculate_NoMatch_Returns0Percent() {

        PreferenceWeights weights = new PreferenceWeights(
                0, 50, 0, 0, 0, 25, 25
        );

        PreferenceModel preference = createPreference(MIN_BEDROOMS, PARKING_REQUIRED, BALCONY_REQUIRED, weights);

        PropertyModel property = createProperty(
                new BigDecimal("2000.00"),
                "Eindhoven",
                1,
                40,
                "G",
                false,
                false
        );

        MatchResult result = calculator.calculate(property, preference);

        assertEquals(0.0, result.getMatchScore(), DELTA);
    }

    // TC-01.3: Gedeeltelijke overeenkomst

    @Test
    @DisplayName("TC-01.3: Calculate partial match")
    void calculate_PartialMatch_ReturnsExpectedScore() {

        PreferenceModel preference = defaultPreference();

        PropertyModel property = createProperty(
                new BigDecimal("1250.00"),
                "Tilburg",
                2,
                80,
                "B",
                true,
                false
        );

        MatchResult result = calculator.calculate(property, preference);

        assertEquals(82.5, result.getMatchScore(), DELTA);

        assertCriterionScore(result, Criterion.RENT, 30, 0.8, 24.0);

        assertCriterionScore(result, Criterion.LOCATION, 25, 1.0, 25.0);

        assertCriterionScore(result, Criterion.BEDROOMS, 15, 0.6666666666666666, 10.0);

        assertCriterionScore(result, Criterion.AREA, 10, 1.0, 10.0);

        assertCriterionScore(result, Criterion.ENERGY_LABEL, 10, 0.85, 8.5);

        assertCriterionScore(result, Criterion.PARKING, 5, 1.0, 5.0);

        assertCriterionScore(result, Criterion.BALCONY, 5, 0.0, 0.0);
    }

    // TC-01.4: Huurprijs

    @ParameterizedTest
    @DisplayName("TC-01.4: Calculate rent score")
    @CsvSource({"500.00, 1.0", "999.99, 1.0", "1000.00, 1.0", "1000.01, 0.9999900001", "1250.00, 0.8", "2000.00, 0.5", "4000.00, 0.25"})
    void calculate_Rent_ReturnsExpectedScore(String rent, double expectedScore)
    {
        PropertyModel property = createProperty(new BigDecimal(rent), LOCATION, MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL, true, true);

        MatchResult result = calculator.calculate(property, defaultPreference());

        CriterionScore score = getCriterionScore(result, Criterion.RENT);

        assertEquals(expectedScore, score.getScore(), DELTA);
    }

    // TC-01.5: Locatie

    @ParameterizedTest
    @DisplayName("TC-01.5: Calculate location score")
    @CsvSource({"Tilburg, 1.0", "tilburg, 1.0", "TILBURG, 1.0", "' Tilburg ', 1.0", "Eindhoven, 0.0", "Breda, 0.0", "Goirle, 0.0"})
    void calculate_Location_ReturnsExpectedScore(String location, double expectedScore)
    {
        PropertyModel property = createProperty(MAX_RENT, location, MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL, true, true);

        MatchResult result = calculator.calculate(property, defaultPreference());

        CriterionScore score = getCriterionScore(result, Criterion.LOCATION);

        assertEquals(expectedScore, score.getScore(), DELTA);
    }


    // TC-01.6: Slaapkamers

    @ParameterizedTest
    @DisplayName("TC-01.6: Calculate bedrooms score")
    @CsvSource({"3, 0, 0.0", "3, 1, 0.3333333333", "3, 2, 0.6666666667", "3, 3, 1.0", "3, 4, 1.0", "0, 0, 1.0", "0, 3, 1.0"})
    void calculate_Bedrooms_ReturnsExpectedScore(int minBedrooms, int bedrooms, double expectedScore)
    {
        PreferenceModel preference = createPreference(minBedrooms, PARKING_REQUIRED, BALCONY_REQUIRED, defaultWeights());

        PropertyModel property = createProperty(MAX_RENT, LOCATION, bedrooms, MIN_AREA, ENERGY_LABEL, true, true);

        MatchResult result = calculator.calculate(property, preference);

        CriterionScore score = getCriterionScore(result, Criterion.BEDROOMS);

        assertEquals(expectedScore, score.getScore(), DELTA);
    }

    // TC-01.7: Oppervlakte

    @ParameterizedTest
    @DisplayName("TC-01.7: Calculate area score")
    @CsvSource({"1, 0.0125", "20, 0.25", "40, 0.5", "60, 0.75", "79, 0.9875", "80, 1.0", "100, 1.0"})
    void calculate_Area_ReturnsExpectedScore(int area, double expectedScore)
    {
        PropertyModel property = createProperty(MAX_RENT, LOCATION, MIN_BEDROOMS, area, ENERGY_LABEL, true, true);

        MatchResult result = calculator.calculate(property, defaultPreference());

        CriterionScore score = getCriterionScore(result, Criterion.AREA);

        assertEquals(expectedScore, score.getScore(), DELTA);
    }


    // TC-01.8: Energielabel

    @ParameterizedTest
    @DisplayName("TC-01.8: Calculate energy label score")
    @CsvSource({
            "A, A++++, 1.0",
            "A, A+++, 1.0",
            "A, A++, 1.0",
            "A, A+, 1.0",
            "A, A, 1.0",
            "A, B, 0.85",
            "A, C, 0.70",
            "A, D, 0.55",
            "A, E, 0.40",
            "A, F, 0.25",
            "A, G, 0.10",
            "A++++, G, 0.0",
            "A, a, 1.0",
            "A, ' A ', 1.0",
            "A, UNKNOWN, 0.0",
            "UNKNOWN, A, 0.0"
    })
    void calculate_EnergyLabel_ReturnsExpectedScore(String preferredEnergyLabel, String propertyEnergyLabel, double expectedScore)
    {
        PreferenceModel preference = new PreferenceModel(null, MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA, preferredEnergyLabel, PARKING_REQUIRED, BALCONY_REQUIRED, defaultWeights());

        PropertyModel property = createProperty(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA, propertyEnergyLabel, true, true);

        MatchResult result = calculator.calculate(property, preference);

        CriterionScore score = getCriterionScore(result, Criterion.ENERGY_LABEL);

        assertEquals(expectedScore, score.getScore(), DELTA);
    }


    // TC-01.9: Parkeren

    @ParameterizedTest
    @DisplayName("TC-01.9: Calculate parking score")
    @CsvSource({"true, true, 1.0", "true, false, 0.0", "false, true, 1.0", "false, false, 1.0"})
    void calculate_Parking_ReturnsExpectedScore(boolean required, boolean available, double expectedScore)
    {
        PreferenceModel preference = createPreference(MIN_BEDROOMS, required, BALCONY_REQUIRED, defaultWeights());

        PropertyModel property = createProperty(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL, available, true);

        MatchResult result = calculator.calculate(property, preference);

        CriterionScore score = getCriterionScore(result, Criterion.PARKING);

        assertEquals(expectedScore, score.getScore(), DELTA);
    }

    // TC-01.10: Balkon

    @ParameterizedTest
    @DisplayName("TC-01.10: Calculate balcony score")
    @CsvSource({"true, true, 1.0", "true, false, 0.0", "false, true, 1.0", "false, false, 1.0"})
    void calculate_Balcony_ReturnsExpectedScore(boolean required, boolean available, double expectedScore)
    {
        PreferenceModel preference = createPreference(MIN_BEDROOMS, PARKING_REQUIRED, required, defaultWeights());

        PropertyModel property = createProperty(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL, true, available);

        MatchResult result = calculator.calculate(property, preference);

        CriterionScore score = getCriterionScore(result, Criterion.BALCONY);

        assertEquals(expectedScore, score.getScore(), DELTA);
    }

    // TC-01.11: Gewicht nul

    @Test
    @DisplayName("TC-01.11: Zero weight has no influence")
    void calculate_ZeroWeight_DoesNotAffectMatchScore() {

        PreferenceWeights weights = new PreferenceWeights(
                55, 0, 15, 10, 10, 5, 5
        );

        PreferenceModel preference = createPreference(MIN_BEDROOMS, PARKING_REQUIRED, BALCONY_REQUIRED, weights);

        PropertyModel property = createProperty(MAX_RENT, "Eindhoven", MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL, true, true);

        MatchResult result = calculator.calculate(property, preference);

        assertCriterionScore(result, Criterion.LOCATION, 0, 0.0, 0.0);

        assertEquals(100.0, result.getMatchScore(), DELTA);
    }

    // TC-01.12: Invloed van persoonlijke gewichten

    @Test
    @DisplayName("TC-01.12: Different weights affect match score")
    void calculate_DifferentWeights_ReturnsDifferentScores() {

        PropertyModel property = createProperty(
                new BigDecimal("2000.00"),
                LOCATION,
                MIN_BEDROOMS,
                MIN_AREA,
                ENERGY_LABEL,
                true,
                true
        );

        PreferenceWeights rentFocusedWeights =
                new PreferenceWeights(
                        100, 0, 0, 0, 0, 0, 0
                );

        PreferenceWeights locationFocusedWeights =
                new PreferenceWeights(
                        0, 100, 0, 0, 0, 0, 0
                );

        PreferenceModel rentFocusedPreference = createPreference(MIN_BEDROOMS, PARKING_REQUIRED, BALCONY_REQUIRED, rentFocusedWeights);

        PreferenceModel locationFocusedPreference =
                createPreference(
                        MIN_BEDROOMS,
                        PARKING_REQUIRED,
                        BALCONY_REQUIRED,
                        locationFocusedWeights
                );

        MatchResult rentFocusedResult = calculator.calculate(property, rentFocusedPreference);

        MatchResult locationFocusedResult = calculator.calculate(property, locationFocusedPreference);

        assertEquals(50.0, rentFocusedResult.getMatchScore(), DELTA);

        assertEquals(100.0, locationFocusedResult.getMatchScore(), DELTA);

        assertTrue(locationFocusedResult.getMatchScore() > rentFocusedResult.getMatchScore());
    }

    // TC-01.13: Deterministische berekening

    @Test
    @DisplayName("TC-01.13: Same input returns same result")
    void calculate_SameInput_ReturnsSameResult() {

        PreferenceModel preference = defaultPreference();

        PropertyModel property = createProperty(new BigDecimal("1250.00"),LOCATION, 2, 70, "B", true, false);

        MatchResult firstResult = calculator.calculate(property, preference);

        MatchResult secondResult = calculator.calculate(property, preference);

        assertEquals(firstResult.getMatchScore(), secondResult.getMatchScore(), DELTA);

        for (Criterion criterion : Criterion.values()) {

            CriterionScore firstScore = getCriterionScore(firstResult, criterion);

            CriterionScore secondScore = getCriterionScore(secondResult, criterion);

            assertEquals(firstScore.getWeight(), secondScore.getWeight());

            assertEquals(firstScore.getScore(), secondScore.getScore(), DELTA);

            assertEquals(firstScore.getContribution(), secondScore.getContribution(),DELTA);
        }
    }

    // Helper methods

    private PreferenceWeights defaultWeights() {

        return new PreferenceWeights(RENT_WEIGHT, LOCATION_WEIGHT, BEDROOMS_WEIGHT, AREA_WEIGHT, ENERGY_LABEL_WEIGHT, PARKING_WEIGHT, BALCONY_WEIGHT);
    }

    private PreferenceModel defaultPreference() {

        return createPreference(MIN_BEDROOMS, PARKING_REQUIRED, BALCONY_REQUIRED, defaultWeights());
    }

    private PreferenceModel createPreference(int minBedrooms, boolean parkingRequired, boolean balconyRequired, PreferenceWeights weights)
    {
        return new PreferenceModel(null, MAX_RENT, LOCATION, minBedrooms, MIN_AREA, ENERGY_LABEL, parkingRequired, balconyRequired, weights);
    }

    private PropertyModel matchingProperty() {

        return createProperty(MAX_RENT, LOCATION, MIN_BEDROOMS, MIN_AREA, ENERGY_LABEL, true, true);
    }

    private PropertyModel createProperty(BigDecimal rent, String location, int bedrooms, int area, String energyLabel, boolean parking, boolean balcony)
    {
        return new PropertyModel("Testwoning", "Woning voor het testen van matching", "Stationsstraat 10", rent, location, bedrooms, area, energyLabel, parking, balcony);
    }

    private CriterionScore getCriterionScore(MatchResult result, Criterion criterion)
    {
        for (CriterionScore criterionScore : result.getCriterionScores())
        {
            if (criterionScore.getCriterion() == criterion) {
                return criterionScore;
            }
        }

        throw new AssertionError("Criterium niet gevonden: " + criterion);
    }

    private void assertCriterionScore(MatchResult result, Criterion criterion, int expectedWeight, double expectedScore, double expectedContribution)
    {
        CriterionScore score = getCriterionScore(result, criterion);

        assertEquals(expectedWeight, score.getWeight());

        assertEquals(expectedScore, score.getScore(), DELTA);

        assertEquals(expectedContribution, score.getContribution(), DELTA);
    }
}