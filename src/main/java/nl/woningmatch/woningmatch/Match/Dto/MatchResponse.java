package nl.woningmatch.woningmatch.Match.Dto;

import nl.woningmatch.woningmatch.Property.Dto.PropertyResponse;

import java.util.List;

public class MatchResponse {

    private final PropertyResponse property;
    private final double matchScore;
    private final List<CriterionScoreResponse> criterionScores;

    public MatchResponse(PropertyResponse property, double matchScore, List<CriterionScoreResponse> criterionScores)
    {
        this.property = property;
        this.matchScore = matchScore;
        this.criterionScores = List.copyOf(criterionScores);
    }

    public PropertyResponse getProperty() {
        return property;
    }

    public double getMatchScore() {
        return matchScore;
    }

    public List<CriterionScoreResponse> getCriterionScores() {
        return criterionScores;
    }
}