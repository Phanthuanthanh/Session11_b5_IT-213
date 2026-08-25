package ra.demo.service;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import org.springframework.stereotype.Service;

@Service
public class LangfuseTracingService {

    private final Tracer tracer;

    public LangfuseTracingService(Tracer tracer) {
        this.tracer = tracer;
    }

    public ChatTraceResult chat(
            String message,
            String userId,
            String sessionId
    ) {

        Span span = tracer
                .spanBuilder("chat")
                .setAttribute("langfuse.trace.name", "chat-request")
                .setAttribute("user.id", userId)
                .setAttribute("session.id", sessionId)
                .startSpan();

        try {

            span.setAttribute(
                    "input.value",
                    message
            );

            // ==========================================
            // Giả lập gọi AI
            // ==========================================

            String answer =
                    "Spring Boot là framework giúp xây dựng "
                            + "ứng dụng Java nhanh chóng.";

            span.setAttribute(
                    "output.value",
                    answer
            );

            span.setAttribute(
                    "ai.model",
                    "demo-model"
            );

            span.setAttribute(
                    "application.name",
                    "ai-integration-service"
            );

            span.setStatus(StatusCode.OK);

            return new ChatTraceResult(
                    answer,
                    span.getSpanContext().getTraceId()
            );

        } catch (Exception e) {

            span.recordException(e);
            span.setStatus(
                    StatusCode.ERROR,
                    e.getMessage()
            );

            throw e;

        } finally {

            span.end();
        }
    }

    public record ChatTraceResult(
            String answer,
            String traceId
    ) {
    }
}
