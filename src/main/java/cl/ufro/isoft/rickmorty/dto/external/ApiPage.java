package cl.ufro.isoft.rickmorty.dto.external;

import java.util.List;

/**
 * Respuesta paginada de la Rick and Morty API (/character, /location, /episode).
 */
public record ApiPage<T>(
        Info info,
        List<T> results
) {
    public record Info(int count, int pages, String next, String prev) {}
}
