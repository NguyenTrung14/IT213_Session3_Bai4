package com.example.demo.it213_session3_bai4.candidate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.ai.model.chat=none")
class CandidateETLServiceIntegrationTest {

    private static final String VALID_JSON = """
            {
              "fullName": "Nguyen Van An",
              "phone": "0901234567",
              "email": "AN.NGUYEN@example.com",
              "skills": ["Java", "Spring Boot", "SQL", "Java"],
              "yearsExperience": 3
            }
            """;

    @Autowired
    private CandidateETLService service;

    @Autowired
    private CandidateRepository repository;

    @Autowired
    private CapturingChatModel chatModel;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
        chatModel.answerWith(VALID_JSON);
    }

    @Test
    void extractsValidatesAndLoadsCandidate() {
        String resume = """
                NGUYEN VAN AN
                Email: AN.NGUYEN@example.com | Phone: 0901234567
                Java developer with 3 years of professional experience.
                Skills: Java, Spring Boot, SQL.
                """;

        Candidate saved = service.processResume(resume);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getFullName()).isEqualTo("Nguyen Van An");
        assertThat(saved.getEmail()).isEqualTo("an.nguyen@example.com");
        assertThat(saved.getSkills()).containsExactly("Java", "Spring Boot", "SQL");
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidEmailWithoutWritingToDatabase() {
        chatModel.answerWith(VALID_JSON.replace("AN.NGUYEN@example.com", "not-an-email"));

        assertThatThrownBy(() -> service.processResume("CV with malformed email"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Candidate email has an invalid format");
        assertThat(repository.count()).isZero();
    }

    @Test
    void rejectsNegativeExperienceWithoutWritingToDatabase() {
        chatModel.answerWith(VALID_JSON.replace("\"yearsExperience\": 3", "\"yearsExperience\": -1"));

        assertThatThrownBy(() -> service.processResume("CV with invalid experience"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Years of experience must be greater than or equal to 0");
        assertThat(repository.count()).isZero();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class LlmTestConfiguration {

        @Bean
        CapturingChatModel chatModel() {
            return new CapturingChatModel();
        }
    }

    static final class CapturingChatModel implements ChatModel {

        private String json = VALID_JSON;

        void answerWith(String json) {
            this.json = json;
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            System.out.println("--- CHATMODEL TRANSCRIPT START ---");
            System.out.println("[SYSTEM]\n" + prompt.getSystemMessage().getText());
            System.out.println("[USER]\n" + prompt.getUserMessage().getText());
            System.out.println("[ASSISTANT/JSON]\n" + json);
            System.out.println("--- CHATMODEL TRANSCRIPT END ---");

            return new ChatResponse(List.of(
                    new Generation(new AssistantMessage(json))));
        }
    }
}
