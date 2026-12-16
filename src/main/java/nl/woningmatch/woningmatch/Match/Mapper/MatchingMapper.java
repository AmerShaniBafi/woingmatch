package nl.woningmatch.woningmatch.Match.Mapper;

import nl.woningmatch.woningmatch.Match.Dto.CriterionScoreResponse;
import nl.woningmatch.woningmatch.Match.Dto.MatchResponse;

import nl.woningmatch.woningmatch.Match.Model.CriterionScore;
import nl.woningmatch.woningmatch.Match.Model.MatchResult;

import nl.woningmatch.woningmatch.Property.Dto.PropertyResponse;
import nl.woningmatch.woningmatch.Property.Mapper.PropertyMapper;

import java.util.ArrayList;
import java.util.List;

public class MatchingMapper {

    // MatchResult omzetten naar een response DTO.
    public static MatchResponse mapToDto(MatchResult matchResult) {

        // Zet de woning om naar de bestaande PropertyResponse.
        PropertyResponse propertyResponse = PropertyMapper.mapToDto(matchResult.getProperty());

        // Maak een lijst voor de afzonderlijke criterium-DTO's.
        List<CriterionScoreResponse> criterionScoreResponses = new ArrayList<>();

        // Zet iedere CriterionScore om naar een response DTO.
        for (CriterionScore criterionScore : matchResult.getCriterionScores())
        {
            CriterionScoreResponse response = mapCriterionScoreToDto(criterionScore);

            criterionScoreResponses.add(response);
        }

        // Geef de woning, totale matchscore en criteriumscores terug.
        return new MatchResponse(propertyResponse, matchResult.getMatchScore(), criterionScoreResponses);
    }

    // CriterionScore omzetten naar CriterionScoreResponse.
    private static CriterionScoreResponse mapCriterionScoreToDto(CriterionScore criterionScore)
    {
        return new CriterionScoreResponse(
                criterionScore.getCriterion(),
                criterionScore.getWeight(),
                criterionScore.getScore(),
                criterionScore.getContribution()
        );
    }
}