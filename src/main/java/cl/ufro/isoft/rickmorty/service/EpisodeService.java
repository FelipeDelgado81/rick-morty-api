package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.dto.external.ApiPage;
import cl.ufro.isoft.rickmorty.dto.external.EpisodeApiDto;
import cl.ufro.isoft.rickmorty.dto.response.EpisodeResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EpisodeService {

    public static final int FIRST_SEASON = 1;
    public static final int LAST_SEASON = 5;

    private static final ParameterizedTypeReference<ApiPage<EpisodeApiDto>> PAGE_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final int MAX_ATTEMPTS = 10;

    private final RestClient restClient;
    // Cache en memoria para no repetir consultas a la API (limita la tasa de peticiones)
    private final Map<Integer, List<EpisodeResponse>> cache = new ConcurrentHashMap<>();

    private static final String API_BASE_URL = "https://rickandmortyapi.com/api";

    public EpisodeService() {
        this(RestClient.create(API_BASE_URL));
    }

    EpisodeService(RestClient restClient) {
        this.restClient = restClient;
    }

    public static boolean isValidSeason(int season) {
        return season >= FIRST_SEASON && season <= LAST_SEASON;
    }

    public List<EpisodeResponse> getEpisodesBySeason(int season) {
        List<EpisodeResponse> cached = cache.get(season);
        if (cached != null) {
            return cached;
        }
        List<EpisodeResponse> result = toResponse(season, fetchBySeasonCode(seasonCode(season)));
        cache.put(season, result);
        return result;
    }

    /** Lógica pura (sin red): filtra los episodios de la temporada, los ordena y los transforma. */
    List<EpisodeResponse> toResponse(int season, List<EpisodeApiDto> episodes) {
        String code = seasonCode(season);
        return episodes.stream()
                .filter(e -> e.episode() != null && e.episode().startsWith(code + "E"))
                .sorted(Comparator.comparing(EpisodeApiDto::episode))
                .map(e -> new EpisodeResponse(
                        e.episode(),
                        e.name(),
                        e.airDate(),
                        e.characters() != null ? e.characters().size() : 0))
                .toList();
    }

    private static String seasonCode(int season) {
        return String.format("S%02d", season);
    }

    private List<EpisodeApiDto> fetchBySeasonCode(String code) {
        List<EpisodeApiDto> all = new ArrayList<>();
        int page = 1;
        int totalPages;
        try {
            do {
                ApiPage<EpisodeApiDto> response = fetchPage(code, page);
                if (response == null || response.results() == null) {
                    break;
                }
                all.addAll(response.results());
                totalPages = response.info() != null ? response.info().pages() : 1;
                page++;
            } while (page <= totalPages);
        } catch (HttpClientErrorException.NotFound e) {
            return List.of();
        }
        return all;
    }

    /** Pide una página; si la API responde 429 espera lo indicado en Retry-After y reintenta. */
    private ApiPage<EpisodeApiDto> fetchPage(String code, int page) {
        for (int attempt = 1; ; attempt++) {
            try {
                return restClient.get()
                        .uri(uri -> uri.path("/episode")
                                .queryParam("episode", code)
                                .queryParam("page", page)
                                .build())
                        .retrieve()
                        .body(PAGE_TYPE);
            } catch (HttpClientErrorException.TooManyRequests e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
                pause(retryAfterSeconds(e) * 1000);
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

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
