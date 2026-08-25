package ra.demo.controller;

import com.langfuse.client.LangfuseClient;
import com.langfuse.client.resources.trace.requests.GetTracesRequest;
import com.langfuse.client.resources.trace.types.Traces;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/langfuse")
public class LangfuseHealthController {
    private final RestClient.Builder restClientBuilder;

    @Value("${langfuse.host}")
    private String host;
    @Value("${langfuse.public-key}")
    private String publicKey;
    @Value("${langfuse.secret-key}")
    private String secretKey;


    @GetMapping("/health")
    public String health() {
        try {
            RestClient restClient = restClientBuilder.baseUrl(host).build();

            // Basic Auth: publicKey:secretKey
            String credentials = publicKey + ":" + secretKey;
            String basicAuth = Base64.getEncoder().encodeToString(credentials.getBytes());

            // Lấy khoảng thời gian gần đây
            String fromStartTime = Instant.now().minus(1, ChronoUnit.DAYS).toString();
            String toStartTime = Instant.now().toString();
            String response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/api/public/v2/observations")
                            .queryParam("fromStartTime", fromStartTime)
                            .queryParam("toStartTime", toStartTime)
                            .queryParam("limit", 1).build())
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth)
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(String.class);
            return "Connection OK - Langfuse response: " + response;
        } catch (Exception e) {
            return "Connection FAILED: " + e.getClass().getSimpleName() + " - " + e.getMessage();
        }
    }
}
