package cl.ufro.isoft.rickmorty.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient rickMortyRestClient() {
        return RestClient.builder()
                .baseUrl("https://rickandmortyapi.com/api")
                .build();
    }
}
