package com.email.writer.Service;

import com.email.writer.Model.EmailRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@Service
public class EmailGeneratorService {
    private final WebClient webClient;
    @Value("${gemini.api.url}")
    private String API_URL;
    @Value("${gemini.api.key}")
    private String API_KEY;

    public EmailGeneratorService(WebClient.Builder webClient) {
        this.webClient = webClient.build();
    }

    public String  generateEmailReply(EmailRequest emailRequest) {

        // Build the prompt

        String prompt = buildPrompt(emailRequest);
        // Craft the request

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                                }
                        )
                }
        );

        // Request the api and get response
        String response = webClient.post()
                .uri(API_URL)
                .header("Content-Type", "application/json")
                .header("X-goog-api-key", API_KEY)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();


        // Return the response


        return extractResponse(response);
    }

    private String extractResponse(String response) {
        try{
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode root = objectMapper.readTree(response);
            return root.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();
        }catch (Exception e){
            return "Error while processing Request :" + e.getMessage();
        }
    }

    public String buildPrompt(EmailRequest emailRequest){
        StringBuilder prompt = new StringBuilder();
        prompt.append("Generate a formal email reply for the following email \n");
        if(emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()){
            prompt.append("Use a ").append(emailRequest.getTone()).append(" tone for the reply");
        }
        prompt.append("skip subject line and give just one reply content ");
        prompt.append("\n the original email :\n").append(emailRequest.getContent());


        return prompt.toString();

    }
}
