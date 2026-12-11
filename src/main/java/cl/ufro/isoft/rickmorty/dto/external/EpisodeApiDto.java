package cl.ufro.isoft.rickmorty.dto.external;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record EpisodeApiDto(
        int id,
        String name,
        @JsonProperty("air_date") String airDate,
        String episode,
        List<String> characters
) {}
