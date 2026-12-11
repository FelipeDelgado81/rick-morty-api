package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.RickMortyApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterApiDto;
import cl.ufro.isoft.rickmorty.dto.response.LostCharacterResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CharacterServiceTest {

    @Mock
    private RickMortyApiClient apiClient;

    @InjectMocks
    private CharacterService characterService;

    @Test
    void getLostCharacters_filtraSoloUnknownYAlien() {
        List<CharacterApiDto> mockData = List.of(
                new CharacterApiDto(1, "Rick Sanchez", "Alive", "Human", "Male",
                        new CharacterApiDto.LocationRef("Citadel of Ricks", ""), List.of("ep1", "ep2")),
                new CharacterApiDto(13, "Alien Googah", "unknown", "Alien", "unknown",
                        new CharacterApiDto.LocationRef("Earth (Replacement Dimension)", ""), List.of("ep1")),
                new CharacterApiDto(99, "Alien Dead", "Dead", "Alien", "Male",
                        new CharacterApiDto.LocationRef("Mars", ""), List.of("ep1"))
        );

        when(apiClient.getCharactersByIdRange(1, 100)).thenReturn(mockData);

        List<LostCharacterResponse> result = characterService.getLostCharacters();

        assertEquals(1, result.size());
        assertEquals(13, result.get(0).id());
        assertEquals("Alien Googah", result.get(0).nombre());
        assertEquals("unknown", result.get(0).genero());
        assertEquals("Earth (Replacement Dimension)", result.get(0).ubicacionActual());
        assertEquals(1, result.get(0).episodios());
    }
}
