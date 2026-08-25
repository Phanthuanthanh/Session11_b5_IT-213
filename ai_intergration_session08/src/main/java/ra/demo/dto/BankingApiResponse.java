package ra.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankingApiResponse {
    private TransactionDetails data;
    private String traceId;
    private Long latencyMs;
    private BigDecimal cost;
    private String modelUsed;
}
