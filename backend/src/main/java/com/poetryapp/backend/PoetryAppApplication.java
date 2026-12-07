package com.poetryapp.backend;

import java.util.List;

import com.poetryapp.backend.media.CatalogImportCommand;
import com.poetryapp.backend.media.TranscriptImportCommand;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.ConfigurableEnvironment;

@SpringBootApplication
public class PoetryAppApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(PoetryAppApplication.class);
        app.addInitializers(context -> validateImportCommands(context.getEnvironment()));
        app.run(args);
    }

    static void validateImportCommands(ConfigurableEnvironment environment) {
        long commands = List.of("app.catalog.manifest", "app.transcripts.manifest",
                        "app.import.filename", "app.portraits.import-manifest")
                .stream().filter(environment::containsProperty).count();
        if (commands > 1) {
            throw new IllegalArgumentException("Only one import command can run per process");
        }
        CatalogImportCommand.validateEnvironment(environment);
        TranscriptImportCommand.configureEnvironment(environment);
    }
}
