package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.dto.external.ApiPage;
import cl.ufro.isoft.rickmorty.dto.external.SpeciesCharacterDto;
import cl.ufro.isoft.rickmorty.dto.response.SpeciesDominanceResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SpeciesDominanceService {

    private static final ParameterizedTypeReference<ApiPage<SpeciesCharacterDto>> PAGE_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final int MAX_ATTEMPTS = 10;
    private static final long PAUSE_BETWEEN_PAGES_MS = 250;

    private final RestClient restClient;
    // Cache en memoria para no repetir consultas a la API (limita la tasa de peticiones)
    private final Map<String, SpeciesDominanceResponse> cache = new ConcurrentHashMap<>();

    private static final String API_BASE_URL = "https://rickandmortyapi.com/api";

    public SpeciesDominanceService() {
        this(RestClient.create(API_BASE_URL));
    }

    SpeciesDominanceService(RestClient restClient) {
        this.restClient = restClient;
    }

    public Optional<SpeciesDominanceResponse> getSpeciesDominance(String species) {
        String key = species.toLowerCase();
        SpeciesDominanceResponse cached = cache.get(key);
        if (cached != null) {
            return Optional.of(cached);
        }

        Optional<SpeciesDominanceResponse> result = calculate(species, fetchBySpecies(species));
        result.ifPresent(r -> cache.put(key, r));
        return result;
    }

    /** Lógica pura (sin red): cuenta los personajes de la especie y elige el más frecuente. */
    Optional<SpeciesDominanceResponse> calculate(String species, List<SpeciesCharacterDto> characters) {
        // El filtro de la API es por coincidencia parcial (p. ej. "Human" también trae "Humanoid"),
        // por eso se vuelve a filtrar con igualdad exacta.
        List<SpeciesCharacterDto> exact = characters.stream()
                .filter(c -> c.species() != null && c.species().equalsIgnoreCase(species))
                .toList();

        if (exact.isEmpty()) {
            return Optional.empty();
        }

        SpeciesCharacterDto top = exact.stream()
                .min(Comparator.comparingInt((SpeciesCharacterDto c) -> -episodeCount(c))
                        .thenComparingInt(SpeciesCharacterDto::id))
                .orElseThrow();

        return Optional.of(new SpeciesDominanceResponse(
                exact.get(0).species(),
                exact.size(),
                new SpeciesDominanceResponse.PersonajeFrecuente(top.id(), top.name(), episodeCount(top))
        ));
    }

    private List<SpeciesCharacterDto> fetchBySpecies(String species) {
        List<SpeciesCharacterDto> all = new ArrayList<>();
        int page = 1;
        int totalPages;
        try {
            do {
                ApiPage<SpeciesCharacterDto> response = fetchPage(species, page);
                if (response == null || response.results() == null) {
                    break;
                }
                all.addAll(response.results());
                totalPages = response.info() != null ? response.info().pages() : 1;
                page++;
                if (page <= totalPages) {
                    pause(PAUSE_BETWEEN_PAGES_MS);
                }
            } while (page <= totalPages);
        } catch (HttpClientErrorException.NotFound e) {
            // La API responde 404 cuando no hay personajes con ese filtro
            return List.of();
        }
        return all;
    }

    /** Pide una página; si la API responde 429 espera lo indicado en Retry-After y reintenta. */
    private ApiPage<SpeciesCharacterDto> fetchPage(String species, int page) {
        for (int attempt = 1; ; attempt++) {
            try {
                return restClient.get()
                        .uri(uri -> uri.path("/character/")
                                .queryParam("species", species)
                                .queryParam("page", page)
                                .build())
                        .retrieve()
                        .body(PAGE_TYPE);
            } catch (HttpClientErrorException.TooManyRequests e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
                sleepSeconds(retryAfterSeconds(e));
            }
        }
    }

    private static long retryAfterSeconds(HttpClientErrorException e) {
        String header = e.getResponseHeaders() != null ? e.getResponseHeaders().getFirst("Retry-After") : null;
        try {
            return header != null ? Math.max(1, Long.parseLong(header.trim())) : 2;
        } catch (NumberFormatException ex) {
            return 2;
        }
    }

    private static void sleepSeconds(long seconds) {
        pause(seconds * 1000);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static int episodeCount(SpeciesCharacterDto c) {
        return c.episode() != null ? c.episode().size() : 0;
    }
}
