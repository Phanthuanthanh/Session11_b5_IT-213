package ra.demo.config;

import com.langfuse.client.LangfuseClient;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Configuration
public class LangfuseConfig {
    @Value("${langfuse.host}")
    private String host;
    @Value("${langfuse.public-key}")
    private String publicKey;
    @Value("${langfuse.secret-key}")
    private String secretKey;
    @Value("${otel.exporter.otlp.endpoint}")
    private String otelEndpoint;
    @Value("${spring.application.name}")
    private String serviceName;

    @Bean
    public LangfuseClient langfuseClient() {
        return LangfuseClient.builder()
                .url(host)
                .credentials(publicKey, secretKey)
                .build();
    }

    @Bean
    public OpenTelemetry openTelemetry() {

        String auth = publicKey + ":" + secretKey;

        String basicAuth = Base64.getEncoder()
                .encodeToString(auth.getBytes(StandardCharsets.UTF_8));

        OtlpHttpSpanExporter exporter =
                OtlpHttpSpanExporter.builder()
                        .setEndpoint(
                                otelEndpoint + "/v1/traces"
                        )
                        .addHeader(
                                "Authorization",
                                "Basic " + basicAuth
                        )
                        .addHeader(
                                "x-langfuse-ingestion-version",
                                "4"
                        )
                        .build();

        SdkTracerProvider tracerProvider =
                SdkTracerProvider.builder()
                        .setResource(
                                io.opentelemetry.sdk.resources.Resource
                                        .getDefault()
                                        .toBuilder()
                                        .put(
                                                "service.name",
                                                serviceName
                                        )
                                        .build()
                        )
                        .addSpanProcessor(
                                BatchSpanProcessor.builder(exporter)
                                        .build()
                        )
                        .build();

        return OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .build();
    }

    @Bean
    public Tracer langfuseTracer(OpenTelemetry openTelemetry) {

        return openTelemetry
                .getTracer(
                        "ra.demo",
                        "1.0.0"
                );
    }
}
