#!/usr/bin/env bash
set -e

BASE_MAIN="src/main/java/cl/ufro/isoft/rickmorty"
BASE_TEST="src/test/java/cl/ufro/isoft/rickmorty"

cat << 'JAVA' > "$BASE_MAIN/dto/external/LocationApiDto.java"
package cl.ufro.isoft.rickmorty.dto.external;

import java.util.List;

public record LocationApiDto(
        int id,
        String name,
        String type,
        String dimension,
        List<String> residents
) {}
JAVA

cat << 'JAVA' > "$BASE_MAIN/dto/response/LocationCensusResponse.java"
package cl.ufro.isoft.rickmorty.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public record LocationCensusResponse(
        int id,
        String nombre,
        String tipo,
        String dimension,
        @JsonProperty("total_residentes") int totalResidentes,
        @JsonProperty("estado_residentes") Map<String, Integer> estadoResidentes
) {}
JAVA

cat << 'JAVA' > "$BASE_MAIN/exception/ResourceNotFoundException.java"
package cl.ufro.isoft.rickmorty.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
JAVA

cat << 'JAVA' > "$BASE_MAIN/exception/GlobalExceptionHandler.java"
package cl.ufro.isoft.rickmorty.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
    }
}
JAVA

cat << 'JAVA' > "$BASE_MAIN/client/LocationApiClient.java"
package cl.ufro.isoft.rickmorty.client;

import cl.ufro.isoft.rickmorty.dto.external.CharacterApiDto;
import cl.ufro.isoft.rickmorty.dto.external.LocationApiDto;
import cl.ufro.isoft.rickmorty.exception.ResourceNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;

@Component
public class LocationApiClient {

    private final RestClient restClient;

    public LocationApiClient(RestClient rickMortyRestClient) {
        this.restClient = rickMortyRestClient;
    }

    public LocationApiDto getLocationById(int id) {
        try {
            return restClient.get()
                    .uri("/location/{id}", id)
                    .retrieve()
                    .body(LocationApiDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Ubicación '" + id + "' no encontrada");
        }
    }

    public List<CharacterApiDto> getCharactersByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        if (ids.size() == 1) {
            CharacterApiDto single = restClient.get()
                    .uri("/character/{id}", ids.get(0))
                    .retrieve()
                    .body(CharacterApiDto.class);
            return single != null ? List.of(single) : List.of();
        }
        String joinedIds = String.join(",", ids);
        CharacterApiDto[] batch = restClient.get()
                .uri("/character/{ids}", joinedIds)
                .retrieve()
                .body(CharacterApiDto[].class);
        return batch != null ? Arrays.asList(batch) : List.of();
    }
}
JAVA

cat << 'JAVA' > "$BASE_MAIN/service/LocationService.java"
package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.LocationApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterApiDto;
import cl.ufro.isoft.rickmorty.dto.external.LocationApiDto;
import cl.ufro.isoft.rickmorty.dto.response.LocationCensusResponse;
import cl.ufro.isoft.rickmorty.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LocationService {

    private final LocationApiClient locationApiClient;

    public LocationService(LocationApiClient locationApiClient) {
        this.locationApiClient = locationApiClient;
    }

    public LocationCensusResponse getLocationCensus(int id) {
        LocationApiDto location = locationApiClient.getLocationById(id);
        if (location == null) {
            throw new ResourceNotFoundException("Ubicación '" + id + "' no encontrada");
        }

        Map<String, Integer> statusCounts = new LinkedHashMap<>();
        statusCounts.put("Alive", 0);
        statusCounts.put("Dead", 0);
        statusCounts.put("unknown", 0);

        List<String> residentUrls = location.residents() != null ? location.residents() : List.of();
        if (!residentUrls.isEmpty()) {
            List<String> residentIds = residentUrls.stream()
                    .map(url -> url.substring(url.lastIndexOf("/") + 1))
                    .toList();

            List<CharacterApiDto> residents = locationApiClient.getCharactersByIds(residentIds);
            for (CharacterApiDto resident : residents) {
                String status = resident.status();
                if (statusCounts.containsKey(status)) {
                    statusCounts.put(status, statusCounts.get(status) + 1);
                } else {
                    statusCounts.put("unknown", statusCounts.get("unknown") + 1);
                }
            }
        }

        return new LocationCensusResponse(
                location.id(),
                location.name(),
                location.type(),
                location.dimension(),
                residentUrls.size(),
                statusCounts
        );
    }
}
JAVA

cat << 'JAVA' > "$BASE_MAIN/controller/LocationController.java"
package cl.ufro.isoft.rickmorty.controller;

import cl.ufro.isoft.rickmorty.dto.response.LocationCensusResponse;
import cl.ufro.isoft.rickmorty.service.LocationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping("/{id}/census")
    public LocationCensusResponse getLocationCensus(@PathVariable int id) {
        return locationService.getLocationCensus(id);
    }
}
JAVA

cat << 'JAVA' > "$BASE_TEST/service/LocationServiceTest.java"
package cl.ufro.isoft.rickmorty.service;

import cl.ufro.isoft.rickmorty.client.LocationApiClient;
import cl.ufro.isoft.rickmorty.dto.external.CharacterApiDto;
import cl.ufro.isoft.rickmorty.dto.external.LocationApiDto;
import cl.ufro.isoft.rickmorty.dto.response.LocationCensusResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocationServiceTest {

    @Mock
    private LocationApiClient locationApiClient;

    @InjectMocks
    private LocationService locationService;

    @Test
    void getLocationCensus_calculaEstadosCorrectamente() {
        LocationApiDto location = new LocationApiDto(
                1, "Earth (C-137)", "Planet", "Dimension C-137",
                List.of("https://rickandmortyapi.com/api/character/1", "https://rickandmortyapi.com/api/character/2")
        );
        List<CharacterApiDto> residents = List.of(
                new CharacterApiDto(1, "Rick", "Alive", "Human", "Male", null, List.of()),
                new CharacterApiDto(2, "Morty", "Dead", "Human", "Male", null, List.of())
        );

        when(locationApiClient.getLocationById(1)).thenReturn(location);
        when(locationApiClient.getCharactersByIds(List.of("1", "2"))).thenReturn(residents);

        LocationCensusResponse response = locationService.getLocationCensus(1);

        assertEquals(1, response.id());
        assertEquals("Earth (C-137)", response.nombre());
        assertEquals(2, response.totalResidentes());
        assertEquals(1, response.estadoResidentes().get("Alive"));
        assertEquals(1, response.estadoResidentes().get("Dead"));
        assertEquals(0, response.estadoResidentes().get("unknown"));
    }
}
JAVA

echo "Desafio 3 generado."
