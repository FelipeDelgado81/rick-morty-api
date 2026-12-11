package cl.ufro.isoft.rickmorty.client;

import cl.ufro.isoft.rickmorty.dto.external.CharacterApiDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
public class RickMortyApiClient {

    private final RestClient restClient;

    public RickMortyApiClient(RestClient rickMortyRestClient) {
        this.restClient = rickMortyRestClient;
    }

    public List<CharacterApiDto> getCharactersByIdRange(int startId, int endId) {
        String ids = IntStream.rangeClosed(startId, endId)
                .mapToObj(String::valueOf)
                .collect(Collectors.joining(","));

        CharacterApiDto[] response = restClient.get()
                .uri("/character/{ids}", ids)
                .retrieve()
                .body(CharacterApiDto[].class);

        return response != null ? Arrays.asList(response) : List.of();
    }
}
