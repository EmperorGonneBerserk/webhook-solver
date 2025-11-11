package com.example.webhooksolver;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class WebhookService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.generate-webhook-url}")
    private String generateWebhookUrl;

    @Value("${app.request.name}")
    private String name;

    @Value("${app.request.regNo}")
    private String regNo;

    @Value("${app.request.email}")
    private String email;

    @Value("${app.default-test-webhook}")
    private String defaultTestWebhook;

    public WebhookService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void executeFlow() {
        try {
            System.out.println("Starting webhook generation flow...");

            Map<String, String> requestBody = Map.of(
                "name", name,
                "regNo", regNo,
                "email", email
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, String>> request = new HttpEntity<>(requestBody, headers);

            System.out.println("POST -> " + generateWebhookUrl);
            ResponseEntity<String> response = restTemplate.postForEntity(generateWebhookUrl, request, String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                System.err.println("Failed to generate webhook. Status: " + response.getStatusCodeValue());
                return;
            }

            String body = response.getBody();
            System.out.println("generateWebhook response: " + body);

            GenerateWebhookResponse gwResp = objectMapper.readValue(body, GenerateWebhookResponse.class);

            String webhook = gwResp.getWebhook();
            String accessToken = gwResp.getAccessToken();

            if (webhook == null || webhook.isBlank()) {
                System.err.println("No webhook returned; using default test webhook from config.");
                webhook = defaultTestWebhook;
            }

            if (accessToken == null || accessToken.isBlank()) {
                System.err.println("No accessToken returned.");
            }

            int lastTwo = parseLastTwoDigits(regNo);
            boolean isOdd = (lastTwo % 2) == 1;
            System.out.println("regNo last two digits: " + lastTwo + " -> " + (isOdd ? "ODD (Question 1)" : "EVEN (Question 2)"));

            // ======= << REPLACE THESE STRINGS WITH THE ACTUAL FINAL SQL QUERIES >> =======
            String finalQueryForQ1 = "SELECT p.AMOUNT AS SALARY, " +
                         "CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME, " +
                         "TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE, " +
                         "d.DEPARTMENT_NAME " +
                         "FROM PAYMENTS p " +
                         "JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID " +
                         "JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID " +
                         "WHERE DAY(p.PAYMENT_TIME) <> 1 " +
                         "ORDER BY p.AMOUNT DESC LIMIT 1;";
            // =================================================================================

            String finalQuery =finalQueryForQ1;

            if (finalQuery == null || finalQuery.startsWith("-- TODO")) {
                System.out.println("WARNING: finalQuery is a placeholder. Replace with actual SQL before submitting.");
            }

            HttpHeaders postHeaders = new HttpHeaders();
            postHeaders.setContentType(MediaType.APPLICATION_JSON);
            if (accessToken != null && !accessToken.isBlank()) {
                // The instructions said "Authorization : <accessToken>"
                // If the receiving server expects "Bearer <token>" change accordingly.
                postHeaders.set("Authorization", accessToken);
            }

            Map<String, String> answerBody = Map.of("finalQuery", finalQuery);

            HttpEntity<Map<String, String>> answerRequest = new HttpEntity<>(answerBody, postHeaders);

            System.out.println("Posting final query to webhook: " + webhook);
            ResponseEntity<String> answerResp = restTemplate.postForEntity(webhook, answerRequest, String.class);

            System.out.println("Submission status: " + answerResp.getStatusCode());
            System.out.println("Submission body: " + answerResp.getBody());

            System.out.println("Flow completed.");

        } catch (Exception ex) {
            System.err.println("Error during flow: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private int parseLastTwoDigits(String regNo) {
        if (regNo == null) return 0;
        String digits = regNo.replaceAll("\\D", "");
        if (digits.length() == 0) return 0;
        if (digits.length() == 1) return Integer.parseInt(digits);
        String lastTwo = digits.substring(digits.length() - 2);
        try {
            return Integer.parseInt(lastTwo);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GenerateWebhookResponse {
        private String webhook;
        private String accessToken;

        public GenerateWebhookResponse() {}

        public String getWebhook() { return webhook; }
        public void setWebhook(String webhook) { this.webhook = webhook; }

        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    }
}
