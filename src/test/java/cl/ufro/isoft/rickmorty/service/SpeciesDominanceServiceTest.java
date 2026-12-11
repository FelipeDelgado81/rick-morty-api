package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.dto.external.SpeciesCharacterDto;
import cl.ufro.isoft.rickmorty.dto.response.SpeciesDominanceResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpeciesDominanceServiceTest {

    private final SpeciesDominanceService service = new SpeciesDominanceService();

    private static SpeciesCharacterDto character(int id, String name, String species, int episodes) {
        List<String> eps = java.util.stream.IntStream.range(0, episodes).mapToObj(i -> "ep" + i).toList();
        return new SpeciesCharacterDto(id, name, species, eps);
    }

    @Test
    void calculate_cuentaSoloEspecieExactaYEligeElConMasEpisodios() {
        List<SpeciesCharacterDto> data = List.of(
                character(1, "Rick Sanchez", "Human", 51),
                character(2, "Morty Smith", "Human", 51),
                character(3, "Summer Smith", "Human", 42),
                character(4, "Humanoide", "Humanoid", 99)
        );

        Optional<SpeciesDominanceResponse> result = service.calculate("human", data);

        assertTrue(result.isPresent());
        assertEquals("Human", result.get().especie());
        assertEquals(3, result.get().totalPersonajes());
        // Empate en 51 episodios: gana el de menor ID
        assertEquals(1, result.get().personajeMasFrecuente().id());
        assertEquals("Rick Sanchez", result.get().personajeMasFrecuente().nombre());
        assertEquals(51, result.get().personajeMasFrecuente().episodios());
    }

    @Test
    void calculate_sinCoincidenciasRetornaVacio() {
        assertTrue(service.calculate("Robot", List.of(character(1, "Rick", "Human", 1))).isEmpty());
    }
}
