package ra.demo.service;

import com.langfuse.client.LangfuseClient;
import com.langfuse.client.resources.prompts.requests.GetPromptRequest;
import com.langfuse.client.resources.prompts.types.Prompt;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class PromptRegistryService {

    private final LangfuseClient langfuseClient;

    private static final long CACHE_TTL_MS = 60000;
    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    private static class CacheEntry {
        private final String content;
        private final long expiryTime;

        public CacheEntry(String content, long ttlMillis) {
            this.content = content;
            this.expiryTime = System.currentTimeMillis() + ttlMillis;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }

        public String getContent() {
            return content;
        }
    }

    public String getPrompt(String promptName, Map<String, Object> variables, String defaultFallback) {
        String template = getTemplate(promptName, defaultFallback);
        return compileVariables(template, variables);
    }

    private String getTemplate(String promptName, String defaultFallback) {
        CacheEntry cached = cache.get(promptName);
        if (cached != null && !cached.isExpired()) {
            return cached.getContent();
        }

        try {
            GetPromptRequest request = GetPromptRequest.builder()
                    .label("production")
                    .build();

            Prompt prompt = langfuseClient.prompts().get(promptName, request);
            String template = "";
            if (prompt.getText().isPresent()) {
                template = prompt.getText().get().getPrompt();
            } else if (prompt.getChat().isPresent()) {
                template = prompt.getChat().get().toString();
            } else {
                throw new IllegalStateException("Invalid prompt format");
            }

            cache.put(promptName, new CacheEntry(template, CACHE_TTL_MS));
            return template;
        } catch (Exception e) {
            return defaultFallback;
        }
    }

    private String compileVariables(String template, Map<String, Object> variables) {
        if (template == null) return "";
        if (variables == null || variables.isEmpty()) return template;

        String result = template;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            String valueStr = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, valueStr);
        }
        return result;
    }
}
