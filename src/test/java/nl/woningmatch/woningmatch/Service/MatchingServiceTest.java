package nl.woningmatch.woningmatch.Service;

import nl.woningmatch.woningmatch.Match.Algorithm.MatchScoreCalculator;
import nl.woningmatch.woningmatch.Match.Model.Criterion;
import nl.woningmatch.woningmatch.Match.Model.CriterionScore;
import nl.woningmatch.woningmatch.Match.Model.MatchResult;
import nl.woningmatch.woningmatch.Match.Service.MatchingService;

import nl.woningmatch.woningmatch.Preference.Model.PreferenceModel;
import nl.woningmatch.woningmatch.Preference.Service.PreferenceService;

import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import nl.woningmatch.woningmatch.Property.Service.PropertyService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {
    @Mock
    private PreferenceService preferenceService;

    @Mock
    private PropertyService propertyService;

    @Mock
    private MatchScoreCalculator matchScoreCalculator;

    @InjectMocks
    private MatchingService matchingService;

    private static final Long USER_ID = 1L;
    private static final double DELTA = 0.000001;

    // TC-02.1: Woningen aflopend sorteren op matchscore.

    @Test
    @DisplayName("TC-02.1: Get matches sorted by match score")
    void getMatches_MultipleProperties_ReturnsSortedMatches() {

        PreferenceModel preference = mock(PreferenceModel.class);

        PropertyModel property1 = createProperty();
        PropertyModel property2 = createProperty();
        PropertyModel property3 = createProperty();

        MatchResult match1 = createMatchResult(property1, 75.0);
        MatchResult match2 = createMatchResult(property2, 95.0);
        MatchResult match3 = createMatchResult(property3, 85.0);

        when(preferenceService.getPreferences(USER_ID)).thenReturn(preference);

        when(propertyService.getAllProperties()).thenReturn(List.of(property1, property2, property3));

        when(matchScoreCalculator.calculate(property1, preference)).thenReturn(match1);

        when(matchScoreCalculator.calculate(property2, preference)).thenReturn(match2);

        when(matchScoreCalculator.calculate(property3, preference)).thenReturn(match3);

        List<MatchResult> results = matchingService.getMatches(USER_ID);

        assertEquals(3, results.size());

        assertSame(match2, results.get(0));
        assertSame(match3, results.get(1));
        assertSame(match1, results.get(2));

        assertEquals(95.0, results.get(0).getMatchScore(), DELTA);

        assertEquals(85.0, results.get(1).getMatchScore(), DELTA);

        assertEquals(75.0, results.get(2).getMatchScore(), DELTA);

        verify(preferenceService).getPreferences(USER_ID);
        verify(propertyService).getAllProperties();

        verify(matchScoreCalculator).calculate(property1, preference);

        verify(matchScoreCalculator).calculate(property2, preference);

        verify(matchScoreCalculator).calculate(property3, preference);
    }

    // TC-02.2: Woningen met gelijke matchscores.

    @Test
    @DisplayName("TC-02.2: Equal match scores sorted by property ID")
    void getMatches_EqualScores_ReturnsSortedByPropertyId() {

        PreferenceModel preference = mock(PreferenceModel.class);

        PropertyModel property1 = createProperty();
        PropertyModel property2 = createProperty();
        PropertyModel property3 = createProperty();

        when(property1.getId()).thenReturn(1L);
        when(property2.getId()).thenReturn(2L);
        when(property3.getId()).thenReturn(3L);

        MatchResult match1 = createMatchResult(property1, 90.0);
        MatchResult match2 = createMatchResult(property2, 90.0);
        MatchResult match3 = createMatchResult(property3, 90.0);

        when(preferenceService.getPreferences(USER_ID)).thenReturn(preference);

        when(propertyService.getAllProperties()).thenReturn(List.of(property3, property1, property2));

        when(matchScoreCalculator.calculate(property1, preference)).thenReturn(match1);

        when(matchScoreCalculator.calculate(property2, preference))
                .thenReturn(match2);

        when(matchScoreCalculator.calculate(property3, preference)).thenReturn(match3);

        List<MatchResult> results = matchingService.getMatches(USER_ID);

        assertEquals(3, results.size());

        assertEquals(1L, results.get(0).getProperty().getId());

        assertEquals(2L, results.get(1).getProperty().getId());

        assertEquals(3L, results.get(2).getProperty().getId());
    }

    // TC-02.3: Geen woningen beschikbaar.

    @Test
    @DisplayName("TC-02.3: No properties returns empty list")
    void getMatches_NoProperties_ReturnsEmptyList() {

        PreferenceModel preference = mock(PreferenceModel.class);

        when(preferenceService.getPreferences(USER_ID)).thenReturn(preference);

        when(propertyService.getAllProperties()).thenReturn(List.of());

        List<MatchResult> results = matchingService.getMatches(USER_ID);

        assertTrue(results.isEmpty());

        verify(preferenceService).getPreferences(USER_ID);
        verify(propertyService).getAllProperties();

        verifyNoInteractions(matchScoreCalculator);
    }

    // TC-02.4: Gebruiker heeft geen woonvoorkeuren.

    @Test
    @DisplayName("TC-02.4: Missing preferences returns not found")
    void getMatches_NoPreferences_ThrowsNotFoundException() {

        when(preferenceService.getPreferences(USER_ID))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Woonvoorkeuren niet gevonden"
                ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> matchingService.getMatches(USER_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(preferenceService).getPreferences(USER_ID);

        verifyNoInteractions(propertyService, matchScoreCalculator);
    }

    // TC-02.5: Eén woning beschikbaar.

    @Test
    @DisplayName("TC-02.5: Single property returns single match")
    void getMatches_SingleProperty_ReturnsSingleMatch() {

        PreferenceModel preference = mock(PreferenceModel.class);

        PropertyModel property = createProperty();

        MatchResult match = createMatchResult(property, 82.5);

        when(preferenceService.getPreferences(USER_ID)).thenReturn(preference);

        when(propertyService.getAllProperties()).thenReturn(List.of(property));

        when(matchScoreCalculator.calculate(property, preference)).thenReturn(match);

        List<MatchResult> results = matchingService.getMatches(USER_ID);

        assertEquals(1, results.size());

        assertSame(match, results.getFirst());

        assertSame(property, results.getFirst().getProperty());

        assertEquals(82.5, results.getFirst().getMatchScore(), DELTA);

        verify(matchScoreCalculator).calculate(property, preference);
    }

    // TC-02.6: Nieuwe woning toevoegen aan het aanbod.

    @Test
    @DisplayName("TC-02.6: New property preserves existing match results")
    void getMatches_NewProperty_PreservesExistingScores() {

        PreferenceModel preference = mock(PreferenceModel.class);

        PropertyModel property1 = createProperty();
        PropertyModel property2 = createProperty();
        PropertyModel property3 = createProperty();

        MatchResult match1 = createMatchResult(property1, 80.0);
        MatchResult match2 = createMatchResult(property2, 90.0);
        MatchResult match3 = createMatchResult(property3, 95.0);

        when(preferenceService.getPreferences(USER_ID))
                .thenReturn(preference);

        when(propertyService.getAllProperties())
                .thenReturn(
                        List.of(property1, property2),
                        List.of(property1, property2, property3)
                );

        when(matchScoreCalculator.calculate(property1, preference))
                .thenReturn(match1);

        when(matchScoreCalculator.calculate(property2, preference))
                .thenReturn(match2);

        when(matchScoreCalculator.calculate(property3, preference))
                .thenReturn(match3);

        List<MatchResult> initialResults = matchingService.getMatches(USER_ID);

        List<MatchResult> updatedResults = matchingService.getMatches(USER_ID);

        assertEquals(2, initialResults.size());
        assertEquals(3, updatedResults.size());

        assertSame(match2, initialResults.get(0));
        assertSame(match1, initialResults.get(1));

        assertSame(match3, updatedResults.get(0));
        assertSame(match2, updatedResults.get(1));
        assertSame(match1, updatedResults.get(2));

        assertEquals(initialResults.get(0).getMatchScore(), updatedResults.get(1).getMatchScore(), DELTA);

        assertEquals(initialResults.get(1).getMatchScore(), updatedResults.get(2).getMatchScore(), DELTA);
    }

    // Helper methods

    private PropertyModel createProperty() {

        return mock(PropertyModel.class);
    }

    private MatchResult createMatchResult(PropertyModel property, double matchScore)
    {
        CriterionScore criterionScore = new CriterionScore(Criterion.RENT, 100, matchScore / 100.0);

        return new MatchResult(property, List.of(criterionScore));
    }
}