package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.service.EpisodeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Map;

@RestController
@RequestMapping("/episodes")
public class EpisodeController {

    private final EpisodeService episodeService;

    public EpisodeController(EpisodeService episodeService) {
        this.episodeService = episodeService;
    }

    // {season} se recibe como String para que un valor no numérico también responda 404
    @GetMapping("/season/{season}")
    public ResponseEntity<?> getEpisodesBySeason(@PathVariable String season) {
        int number;
        try {
            number = Integer.parseInt(season.trim());
        } catch (NumberFormatException e) {
            number = -1;
        }

        if (!EpisodeService.isValidSeason(number)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",
                    "Temporada '" + season + "' no encontrada. Temporadas válidas: 1, 2, 3, 4, 5"));
        }

        try {
            return ResponseEntity.ok(episodeService.getEpisodesBySeason(number));
        } catch (HttpClientErrorException.TooManyRequests e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "La Rick and Morty API está limitando las peticiones, intente nuevamente"));
        }
    }
}
