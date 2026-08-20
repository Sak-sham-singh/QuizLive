package com.Project.quizLive.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuizFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void teacherAndStudentShouldCompleteBasicQuizFlow() throws Exception {
        userRepository.save(
            User
                .builder()
                .name("Teacher One")
                .email("teacher@example.com")
                .password(passwordEncoder.encode("password123"))
                .role(Role.TEACHER)
                .build()
        );
        userRepository.save(
            User
                .builder()
                .name("Student One")
                .email("student@example.com")
                .password(passwordEncoder.encode("password123"))
                .role(Role.STUDENT)
                .build()
        );

        String teacherToken = login("teacher@example.com", "password123");
        String studentToken = login("student@example.com", "password123");

        String classroomId = jsonField(
            mockMvc
                .perform(
                    post("/api/teacher/classrooms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Class A\",\"description\":\"desc\"}")
                )
                .andExpect(status().isCreated())
                .andReturn(),
            "id"
        );

        mockMvc
            .perform(post("/api/student/classrooms/" + classroomId + "/join").header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
            .andExpect(status().isOk());

        String questionId = jsonField(
            mockMvc
                .perform(
                    post("/api/teacher/questions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            """
                            {
                              "text":"What is JVM?",
                              "optionA":"Java Virtual Machine",
                              "optionB":"Java Very Much",
                              "optionC":"Just VM",
                              "optionD":"None",
                              "correctOption":"A",
                              "subject":"Java",
                              "topic":"Basics",
                              "difficulty":"EASY"
                            }
                            """
                        )
                )
                .andExpect(status().isCreated())
                .andReturn(),
            "id"
        );

        String quizId = jsonField(
            mockMvc
                .perform(
                    post("/api/teacher/quizzes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            """
                            {
                              "title":"Java Quiz",
                              "description":"Basics",
                              "classroomId":"%s",
                              "timePerQuestion":20,
                              "questionIds":["%s"]
                            }
                            """.formatted(classroomId, questionId)
                        )
                )
                .andExpect(status().isCreated())
                .andReturn(),
            "id"
        );

        MvcResult createSessionResult = mockMvc
            .perform(post("/api/teacher/quizzes/" + quizId + "/sessions").header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken))
            .andExpect(status().isCreated())
            .andReturn();
        String sessionId = jsonField(createSessionResult, "id");
        String joinCode = jsonField(createSessionResult, "joinCode");

        mockMvc
            .perform(post("/api/teacher/sessions/" + sessionId + "/start").header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("LIVE"));

        mockMvc
            .perform(
                post("/api/student/sessions/join")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"joinCode\":\"" + joinCode + "\"}")
            )
            .andExpect(status().isOk());

        mockMvc
            .perform(
                post("/api/student/sessions/" + sessionId + "/answers")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"questionId\":\"" + questionId + "\",\"selectedOption\":\"A\"}")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.correct").value(true));

        mockMvc
            .perform(get("/api/student/sessions/" + sessionId + "/result").header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.score").value(10));
    }

    private String login(String email, String password) throws Exception {
        String body = """
            {"email":"%s","password":"%s"}
            """.formatted(email, password);
        String response = mockMvc
            .perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private String jsonField(MvcResult result, String field) throws Exception {
        String content = result.getResponse().getContentAsString();
        return JsonPath.read(content, "$." + field);
    }
}
