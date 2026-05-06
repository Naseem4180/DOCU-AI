package com.docuai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class OpenAiService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.api.base-url}")
    private String baseUrl;

    @Value("${openai.model.chat}")
    private String chatModel;

    @Value("${openai.model.whisper}")
    private String whisperModel;

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAiService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(300, TimeUnit.SECONDS)
                .writeTimeout(300, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Send a chat completion request to OpenAI.
     */
    public ChatCompletionResult chatCompletion(List<Map<String, String>> messages, String systemPrompt) {
        validateApiKey();

        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("model", chatModel);
            requestBody.put("max_tokens", 2000);
            requestBody.put("temperature", 0.7);

            ArrayNode messagesArray = objectMapper.createArrayNode();

            // Add system message
            ObjectNode systemMsg = objectMapper.createObjectNode();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
            messagesArray.add(systemMsg);

            // Add conversation messages
            for (Map<String, String> msg : messages) {
                ObjectNode msgNode = objectMapper.createObjectNode();
                msgNode.put("role", msg.get("role"));
                msgNode.put("content", msg.get("content"));
                messagesArray.add(msgNode);
            }
            requestBody.set("messages", messagesArray);

            Request request = new Request.Builder()
                    .url(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .post(RequestBody.create(
                            objectMapper.writeValueAsString(requestBody),
                            MediaType.get("application/json")))
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                    log.error("OpenAI API error: {} - {}", response.code(), errorBody);
                    throw new RuntimeException("OpenAI API error: " + response.code() + ": " + errorBody);
                }
                JsonNode jsonResponse = objectMapper.readTree(response.body().string());
                String content = jsonResponse
                        .path("choices").get(0)
                        .path("message").path("content").asText();
                int tokensUsed = jsonResponse.path("usage").path("total_tokens").asInt();
                return new ChatCompletionResult(content, tokensUsed);
            }
        } catch (IOException e) {
            log.error("Error calling OpenAI chat completion: {}", e.getMessage());
            throw new RuntimeException("Failed to get AI response", e);
        }
    }

    /**
     * Transcribe an audio/video file using Whisper API.
     */
    public TranscriptionResult transcribeAudio(File audioFile, String language) {
        try {
            RequestBody fileBody = RequestBody.create(audioFile, MediaType.parse("audio/*"));
            MultipartBody.Builder multipartBuilder = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", audioFile.getName(), fileBody)
                    .addFormDataPart("model", whisperModel)
                    .addFormDataPart("response_format", "verbose_json")
                    .addFormDataPart("timestamp_granularities[]", "segment");

            if (language != null && !language.isBlank()) {
                multipartBuilder.addFormDataPart("language", language);
            }

            validateApiKey();

            Request request = new Request.Builder()
                    .url(baseUrl + "/audio/transcriptions")
                    .header("Authorization", "Bearer " + apiKey)
                    .post(multipartBuilder.build())
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "Unknown";
                    log.error("Whisper API error: {} - {}", response.code(), errorBody);
                    throw new RuntimeException("Whisper API error: " + response.code() + ": " + errorBody);
                }
                JsonNode jsonResponse = objectMapper.readTree(response.body().string());
                return parseTranscriptionResponse(jsonResponse);
            }
        } catch (IOException e) {
            log.error("Error transcribing audio: {}", e.getMessage());
            throw new RuntimeException("Failed to transcribe audio", e);
        }
    }

    /**
     * Generate a summary of the provided text.
     */
    public String summarizeText(String text, String documentType) {
        String systemPrompt = """
                You are an expert document summarizer. Create a comprehensive, well-structured summary.
                For %s documents, focus on key topics, main arguments, and important details.
                Be concise but thorough. Format with clear sections if appropriate.
                """.formatted(documentType);

        String userPrompt = "Please summarize the following content:\n\n" + text;

        List<Map<String, String>> messages = List.of(
                Map.of("role", "user", "content", userPrompt)
        );
        return chatCompletion(messages, systemPrompt).content();
    }

    private void validateApiKey() {
        if (apiKey == null || apiKey.isBlank() || apiKey.contains("YOUR_API_KEY")) {
            String message = "OpenAI API key is not configured or is invalid. " +
                    "Please set the 'openai.api.key' property with a valid key.";
            log.error(message);
            throw new IllegalStateException(message);
        }
    }

    private TranscriptionResult parseTranscriptionResponse(JsonNode json) {
        String fullText = json.path("text").asText();
        double duration = json.path("duration").asDouble(0.0);

        List<SegmentInfo> segments = new java.util.ArrayList<>();
        JsonNode segmentsNode = json.path("segments");
        if (segmentsNode.isArray()) {
            for (JsonNode seg : segmentsNode) {
                segments.add(new SegmentInfo(
                        seg.path("text").asText().trim(),
                        seg.path("start").asDouble(),
                        seg.path("end").asDouble(),
                        seg.path("avg_logprob").asDouble(0.0)
                ));
            }
        }
        return new TranscriptionResult(fullText, duration, segments);
    }

    // Result records
    public record ChatCompletionResult(String content, int tokensUsed) {}

    public record TranscriptionResult(String fullText, double duration, List<SegmentInfo> segments) {}

    public record SegmentInfo(String text, double startTime, double endTime, double confidence) {}
}
