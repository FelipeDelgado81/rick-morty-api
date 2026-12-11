package cl.ufro.isoft.rickmorty.dto.external;

import java.util.List;

public record CharacterApiDto(
        int id,
        String name,
        String status,
        String species,
        String gender,
        LocationRef location,
        List<String> episode
) {
    public record LocationRef(String name, String url) {}
}
