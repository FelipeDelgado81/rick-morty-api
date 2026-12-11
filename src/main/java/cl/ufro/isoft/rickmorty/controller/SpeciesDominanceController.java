package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.service.SpeciesDominanceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Map;

@RestController
@RequestMapping("/characters")
public class SpeciesDominanceController {

    private final SpeciesDominanceService speciesDominanceService;

    public SpeciesDominanceController(SpeciesDominanceService speciesDominanceService) {
        this.speciesDominanceService = speciesDominanceService;
    }

    @GetMapping("/species-dominance/{species}")
    public ResponseEntity<?> getSpeciesDominance(@PathVariable String species) {
        try {
            return speciesDominanceService.getSpeciesDominance(species)
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(Map.of("error", "Especie '" + species + "' no encontrada")));
        } catch (HttpClientErrorException.TooManyRequests e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "La Rick and Morty API está limitando las peticiones, intente nuevamente"));
        }
    }
}
