package ra.demo.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ra.demo.dto.BankingApiResponse;
import ra.demo.dto.BankingTransferRequest;
import ra.demo.service.BankingAgentService;

@RestController
@RequestMapping("/api/v1/banking")
@RequiredArgsConstructor
@Slf4j
public class BankingAgentController {

    private final BankingAgentService bankingAgentService;

    @PostMapping("/process")
    public ResponseEntity<BankingApiResponse> processTransfer(@RequestBody BankingTransferRequest request) {
        log.info("Received banking transfer request for user: {}", request.getUserId());
        BankingApiResponse response = bankingAgentService.processTransfer(request);
        log.info("Processed banking transfer successfully. Status: {}", response.getData().getStatus());
        return ResponseEntity.ok(response);
    }
}
