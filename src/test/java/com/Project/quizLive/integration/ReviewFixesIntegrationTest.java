package com.Project.quizLive.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.repository.QuizSessionRepository;
import com.Project.quizLive.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewFixesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private QuizSessionRepository quizSessionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ---- 1. read endpoints no longer fail with lazy-loading errors ----

    @Test
    void listAndDetailEndpointsShouldReturnOk() throws Exception {
        Fixture f = fixture();
        call(get("/api/teacher/classrooms"), f.teacherToken).andExpect(status().isOk()).andExpect(jsonPath("$[0].teacherName").value("Teacher"));
        call(get("/api/student/classrooms"), f.studentToken).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Class"));
        call(get("/api/teacher/quizzes"), f.teacherToken).andExpect(status().isOk()).andExpect(jsonPath("$[0].questions[0].text").value("Q1"));
        call(get("/api/teacher/quizzes/" + f.quizId), f.teacherToken).andExpect(status().isOk());
        call(get("/api/teacher/questions"), f.teacherToken).andExpect(status().isOk());
        call(get("/api/student/sessions/" + f.sessionId), f.studentToken).andExpect(status().isOk());
    }

    // ---- 2 & 3. email case and login messages ----

    @Test
    void emailsShouldBeCaseInsensitive() throws Exception {
        String email = "Mixed." + unique() + "@Example.com";
        json(post("/api/auth/register"), null, "{\"name\":\"M\",\"email\":\"%s\",\"password\":\"password123\"}".formatted(email))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.email").value(email.toLowerCase()));
        assertThat(login(email, "password123")).isNotBlank();
        assertThat(login(email.toUpperCase(), "password123")).isNotBlank();
        json(post("/api/auth/register"), null, "{\"name\":\"M\",\"email\":\"%s\",\"password\":\"password123\"}".formatted(email.toUpperCase()))
            .andExpect(status().isConflict());
    }

    @Test
    void unknownEmailAndWrongPasswordShouldLookTheSame() throws Exception {
        String email = "known." + unique() + "@example.com";
        createUser(email, Role.STUDENT);
        String unknown = loginRaw("nobody." + unique() + "@example.com", "password123")
            .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String wrongPassword = loginRaw(email, "wrong-password")
            .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertThat((String) JsonPath.read(unknown, "$.message")).isEqualTo(JsonPath.read(wrongPassword, "$.message"));
    }

    @Test
    void tokenForDeletedUserShouldBeUnauthorized() throws Exception {
        String email = "deleted." + unique() + "@example.com";
        User user = createUser(email, Role.STUDENT);
        String token = login(email, "password123");
        userRepository.delete(user);
        call(get("/api/auth/me"), token).andExpect(status().isUnauthorized());
    }

    // ---- 4 & 5. error responses ----

    @Test
    void meWithoutTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void badInputShouldBeClientErrorsWithoutInternals() throws Exception {
        Fixture f = fixture();
        json(post("/api/teacher/questions"), f.teacherToken, questionJson("Q", "Z"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));
        call(get("/api/teacher/quizzes/not-a-uuid"), f.teacherToken).andExpect(status().isBadRequest());
        call(get("/api/teacher/does-not-exist"), f.teacherToken).andExpect(status().isNotFound());
    }

    // ---- 7. leaderboard access ----

    @Test
    void leaderboardShouldOnlyBeVisibleToSessionMembers() throws Exception {
        Fixture f = fixture();
        String outsiderEmail = "outsider." + unique() + "@example.com";
        createUser(outsiderEmail, Role.STUDENT);
        String outsiderToken = login(outsiderEmail, "password123");

        call(get("/api/leaderboard/" + f.sessionId), outsiderToken).andExpect(status().isNotFound());
        call(get("/api/leaderboard/" + f.sessionId), f.studentToken).andExpect(status().isOk());
        call(get("/api/leaderboard/" + f.sessionId), f.teacherToken).andExpect(status().isOk());
    }

    // ---- 10. no edits while a session is running; quiz re-save works ----

    @Test
    void quizAndQuestionEditsShouldBeBlockedUntilSessionEnds() throws Exception {
        Fixture f = fixture();
        call(post("/api/teacher/sessions/" + f.sessionId + "/start"), f.teacherToken).andExpect(status().isOk());

        json(put("/api/teacher/quizzes/" + f.quizId), f.teacherToken, quizJson(f.classroomId, f.questionId))
            .andExpect(status().isUnprocessableEntity());
        json(put("/api/teacher/questions/" + f.questionId), f.teacherToken, questionJson("Changed", "B"))
            .andExpect(status().isUnprocessableEntity());

        call(post("/api/teacher/sessions/" + f.sessionId + "/end"), f.teacherToken).andExpect(status().isOk());

        json(put("/api/teacher/quizzes/" + f.quizId), f.teacherToken, quizJson(f.classroomId, f.questionId))
            .andExpect(status().isOk());
        json(put("/api/teacher/questions/" + f.questionId), f.teacherToken, questionJson("Changed", "B"))
            .andExpect(status().isOk());
    }

    @Test
    void duplicateQuestionIdsShouldBeRejected() throws Exception {
        Fixture f = fixture();
        json(post("/api/teacher/quizzes"), f.teacherToken, quizJson(f.classroomId, f.questionId + "\",\"" + f.questionId))
            .andExpect(status().isUnprocessableEntity());
    }

    // ---- 12. pause keeps the remaining time ----

    @Test
    void resumeShouldContinueWithTheTimeThatWasLeft() throws Exception {
        Fixture f = fixture(); // 20 seconds per question
        call(post("/api/teacher/sessions/" + f.sessionId + "/start"), f.teacherToken).andExpect(status().isOk());

        QuizSession session = quizSessionRepository.findById(UUID.fromString(f.sessionId)).orElseThrow();
        session.setCurrentQuestionStartedAt(LocalDateTime.now().minusSeconds(15)); // 5s left
        quizSessionRepository.save(session);

        call(post("/api/teacher/sessions/" + f.sessionId + "/pause"), f.teacherToken).andExpect(status().isOk());
        Long remaining = quizSessionRepository.findById(UUID.fromString(f.sessionId)).orElseThrow().getPausedRemainingMs();
        assertThat(remaining).isBetween(4000L, 5000L);

        call(post("/api/teacher/sessions/" + f.sessionId + "/resume"), f.teacherToken).andExpect(status().isOk());
        LocalDateTime startedAt = quizSessionRepository.findById(UUID.fromString(f.sessionId)).orElseThrow().getCurrentQuestionStartedAt();
        // Deadline = startedAt + 20s should be about now + 5s, not now + 20s.
        assertThat(startedAt.plusSeconds(20)).isCloseTo(LocalDateTime.now().plusNanos(remaining * 1_000_000), within(1, ChronoUnit.SECONDS));
    }

    // ---- 13. joining ----

    @Test
    void joinedStudentsWithoutAnswersShouldAppearInResultsAndCompletedSessionsRejectJoins() throws Exception {
        Fixture f = fixture();
        call(post("/api/teacher/sessions/" + f.sessionId + "/start"), f.teacherToken).andExpect(status().isOk());
        json(post("/api/student/sessions/join"), f.studentToken, "{\"joinCode\":\"" + f.joinCode + "\"}").andExpect(status().isOk());

        call(get("/api/teacher/sessions/" + f.sessionId + "/results"), f.teacherToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.participants").value(1))
            .andExpect(jsonPath("$.studentResults[0].score").value(0))
            .andExpect(jsonPath("$.studentResults[0].rank").value(1));

        call(post("/api/teacher/sessions/" + f.sessionId + "/end"), f.teacherToken).andExpect(status().isOk());
        json(post("/api/student/sessions/join"), f.studentToken, "{\"joinCode\":\"" + f.joinCode + "\"}")
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void studentResultShouldReflectAnswers() throws Exception {
        Fixture f = fixture();
        call(post("/api/teacher/sessions/" + f.sessionId + "/start"), f.teacherToken).andExpect(status().isOk());
        json(post("/api/student/sessions/" + f.sessionId + "/answers"), f.studentToken,
            "{\"questionId\":\"" + f.questionId + "\",\"selectedOption\":\"A\"}").andExpect(status().isOk());
        call(get("/api/student/sessions/" + f.sessionId + "/result"), f.studentToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.score").value(10))
            .andExpect(jsonPath("$.rank").value(1))
            .andExpect(jsonPath("$.correctAnswers").value(1));
    }

    // ---- endpoints used by the frontend ----

    @Test
    void teacherCanReloadSessionAndBothRolesCanFetchCurrentQuestion() throws Exception {
        Fixture f = fixture();
        call(get("/api/teacher/sessions/" + f.sessionId), f.teacherToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.joinCode").value(f.joinCode));
        call(get("/api/teacher/quizzes/" + f.quizId + "/sessions"), f.teacherToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(f.sessionId));
        call(get("/api/teacher/sessions/" + f.sessionId + "/current-question"), f.teacherToken).andExpect(status().isNoContent());

        call(post("/api/teacher/sessions/" + f.sessionId + "/start"), f.teacherToken).andExpect(status().isOk());
        call(get("/api/teacher/sessions/" + f.sessionId + "/current-question"), f.teacherToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.questionNumber").value(1))
            .andExpect(jsonPath("$.options.A").value("a"))
            .andExpect(jsonPath("$.timeLimitSeconds").value(20))
            .andExpect(jsonPath("$.selectedOption").doesNotExist());

        call(get("/api/student/sessions/" + f.sessionId + "/current-question"), f.studentToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.selectedOption").doesNotExist());
        json(post("/api/student/sessions/" + f.sessionId + "/answers"), f.studentToken,
            "{\"questionId\":\"" + f.questionId + "\",\"selectedOption\":\"B\"}").andExpect(status().isOk());
        call(get("/api/student/sessions/" + f.sessionId + "/current-question"), f.studentToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.selectedOption").value("B"));

        call(post("/api/teacher/sessions/" + f.sessionId + "/pause"), f.teacherToken).andExpect(status().isOk());
        call(get("/api/student/sessions/" + f.sessionId + "/current-question"), f.studentToken)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PAUSED"));
    }

    @Test
    void corsShouldAllowLocalNetworkFrontendsOnly() throws Exception {
        mockMvc
            .perform(options("/api/auth/login").header("Origin", "http://192.168.1.48:5173").header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://192.168.1.48:5173"));
        mockMvc
            .perform(options("/api/auth/login").header("Origin", "https://evil.example.com").header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isForbidden());
    }

    // ---- helpers ----

    private record Fixture(
        String teacherToken,
        String studentToken,
        String classroomId,
        String questionId,
        String quizId,
        String sessionId,
        String joinCode
    ) {}

    private Fixture fixture() throws Exception {
        String suffix = unique();
        createUser("teacher." + suffix + "@example.com", Role.TEACHER, "Teacher");
        createUser("student." + suffix + "@example.com", Role.STUDENT, "Student");
        String teacherToken = login("teacher." + suffix + "@example.com", "password123");
        String studentToken = login("student." + suffix + "@example.com", "password123");

        String classroomId = read(json(post("/api/teacher/classrooms"), teacherToken, "{\"name\":\"Class\",\"description\":\"d\"}")
            .andExpect(status().isCreated()), "$.id");
        call(post("/api/student/classrooms/" + classroomId + "/join"), studentToken).andExpect(status().isOk());
        String questionId = read(json(post("/api/teacher/questions"), teacherToken, questionJson("Q1", "A"))
            .andExpect(status().isCreated()), "$.id");
        String quizId = read(json(post("/api/teacher/quizzes"), teacherToken, quizJson(classroomId, questionId))
            .andExpect(status().isCreated()), "$.id");
        ResultActions session = call(post("/api/teacher/quizzes/" + quizId + "/sessions"), teacherToken).andExpect(status().isCreated());
        return new Fixture(teacherToken, studentToken, classroomId, questionId, quizId, read(session, "$.id"), read(session, "$.joinCode"));
    }

    private static String questionJson(String text, String correct) {
        return """
            {"text":"%s","optionA":"a","optionB":"b","optionC":"c","optionD":"d",
             "correctOption":"%s","subject":"s","topic":"t","difficulty":"EASY"}
            """.formatted(text, correct);
    }

    private static String quizJson(String classroomId, String questionIds) {
        return """
            {"title":"Quiz","description":"d","classroomId":"%s","timePerQuestion":20,"questionIds":["%s"]}
            """.formatted(classroomId, questionIds);
    }

    private User createUser(String email, Role role) {
        return createUser(email, role, "User");
    }

    private User createUser(String email, Role role, String name) {
        return userRepository.save(
            User.builder().name(name).email(email.toLowerCase()).password(passwordEncoder.encode("password123")).role(role).build()
        );
    }

    private ResultActions loginRaw(String email, String password) throws Exception {
        return json(post("/api/auth/login"), null, "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private String login(String email, String password) throws Exception {
        return read(loginRaw(email, password).andExpect(status().isOk()), "$.token");
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mockMvc.perform(request);
    }

    private ResultActions json(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        return call(request.contentType(MediaType.APPLICATION_JSON).content(body), token);
    }

    private static String read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
