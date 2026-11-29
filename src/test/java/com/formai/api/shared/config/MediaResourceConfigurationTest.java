package com.formai.api.shared.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@WebMvcTest(MediaResourceConfigurationTest.ProbeController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, MediaResourceConfiguration.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
/**
 * MediaResourceConfigurationTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MediaResourceConfigurationTest {
    private static final Path ROOT;

    static {
        try {
            ROOT = Files.createTempDirectory("formai-media-test-");
            Files.createDirectory(ROOT.resolve("machine-media"));
            Files.createDirectory(ROOT.resolve("recognition-photos"));
            Files.writeString(ROOT.resolve("machine-media/guide.mp4"), "public");
            Files.writeString(ROOT.resolve("recognition-photos/private.jpg"), "private");
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("formai.files.root", ROOT::toString);
    }

    @Autowired MockMvc mvc;

    @RestController
    static class ProbeController {
        @GetMapping("/unused-media-probe")
        String get() {
            return "unused";
        }
    }

    @Test
    void servesOnlyPublicModuleFilesWithoutJwt() throws Exception {
        mvc.perform(get("/media/guide.mp4"))
                .andExpect(status().isOk())
                .andExpect(content().string("public"));
    }

    @Test
    void privatePhotosAreNotUnderPublicMedia() throws Exception {
        mvc.perform(get("/media/private.jpg")).andExpect(status().isNotFound());
        mvc.perform(get("/recognition-photos/private.jpg")).andExpect(status().isForbidden());
    }

    @org.junit.jupiter.api.AfterAll
    static void clean() throws IOException {
        try (var paths = Files.walk(ROOT)) {
            for (var path : paths.sorted(java.util.Comparator.reverseOrder()).toList())
                Files.deleteIfExists(path);
        }
    }
}
