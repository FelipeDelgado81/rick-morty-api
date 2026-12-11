package cl.ufro.isoft.rickmorty.dto.external;

import java.util.List;

/**
 * Personaje tal como lo entrega /api/character (solo los campos que usa el Desafío 2).
 */
public record SpeciesCharacterDto(
        int id,
        String name,
        String species,
        List<String> episode
) {}
