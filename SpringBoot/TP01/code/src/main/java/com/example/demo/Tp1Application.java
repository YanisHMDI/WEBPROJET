package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Tp1Application {

    public static void main(String[] args) {
        SpringApplication.run(Tp1Application.class, args);
        // s'affiche une fois le serveur Tomcat démarré : run() rend la main après le démarrage
        System.out.println("A tester !!!!");
    }
}
