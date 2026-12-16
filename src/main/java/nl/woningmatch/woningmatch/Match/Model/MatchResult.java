package nl.woningmatch.woningmatch.Match.Model;

import nl.woningmatch.woningmatch.Property.Model.PropertyModel;

import java.util.List;

public class MatchResult {

    private final PropertyModel property;
    private final List<CriterionScore> criterionScores;

    public MatchResult(PropertyModel property, List<CriterionScore> criterionScores)
    {
        this.property = property;
        this.criterionScores = List.copyOf(criterionScores);
    }

    public PropertyModel getProperty()
    {
        return property;
    }

    public List<CriterionScore> getCriterionScores()
    {
        return criterionScores;
    }

    public double getMatchScore()
    {
        double matchScore = 0;

        for (CriterionScore criterionScore : criterionScores)
        {
            matchScore += criterionScore.getContribution();
        }

        return matchScore;
    }
}