package ra.demo.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import ra.demo.service.IngestionService;
import ra.demo.service.StudentService;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {
    private final IngestionService  ingestionService;
    private final StudentService studentService;
    private final ChatClient chatClient;

    @PostMapping("/ingest")
    public ResponseEntity<String> ingestDocument(@RequestParam("file") MultipartFile file){
        Resource resource = file.getResource();

        return ResponseEntity.ok().body(ingestionService.ingestDocument(resource)+"\nTên tài liệu: "+file.getOriginalFilename());
    }

    @PostMapping
    public String chat(@RequestParam String userMessage,
                       @RequestParam String conversationId){
        return chatClient.prompt()
                .system("""
                        Bạn là trợ lý AI, hãy sử dụng các tool để trả lời câu hỏi của người dùng.
                        
                        Yêu cầu nghiêm ngặt:
                        1. Chỉ sử dụng các tool để trả lời câu hỏi
                        2. Nếu không có dữ liệu trả về hoặc dữ liệu trả về null hãy lịch sự trả lời chính xác như sau: "Xin lỗi,
                        tôi không có đủ thông tin để trả lời câu hỏi của bạn, bạn có thể hỏi câu hỏi khác"
                        3. Tuyệt đối không bịa thông tin để trả lời.
                        
                        Khi cần tìm kiếm thông tin sinh viên theo mã, sử dụng tool findStudentById. Nếu có dữ liệu trả về, hãy
                        trả lời theo cấu trúc sau:
                        Mã sinh viên: ...
                        Họ tên: ....
                        Giới tính: ...
                        Ngày sinh: ...
                        Quê quán: ....
                        Lớp học: ...                        
                        """)
                .user(userMessage)
                .advisors(advisorSpec -> advisorSpec.param("chat_memory_conversation_id",conversationId))
                .tools(studentService)
                .call()
                .content();
    }
}
