package fr.cytech.projet.hamtim.philosophe;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class ApplicationPhilosophe {

    /** Topic des événements HUNGRY / EATING / DONE, lu par le moniteur. Une seule partition : un seul ordre. */
    public static final String TOPIC = "philo-evenements";

    public static void main(String[] args) {
        SpringApplication.run(ApplicationPhilosophe.class, args);
    }

    @Bean
    NewTopic evenements() {
        return TopicBuilder.name(TOPIC).partitions(1).replicas(1).build();
    }

    /** Client HTTP commun, avec des délais d'attente courts : un service en panne ne bloque pas l'appelant. */
    @Bean
    RestClient restClient(RestClient.Builder builder) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(1000);
        fabrique.setReadTimeout(2000);
        return builder.requestFactory(fabrique).build();
    }
}
