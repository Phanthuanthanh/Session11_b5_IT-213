# Thiết kế sơ đồ luồng: Vòng đời của 1 request

```text
  [ Client ]
      │
      │ 1. POST /api/v1/banking/process (Request)
      ▼
┌──────────────┐
│  MDC Filter  │ ──► 2. Trích xuất Trace ID từ OpenTelemetry, gắn vào MDC
└──────────────┘
      │
      ▼
┌────────────────┐
│ Prompt Service │ ──► 3. Nạp System Prompt động từ Langfuse (Cache TTL / Fallback)
└────────────────┘
      │
      ▼
┌───────────────────────┐
│   Primary Cloud LLM   │ ──► 4a. Gọi Gemini 2.5 Flash qua OpenRouter
│  (Gemini-2.5-Flash)   │         (Thử lại tối đa 3 lần nếu gặp sự cố)
└───────────────────────┘
      │
      ├─[ Thành công ]──────────────────────┐
      │                                     │
      └─[ Thất bại 3 lần ]                  ▼
            │                         ┌────────────┐
            ▼                         │ Tính Cost  │ ──► 5. Tính chi phí LLM thực tế (LlmCostCalculator)
┌───────────────────────┐             └────────────┘
│    Local Ollama LLM   │                   │
│   (Qwen2.5 / Llama3)  │ ◄── Failover      ▼
└───────────────────────┘             ┌────────────┐
      │                               │  Langfuse  │ ──► 6. Đính kèm Metadata & Cost vào Trace Span
      └─[ Xử lý & trả về ]──────────► │   Trace    │
                                      └────────────┘
                                            │
                                            ▼
                                       [ Client ] ◄── 7. Trả về kết quả (BankingApiResponse)
```

## Minh chứng chạy thực tế

### Kịch bản 1: Gọi Cloud LLM thành công (Gemini-2.5-Flash)
```text
==================================================
          STARTING BANKING AI AGENT DEMO          
==================================================

>>> [SCENARIO 1] CALLING PRIMARY CLOUD LLM (GEMINI)...
--- RESULT SCENARIO 1 ---
Status: SUCCESS
Receiver: Nguyen Van B
Bank: VCB
Amount: 500000
Model Used: gemini-2.5-flash
Cost: 0.000030375000
Trace ID: 6ad0aba3a448a826ad56d4ef6be2005f
Latency: 5967ms
```

### Kịch bản 2: Kịch bản Failover sang Local Ollama (Qwen2.5)
```text
>>> [SCENARIO 2] FAILOVER TO LOCAL OLLAMA...
2026-08-25T20:46:51.666+07:00  WARN 12472 --- [ai_intergration_session08] [           main] [                                                 ] ra.demo.service.BankingAgentService      : Forcing primary Cloud LLM failure for testing failover...
2026-08-25T20:46:51.666+07:00 ERROR 12472 --- [ai_intergration_session08] [           main] [                                                 ] ra.demo.service.BankingAgentService      : Primary Cloud LLM failed after 3 retries. Initiating failover to local Ollama...
--- RESULT SCENARIO 2 ---
Status: SUCCESS
Receiver: Nguyen Van B
Bank: VCB
Amount: 500000
Model Used: qwen2.5
Cost: 0
Trace ID: dbd8b0e84407e9b77c1f12b45a94340d
Latency: 170ms
==================================================
             DEMO FINISHED SUCCESSFULLY           
==================================================
```
