package ra.demo;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.Tracer;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.messages.AssistantMessage;
import ra.demo.dto.BankingApiResponse;
import ra.demo.dto.BankingTransferRequest;
import ra.demo.service.BankingAgentService;
import ra.demo.service.PromptRegistryService;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;

class BankingAgentServiceTest {

    @Test
    void testBankingAgentProcess_Success() {
        ChatClient chatClientMock = Mockito.mock(ChatClient.class, Mockito.RETURNS_DEEP_STUBS);
        PromptRegistryService promptRegistryMock = Mockito.mock(PromptRegistryService.class);
        Tracer tracerMock = Mockito.mock(Tracer.class);
        SpanBuilder spanBuilderMock = Mockito.mock(SpanBuilder.class);
        Span spanMock = Mockito.mock(Span.class);
        SpanContext spanContextMock = Mockito.mock(SpanContext.class);

        Mockito.when(promptRegistryMock.getPrompt(anyString(), Mockito.anyMap(), anyString()))
                .thenReturn("System prompt template");

        Mockito.when(tracerMock.spanBuilder(anyString())).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.setAttribute(anyString(), anyString())).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.setAttribute(anyString(), anyLong())).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.setAttribute(anyString(), anyDouble())).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.startSpan()).thenReturn(spanMock);
        Mockito.when(spanMock.getSpanContext()).thenReturn(spanContextMock);
        Mockito.when(spanContextMock.getTraceId()).thenReturn("mock-trace-id-success-123");

        ChatResponse mockResponse = Mockito.mock(ChatResponse.class);
        Generation mockGeneration = Mockito.mock(Generation.class);
        AssistantMessage mockAssistantMessage = Mockito.mock(AssistantMessage.class);
        ChatResponseMetadata mockMetadata = Mockito.mock(ChatResponseMetadata.class);
        Usage mockUsage = Mockito.mock(Usage.class);

        Mockito.when(mockAssistantMessage.getText()).thenReturn("{\n" +
                "  \"sender\": \"USR_999\",\n" +
                "  \"receiver\": \"Nguyen Van B\",\n" +
                "  \"bankCode\": \"VCB\",\n" +
                "  \"amount\": 500000,\n" +
                "  \"description\": \"tra tien an\",\n" +
                "  \"status\": \"SUCCESS\"\n" +
                "}");
        Mockito.when(mockGeneration.getOutput()).thenReturn(mockAssistantMessage);
        Mockito.when(mockUsage.getPromptTokens()).thenReturn(15000);
        Mockito.when(mockUsage.getCompletionTokens()).thenReturn(1200);
        Mockito.when(mockMetadata.getUsage()).thenReturn(mockUsage);
        Mockito.when(mockResponse.getResult()).thenReturn(mockGeneration);
        Mockito.when(mockResponse.getMetadata()).thenReturn(mockMetadata);

        Mockito.when(chatClientMock.prompt().system(anyString()).user(anyString()).call().chatResponse())
                .thenReturn(mockResponse);

        BankingAgentService service = new BankingAgentService(chatClientMock, promptRegistryMock, tracerMock);

        BankingTransferRequest request = BankingTransferRequest.builder()
                .message("Chuyển 500000 VND cho Nguyen Van B tai Vietcombank noi dung tra tien an")
                .userId("USR_999")
                .department("FINANCE")
                .build();

        System.out.println("--- RUNNING SCENARIO 1: CLOUD LLM SUCCESS ---");
        BankingApiResponse response = service.processTransfer(request);
        System.out.println("Response traceId: " + response.getTraceId());
        System.out.println("Response modelUsed: " + response.getModelUsed());
        System.out.println("Response cost: " + response.getCost());
        System.out.println("Response details status: " + response.getData().getStatus());

        assertNotNull(response);
        assertEquals("gemini-2.5-flash", response.getModelUsed());
        assertEquals("SUCCESS", response.getData().getStatus());
    }

    @Test
    void testBankingAgentProcess_Failover() throws Exception {
        com.sun.net.httpserver.HttpServer server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress(11434), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            String responseStr = "{\n" +
                    "  \"choices\": [\n" +
                    "    {\n" +
                    "      \"message\": {\n" +
                    "        \"role\": \"assistant\",\n" +
                    "        \"content\": \"{\\\"sender\\\":\\\"USR_999\\\",\\\"receiver\\\":\\\"Nguyen Van B\\\",\\\"bankCode\\\":\\\"VCB\\\",\\\"amount\\\":500000,\\\"description\\\":\\\"tra tien an\\\",\\\"status\\\":\\\"SUCCESS\\\"}\"\n" +
                    "      }\n" +
                    "    }\n" +
                    "  ],\n" +
                    "  \"usage\": {\n" +
                    "    \"prompt_tokens\": 120,\n" +
                    "    \"completion_tokens\": 60\n" +
                    "  }\n" +
                    "}";
            byte[] bytes = responseStr.getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();

        try {
            ChatClient chatClientMock = Mockito.mock(ChatClient.class, Mockito.RETURNS_DEEP_STUBS);
            PromptRegistryService promptRegistryMock = Mockito.mock(PromptRegistryService.class);
            Tracer tracerMock = Mockito.mock(Tracer.class);
            SpanBuilder spanBuilderMock = Mockito.mock(SpanBuilder.class);
            Span spanMock = Mockito.mock(Span.class);
            SpanContext spanContextMock = Mockito.mock(SpanContext.class);

            Mockito.when(promptRegistryMock.getPrompt(anyString(), Mockito.anyMap(), anyString()))
                    .thenReturn("System prompt template");

            Mockito.when(tracerMock.spanBuilder(anyString())).thenReturn(spanBuilderMock);
            Mockito.when(spanBuilderMock.setAttribute(anyString(), anyString())).thenReturn(spanBuilderMock);
            Mockito.when(spanBuilderMock.setAttribute(anyString(), anyLong())).thenReturn(spanBuilderMock);
            Mockito.when(spanBuilderMock.setAttribute(anyString(), anyDouble())).thenReturn(spanBuilderMock);
            Mockito.when(spanBuilderMock.startSpan()).thenReturn(spanMock);
            Mockito.when(spanMock.getSpanContext()).thenReturn(spanContextMock);
            Mockito.when(spanContextMock.getTraceId()).thenReturn("mock-trace-id-failover-456");

            Mockito.when(chatClientMock.prompt().system(anyString()).user(anyString()).call().chatResponse())
                    .thenThrow(new RuntimeException("Cloud LLM rate limit or timeout simulation"));

            BankingAgentService service = new BankingAgentService(chatClientMock, promptRegistryMock, tracerMock);

            BankingTransferRequest request = BankingTransferRequest.builder()
                    .message("Chuyển 500000 VND cho Nguyen Van B tai Vietcombank noi dung tra tien an")
                    .userId("USR_999")
                    .department("FINANCE")
                    .build();

            System.out.println("--- RUNNING SCENARIO 2: FAILOVER TO LOCAL OLLAMA ---");
            BankingApiResponse response = service.processTransfer(request);
            System.out.println("Response traceId: " + response.getTraceId());
            System.out.println("Response modelUsed: " + response.getModelUsed());
            System.out.println("Response cost: " + response.getCost());
            System.out.println("Response details status: " + response.getData().getStatus());

            assertNotNull(response);
            assertEquals("qwen2.5", response.getModelUsed());
            assertEquals("SUCCESS", response.getData().getStatus());
        } finally {
            server.stop(0);
        }
    }
}
