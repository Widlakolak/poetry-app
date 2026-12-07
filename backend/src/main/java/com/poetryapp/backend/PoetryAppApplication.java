package com.poetryapp.backend;

import com.poetryapp.backend.media.CatalogImportCommand;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PoetryAppApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(PoetryAppApplication.class);
        app.addInitializers(context -> CatalogImportCommand.validateEnvironment(context.getEnvironment()));
        app.run(args);
    }
}
