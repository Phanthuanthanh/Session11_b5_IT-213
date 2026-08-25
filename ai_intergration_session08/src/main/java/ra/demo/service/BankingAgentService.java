package ra.demo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ra.demo.dto.BankingApiResponse;
import ra.demo.dto.BankingTransferRequest;
import ra.demo.dto.TransactionDetails;
import ra.demo.model.TraceMetadata;
import ra.demo.util.LlmCostCalculator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class BankingAgentService {

    private final ChatClient chatClient;
    private final PromptRegistryService promptRegistryService;
    private final Tracer tracer;

    public BankingAgentService(ChatClient.Builder chatClientBuilder, PromptRegistryService promptRegistryService, Tracer tracer) {
        this.chatClient = chatClientBuilder.build();
        this.promptRegistryService = promptRegistryService;
        this.tracer = tracer;
    }

    private static final String DEFAULT_SYSTEM_PROMPT =
            "You are a Banking AI Agent. Your task is to extract bank transfer details from the user's natural language message and return a JSON object. " +
            "The output must strictly be a JSON object with the following fields:\n" +
            "{\n" +
            "  \"sender\": \"{{userId}}\",\n" +
            "  \"receiver\": \"Extract receiver name\",\n" +
            "  \"bankCode\": \"Extract bank code (e.g. VCB, BIDV, TCB, ACB, MB, etc.)\",\n" +
            "  \"amount\": Extract amount as number (VND),\n" +
            "  \"description\": \"Extract description\",\n" +
            "  \"status\": \"SUCCESS\"\n" +
            "}\n" +
            "If you cannot extract the receiver, bankCode, or amount, set status to \"FAILED\". Respond ONLY with the raw JSON object, do not wrap it in markdown code blocks.";

    public BankingApiResponse processTransfer(BankingTransferRequest request) {
        long startTime = System.currentTimeMillis();
        String traceId = "";

        Span span = tracer.spanBuilder("banking-agent-process")
                .setAttribute("langfuse.trace.name", "banking-agent-process")
                .setAttribute("user.id", request.getUserId())
                .setAttribute("session.id", request.getUserId() + "-" + System.currentTimeMillis())
                .startSpan();

        traceId = span.getSpanContext().getTraceId();

        int maxRetries = 3;
        TransactionDetails details = null;
        String responseText = "";
        String modelUsed = "gemini-2.5-flash";
        long inputTokens = 0;
        long outputTokens = 0;
        BigDecimal cost = BigDecimal.ZERO;

        Map<String, Object> promptVars = Map.of("userId", request.getUserId());
        String systemPrompt = promptRegistryService.getPrompt("banking-agent-prompt", promptVars, DEFAULT_SYSTEM_PROMPT);

        span.setAttribute("input.value", request.getMessage());

        boolean forceFailover = request.getMessage().contains("FORCE_FAILOVER");

        if (forceFailover) {
            log.warn("Forcing primary Cloud LLM failure for testing failover...");
        } else {
            for (int attempt = 1; attempt <= maxRetries; attempt++) {
                try {
                    ChatResponse response = chatClient.prompt()
                            .system(systemPrompt)
                            .user(request.getMessage())
                            .call()
                            .chatResponse();

                    responseText = response.getResult().getOutput().getText();
                    var usage = response.getMetadata().getUsage();
                    if (usage != null) {
                        inputTokens = usage.getPromptTokens() != null ? usage.getPromptTokens() : 0;
                        outputTokens = usage.getCompletionTokens() != null ? usage.getCompletionTokens() : 0;
                    }

                    details = parseTransactionDetails(responseText, request.getUserId());
                    break;
                } catch (Exception e) {
                    log.warn("Attempt {} failed to call primary Cloud LLM: {}", attempt, e.getMessage());
                    if (attempt < maxRetries) {
                        try {
                            Thread.sleep(1000);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            }
        }

        if (details == null) {
            log.error("Primary Cloud LLM failed after {} retries. Initiating failover to local Ollama...", maxRetries);
            modelUsed = "qwen2.5";
            try {
                OllamaResponse ollamaResponse = callLocalOllama(systemPrompt, request.getMessage(), "qwen2.5");
                responseText = ollamaResponse.getContent();
                inputTokens = ollamaResponse.getPromptTokens();
                outputTokens = ollamaResponse.getCompletionTokens();
                details = parseTransactionDetails(responseText, request.getUserId());
            } catch (Exception ollamaEx) {
                log.error("Local Ollama failover failed: {}", ollamaEx.getMessage());
                details = TransactionDetails.builder()
                        .sender(request.getUserId())
                        .receiver("")
                        .bankCode("")
                        .amount(0L)
                        .description("Giao dịch thất bại do sự cố hệ thống AI")
                        .status("FAILED")
                        .build();
                responseText = "Failed to process via AI agent: " + ollamaEx.getMessage();
            }
        }

        try {
            cost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, modelUsed);
        } catch (Exception costEx) {
            log.warn("Failed to calculate cost: {}", costEx.getMessage());
        }

        long latencyMs = System.currentTimeMillis() - startTime;

        try {
            span.setAttribute("output.value", responseText);
            span.setAttribute("ai.model", modelUsed);
            span.setAttribute("ai.tokens.input", inputTokens);
            span.setAttribute("ai.tokens.output", outputTokens);
            span.setAttribute("ai.cost", cost.doubleValue());

            TraceMetadata traceMetadata = new TraceMetadata(
                    request.getDepartment(),
                    "production",
                    request.getUserId(),
                    request.getUserId() + "-" + startTime,
                    modelUsed,
                    cost
            );
            span.setAttribute("metadata", traceMetadata.toJson());
            span.setAttribute("langfuse.metadata.department", request.getDepartment());
            span.setAttribute("langfuse.metadata.userId", request.getUserId());
            span.setAttribute("langfuse.metadata.model", modelUsed);
            span.setAttribute("langfuse.metadata.estimatedCost", cost.doubleValue());
            span.setStatus(StatusCode.OK);
        } catch (Exception traceEx) {
            log.warn("Failed to set trace attributes: {}", traceEx.getMessage());
        } finally {
            span.end();
        }

        return BankingApiResponse.builder()
                .data(details)
                .traceId(traceId)
                .latencyMs(latencyMs)
                .cost(cost)
                .modelUsed(modelUsed)
                .build();
    }

    private TransactionDetails parseTransactionDetails(String text, String defaultSender) {
        if (text == null) {
            throw new IllegalArgumentException("Response text is null");
        }
        String cleaned = text.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        cleaned = cleaned.trim();

        try {
            ObjectMapper mapper = new ObjectMapper();
            TransactionDetails details = mapper.readValue(cleaned, TransactionDetails.class);
            if (details.getSender() == null || details.getSender().isEmpty()) {
                details.setSender(defaultSender);
            }
            return details;
        } catch (Exception e) {
            log.error("Failed to parse TransactionDetails JSON: {}. Text was: {}", e.getMessage(), text);
            throw new RuntimeException("Failed to parse TransactionDetails from AI response", e);
        }
    }

    private OllamaResponse callLocalOllama(String systemPrompt, String userMessage, String modelName) {
        RestTemplate restTemplate = new RestTemplate();
        String url = "http://localhost:11434/v1/chat/completions";

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", modelName);
        requestBody.put("temperature", 0.1);
        requestBody.put("stream", false);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userMessage));
        requestBody.put("messages", messages);

        try {
            var response = restTemplate.postForObject(url, requestBody, Map.class);
            if (response != null && response.containsKey("choices")) {
                List<?> choices = (List<?>) response.get("choices");
                if (!choices.isEmpty()) {
                    Map<?, ?> choice = (Map<?, ?>) choices.get(0);
                    Map<?, ?> message = (Map<?, ?>) choice.get("message");
                    String content = (String) message.get("content");

                    long promptTokens = 0;
                    long completionTokens = 0;
                    if (response.containsKey("usage")) {
                        Map<?, ?> usage = (Map<?, ?>) response.get("usage");
                        promptTokens = ((Number) usage.get("prompt_tokens")).longValue();
                        completionTokens = ((Number) usage.get("completion_tokens")).longValue();
                    }
                    return new OllamaResponse(content, promptTokens, completionTokens);
                }
            }
        } catch (Exception e) {
            log.error("Failed to query Ollama at /v1/chat/completions, trying fallback model 'llama3'...", e);
            if (!modelName.equals("llama3")) {
                return callLocalOllama(systemPrompt, userMessage, "llama3");
            }
            throw new RuntimeException("All local Ollama models failed", e);
        }
        throw new RuntimeException("Empty response from local Ollama");
    }

    @Data
    @AllArgsConstructor
    private static class OllamaResponse {
        private String content;
        private long promptTokens;
        private long completionTokens;
    }
}
