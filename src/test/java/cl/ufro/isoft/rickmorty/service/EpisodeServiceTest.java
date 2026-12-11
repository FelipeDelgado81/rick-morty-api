package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.dto.external.EpisodeApiDto;
import cl.ufro.isoft.rickmorty.dto.response.EpisodeResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EpisodeServiceTest {

    private final EpisodeService service = new EpisodeService();

    @Test
    void toResponse_filtraOrdenaYCuentaPersonajes() {
        List<EpisodeApiDto> data = List.of(
                new EpisodeApiDto(2, "Lawnmower Dog", "December 9, 2013", "S01E02", List.of("a", "b")),
                new EpisodeApiDto(1, "Pilot", "December 2, 2013", "S01E01", List.of("a", "b", "c")),
                new EpisodeApiDto(12, "A Rickle in Time", "July 26, 2015", "S02E01", List.of("a"))
        );

        List<EpisodeResponse> result = service.toResponse(1, data);

        assertEquals(2, result.size());
        assertEquals(new EpisodeResponse("S01E01", "Pilot", "December 2, 2013", 3), result.get(0));
        assertEquals("S01E02", result.get(1).codigo());
    }

    @Test
    void isValidSeason_soloDel1Al5() {
        assertTrue(EpisodeService.isValidSeason(1));
        assertTrue(EpisodeService.isValidSeason(5));
        assertFalse(EpisodeService.isValidSeason(0));
        assertFalse(EpisodeService.isValidSeason(9));
    }
}
