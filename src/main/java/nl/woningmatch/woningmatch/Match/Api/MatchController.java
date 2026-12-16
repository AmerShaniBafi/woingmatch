package nl.woningmatch.woningmatch.Match.Api;

import nl.woningmatch.woningmatch.Match.Dto.MatchResponse;
import nl.woningmatch.woningmatch.Match.Mapper.MatchingMapper;
import nl.woningmatch.woningmatch.Match.Model.MatchResult;
import nl.woningmatch.woningmatch.Match.Service.MatchingService;
import nl.woningmatch.woningmatch.Security.UserPrincipal;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/matching")
public class MatchController {

    private final MatchingService matchingService;

    public MatchController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping
    public ResponseEntity<List<MatchResponse>> getMatches(@AuthenticationPrincipal UserPrincipal user)
    {
        // Haal de matchingresultaten van de ingelogde gebruiker op.
        List<MatchResult> matches = matchingService.getMatches(user.id());

        // Maak een lijst voor de response DTO's.
        List<MatchResponse> responses = new ArrayList<>();

        // Zet ieder matchingresultaat om naar een response DTO.
        for (MatchResult match : matches) {

            MatchResponse response = MatchingMapper.mapToDto(match);

            responses.add(response);
        }

        // Retourneer de matchingresultaten met HTTP 200 OK.
        return ResponseEntity.ok(responses);
    }
}