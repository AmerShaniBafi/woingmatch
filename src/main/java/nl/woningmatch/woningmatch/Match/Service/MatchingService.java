package nl.woningmatch.woningmatch.Match.Service;

import nl.woningmatch.woningmatch.Match.Algorithm.MatchScoreCalculator;
import nl.woningmatch.woningmatch.Match.Model.MatchResult;

import nl.woningmatch.woningmatch.Preference.Model.PreferenceModel;
import nl.woningmatch.woningmatch.Preference.Service.PreferenceService;

import nl.woningmatch.woningmatch.Property.Model.PropertyModel;
import nl.woningmatch.woningmatch.Property.Service.PropertyService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class MatchingService {

    private final PreferenceService preferenceService;
    private final PropertyService propertyService;
    private final MatchScoreCalculator matchScoreCalculator;

    public MatchingService(PreferenceService preferenceService, PropertyService propertyService, MatchScoreCalculator matchScoreCalculator)
    {
        this.preferenceService = preferenceService;
        this.propertyService = propertyService;
        this.matchScoreCalculator = matchScoreCalculator;
    }

    @Transactional(readOnly = true)
    public List<MatchResult> getMatches(Long userId) {

        // Haal de woonvoorkeuren van de gebruiker op.
        PreferenceModel preference = preferenceService.getPreferences(userId);

        // Haal alle beschikbare woningen op.
        List<PropertyModel> properties = propertyService.getAllProperties();

        // Maak een lege lijst voor de matchingresultaten.
        List<MatchResult> matches = new ArrayList<>();

        // Bereken voor iedere woning de matchscore.
        for (PropertyModel property : properties)
        {
            MatchResult matchResult = matchScoreCalculator.calculate(property, preference);

            matches.add(matchResult);
        }

        // Sorteer de woningen van hoogste naar laagste matchscore.
        // Bij gelijke scores sorteren we op woning-ID.
        matches.sort(
                Comparator.comparingDouble(MatchResult::getMatchScore)
                        .reversed()
                        .thenComparing(match -> match.getProperty().getId())
        );

        return matches;
    }
}