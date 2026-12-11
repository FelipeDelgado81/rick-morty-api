package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterApiDto;
import cl.ufro.isoft.rickmorty.dto.response.LostCharacterResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CharacterService {

    private final RickMortyApiClient apiClient;

    public CharacterService(RickMortyApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<LostCharacterResponse> getLostCharacters() {
        List<CharacterApiDto> characters = apiClient.getCharactersByIdRange(1, 100);

        return characters.stream()
                .filter(c -> "unknown".equalsIgnoreCase(c.status()) && "Alien".equalsIgnoreCase(c.species()))
                .map(this::toLostCharacterResponse)
                .toList();
    }

    private LostCharacterResponse toLostCharacterResponse(CharacterApiDto dto) {
        String ubicacion = (dto.location() != null && dto.location().name() != null)
                ? dto.location().name()
                : "unknown";
        int totalEpisodios = dto.episode() != null ? dto.episode().size() : 0;

        return new LostCharacterResponse(
                dto.id(),
                dto.name(),
                dto.gender(),
                ubicacion,
                totalEpisodios
        );
    }
}
