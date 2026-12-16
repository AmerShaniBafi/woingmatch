package nl.woningmatch.woningmatch.Match.Model;

public class CriterionScore {

    private final Criterion criterion;
    private final int weight;
    private final double score;

    public CriterionScore(
            Criterion criterion,
            int weight,
            double score) {

        this.criterion = criterion;
        this.weight = weight;
        this.score = score;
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
        return weight * score;
    }
}