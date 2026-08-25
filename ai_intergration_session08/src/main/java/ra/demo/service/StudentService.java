package ra.demo.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;
import ra.demo.entity.Student;
import ra.demo.repository.StudentReposiroty;

@Service
@RequiredArgsConstructor
public class StudentService {
    private final StudentReposiroty  studentReposiroty;

    @Tool(description = """
            Hàm tìm kiếm thông tin sinh viên theo mã sinh viên
            Nếu không tìm thấy hàm trả về null
            """)
    public Student findStudentById(
            @ToolParam(description = "Mã sinh viên cần tìm")
            long stuId){
        return studentReposiroty.findById(stuId).orElse(null);
    }
}
