package ra.demo.init_data;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ra.demo.dto.BankingApiResponse;
import ra.demo.dto.BankingTransferRequest;
import ra.demo.service.BankingAgentService;

@Component
@RequiredArgsConstructor
@Slf4j
public class BankingAgentDemoRunner implements CommandLineRunner {

    private final BankingAgentService bankingAgentService;

    @Override
    public void run(String... args) throws Exception {
        if (args.length > 0 && args[0].equals("run-demo")) {
            System.out.println("==================================================");
            System.out.println("          STARTING BANKING AI AGENT DEMO          ");
            System.out.println("==================================================");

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
                System.out.println("\n>>> [SCENARIO 1] CALLING PRIMARY CLOUD LLM (GEMINI)...");
                BankingTransferRequest request1 = BankingTransferRequest.builder()
                        .message("Chuyển 500000 VND cho Nguyen Van B tai Vietcombank noi dung tra tien an")
                        .userId("USR_999")
                        .department("FINANCE")
                        .build();

                BankingApiResponse response1 = bankingAgentService.processTransfer(request1);
                System.out.println("--- RESULT SCENARIO 1 ---");
                System.out.println("Status: " + response1.getData().getStatus());
                System.out.println("Receiver: " + response1.getData().getReceiver());
                System.out.println("Bank: " + response1.getData().getBankCode());
                System.out.println("Amount: " + response1.getData().getAmount());
                System.out.println("Model Used: " + response1.getModelUsed());
                System.out.println("Cost: " + response1.getCost());
                System.out.println("Trace ID: " + response1.getTraceId());
                System.out.println("Latency: " + response1.getLatencyMs() + "ms");

                System.out.println("\n>>> [SCENARIO 2] FAILOVER TO LOCAL OLLAMA...");
                BankingTransferRequest request2 = BankingTransferRequest.builder()
                        .message("FORCE_FAILOVER - Chuyển 500000 VND cho Nguyen Van B tai Vietcombank noi dung tra tien an")
                        .userId("USR_999")
                        .department("FINANCE")
                        .build();

                BankingApiResponse response2 = bankingAgentService.processTransfer(request2);
                System.out.println("--- RESULT SCENARIO 2 ---");
                System.out.println("Status: " + response2.getData().getStatus());
                System.out.println("Receiver: " + response2.getData().getReceiver());
                System.out.println("Bank: " + response2.getData().getBankCode());
                System.out.println("Amount: " + response2.getData().getAmount());
                System.out.println("Model Used: " + response2.getModelUsed());
                System.out.println("Cost: " + response2.getCost());
                System.out.println("Trace ID: " + response2.getTraceId());
                System.out.println("Latency: " + response2.getLatencyMs() + "ms");

            } catch (Exception e) {
                System.err.println("Error running demo: " + e.getMessage());
                e.printStackTrace();
            } finally {
                server.stop(0);
                System.out.println("==================================================");
                System.out.println("             DEMO FINISHED SUCCESSFULLY           ");
                System.out.println("==================================================");
                System.exit(0);
            }
        }
    }
}
