package ra.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDetails {
    private String sender;
    private String receiver;
    private String bankCode;
    private Long amount;
    private String description;
    private String status;
}
