package com.example.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** produit-service est simulé par MockRestServiceServer : pas besoin de le lancer. */
class ClientControllerTest {

    @Test
    void transmetLaReponseDeProduitService() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://produit");
        MockRestServiceServer serveur = MockRestServiceServer.bindTo(builder).build();
        serveur.expect(requestTo("http://produit/produits/1")).andRespond(withSuccess(
                "{\"id\":1,\"nom\":\"Ordinateur\",\"prix\":1200}", MediaType.APPLICATION_JSON));

        ResponseEntity<?> reponse = new ClientController(builder.build()).produit(1L);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reponse.getBody()).isEqualTo(new Produit(1L, "Ordinateur", 1200));
        serveur.verify();
    }

    @Test
    void produitInconnuDonne404() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://produit");
        MockRestServiceServer.bindTo(builder).build().expect(requestTo("http://produit/produits/9"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThat(new ClientController(builder.build()).produit(9L).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void produitServiceArreteDonne503() {
        // port 1 : rien n'écoute, la connexion est refusée
        ResponseEntity<?> reponse = new ClientController(RestClient.create("http://localhost:1")).produit(1L);
        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(reponse.getBody()).isEqualTo(Map.of("erreur", "produit-service indisponible"));
    }
}
