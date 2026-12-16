package nl.woningmatch.woningmatch.Match.Dto;

import nl.woningmatch.woningmatch.Match.Model.Criterion;

public class CriterionScoreResponse {

    private final Criterion criterion;
    private final int weight;
    private final double score;
    private final double contribution;

    public CriterionScoreResponse(Criterion criterion, int weight, double score, double contribution)
    {
        this.criterion = criterion;
        this.weight = weight;
        this.score = score;
        this.contribution = contribution;
    }

    public Criterion getCriterion() {
        return criterion;
    }

    public int getWeight() {
        return weight;
    }

    public double getScore() {
        return score;
    }

    public double getContribution() {
        return contribution;
    }
}