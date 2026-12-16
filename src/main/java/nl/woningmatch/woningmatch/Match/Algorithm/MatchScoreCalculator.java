package nl.woningmatch.woningmatch.Match.Algorithm;

import nl.woningmatch.woningmatch.Match.Model.Criterion;
import nl.woningmatch.woningmatch.Match.Model.CriterionScore;
import nl.woningmatch.woningmatch.Match.Model.MatchResult;

import nl.woningmatch.woningmatch.Preference.Model.PreferenceModel;
import nl.woningmatch.woningmatch.Preference.Model.PreferenceWeights;
import nl.woningmatch.woningmatch.Property.Model.PropertyModel;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Component
public class MatchScoreCalculator {

    private static final double ENERGY_LABEL_PENALTY = 0.15;

    private static final List<String> ENERGY_LABELS = List.of(
            "A++++",
            "A+++",
            "A++",
            "A+",
            "A",
            "B",
            "C",
            "D",
            "E",
            "F",
            "G"
    );

    public MatchResult calculate(PropertyModel property, PreferenceModel preference)
    {
        PreferenceWeights weights = preference.getWeights();

        List<CriterionScore> criterionScores = List.of(

                new CriterionScore(
                        Criterion.RENT,
                        weights.getMaxRentWeight(),
                        calculateRentScore(preference.getMaxRent(), property.getRent())
                ),

                new CriterionScore(
                        Criterion.LOCATION,
                        weights.getLocationWeight(),
                        calculateLocationScore(preference.getPreferredLocation(), property.getLocation())
                ),

                new CriterionScore(
                        Criterion.BEDROOMS,
                        weights.getBedroomsWeight(),
                        calculateBedroomsScore(preference.getMinBedrooms(), property.getBedrooms())
                ),

                new CriterionScore(
                        Criterion.AREA,
                        weights.getAreaWeight(),
                        calculateAreaScore(preference.getMinArea(), property.getArea())
                ),

                new CriterionScore(
                        Criterion.ENERGY_LABEL,
                        weights.getEnergyLabelWeight(),
                        calculateEnergyLabelScore(preference.getEnergyLabel(), property.getEnergyLabel())
                ),

                new CriterionScore(
                        Criterion.PARKING,
                        weights.getParkingWeight(),
                        calculateBooleanScore(preference.getParkingRequired(), property.getParking())
                ),

                new CriterionScore(
                        Criterion.BALCONY,
                        weights.getBalconyWeight(),
                        calculateBooleanScore(preference.getBalconyRequired(), property.getBalcony())
                )
        );

        return new MatchResult(property, criterionScores);
    }

    // Huurprijs
    private double calculateRentScore(BigDecimal maxRent, BigDecimal rent) {

        return Math.min(1.0, maxRent.doubleValue() / rent.doubleValue());
    }

    // Locatie
    private double calculateLocationScore(String preferredLocation, String propertyLocation)
    {
        if (preferredLocation.strip().equalsIgnoreCase(propertyLocation.strip()))
        {
            return 1.0;
        }

        return 0.0;
    }

    // Aantal slaapkamers
    private double calculateBedroomsScore(int minBedrooms, int bedrooms)
    {
        if (minBedrooms == 0)
        {
            return 1.0;
        }

        return Math.min(1.0, (double) bedrooms / minBedrooms);
    }

    // Oppervlakte
    private double calculateAreaScore(int minArea, int area)
    {
        return Math.min(1.0, (double) area / minArea);
    }

    // Energielabel
    private double calculateEnergyLabelScore(String preferredEnergyLabel, String propertyEnergyLabel)
    {
        int preferredIndex = ENERGY_LABELS.indexOf(preferredEnergyLabel.strip().toUpperCase(Locale.ROOT));

        int propertyIndex = ENERGY_LABELS.indexOf(propertyEnergyLabel.strip().toUpperCase(Locale.ROOT));

        if (preferredIndex == -1 || propertyIndex == -1)
        {
            return 0.0;
        }

        int difference = Math.max(0, propertyIndex - preferredIndex);

        return Math.max(0.0, 1.0 - difference * ENERGY_LABEL_PENALTY);
    }

    // Parkeren en balkon
    private double calculateBooleanScore(boolean required, boolean available)
    {
        if (!required || available)
        {
            return 1.0;
        }

        return 0.0;
    }
}