package com.poetryapp.backend;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

class ImportCommandEnvironmentTest {

    @Test
    void allowsOrdinaryWebStartupAndOneOffTranscriptCommand() {
        assertThatCode(() -> PoetryAppApplication.validateImportCommands(new MockEnvironment())).doesNotThrowAnyException();
        assertThatCode(() -> PoetryAppApplication.validateImportCommands(transcriptEnvironment())).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"app.catalog.manifest", "app.import.filename", "app.portraits.import-manifest"})
    void rejectsTranscriptCommandWithAnotherCommand(String flag) {
        assertThatThrownBy(() -> PoetryAppApplication.validateImportCommands(transcriptEnvironment().withProperty(flag, "input")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Only one import command");
    }

    @Test
    void rejectsWebOrDatabaseInitializationWithTranscriptCommand() {
        assertThatThrownBy(() -> PoetryAppApplication.validateImportCommands(
                transcriptEnvironment().withProperty("spring.main.web-application-type", "servlet")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PoetryAppApplication.validateImportCommands(
                transcriptEnvironment().withProperty("spring.flyway.enabled", "true")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PoetryAppApplication.validateImportCommands(
                transcriptEnvironment().withProperty("spring.jpa.hibernate.ddl-auto", "create")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static MockEnvironment transcriptEnvironment() {
        return new MockEnvironment()
                .withProperty("app.transcripts.manifest", "metadata/test.json")
                .withProperty("spring.main.web-application-type", "none")
                .withProperty("spring.flyway.enabled", "false");
    }
}
