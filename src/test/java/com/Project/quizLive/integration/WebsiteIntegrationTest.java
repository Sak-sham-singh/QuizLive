package com.Project.quizLive.integration;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The built frontend is served by the backend; src/test/resources/static stands in for it. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebsiteIntegrationTest {

    private static final String PAGE = "QuizLive test page";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rootServesTheAppWithoutSignIn() throws Exception {
        // Spring Boot's welcome page forwards "/" to index.html (MockMvc does not follow forwards).
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
        mockMvc.perform(get("/index.html")).andExpect(status().isOk()).andExpect(content().string(containsString(PAGE)));
    }

    @Test
    void appRoutesFallBackToTheAppPage() throws Exception {
        mockMvc.perform(get("/teacher/quizzes/123")).andExpect(status().isOk()).andExpect(content().string(containsString(PAGE)));
        mockMvc.perform(get("/play")).andExpect(status().isOk()).andExpect(content().string(containsString(PAGE)));
    }

    @Test
    void hashedAssetsAreServedWithLongCaching() throws Exception {
        mockMvc
            .perform(get("/assets/app-abc123.js"))
            .andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", containsString("max-age=31536000")));
    }

    @Test
    void missingFilesAreNotFoundInsteadOfTheAppPage() throws Exception {
        mockMvc.perform(get("/assets/missing.js")).andExpect(status().isNotFound());
        mockMvc.perform(get("/logo.png")).andExpect(status().isNotFound());
    }

    @Test
    void apiStillRequiresSignIn() throws Exception {
        mockMvc.perform(get("/api/student/classrooms")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/does-not-exist")).andExpect(status().isUnauthorized());
    }
}
