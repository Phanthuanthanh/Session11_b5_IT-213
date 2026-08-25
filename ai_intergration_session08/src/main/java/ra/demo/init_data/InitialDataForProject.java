package ra.demo.init_data;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;
import ra.demo.entity.Student;
import ra.demo.repository.ExamMarkRepository;
import ra.demo.repository.StudentReposiroty;
import ra.demo.repository.SubjectRepository;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class InitialDataForProject implements CommandLineRunner {
    private final StudentReposiroty studentReposiroty;
    private final SubjectRepository subjectRepository;
    private final ExamMarkRepository examMarkRepository;


    @Override
    public void run(String... args) throws Exception {
        if (!studentReposiroty.findAll().isEmpty()) {
            System.out.println("------ Dữ liệu bảng students đã được khởi tạo ------>");
        } else {
            List<Student> students = List.of(
                    new Student(null, "Trần Văn Cường", true, LocalDate.of(2000, 5, 15), "Tiên Lãng - Hải Phòng", "CNTT2"),
                    new Student(null, "Ngô Văn Tuấn", true, LocalDate.of(2001, 12, 11), "Thái Thụy - Thái Bình", "CNTT2"),
                    new Student(null, "Nguyễn Lan Anh", false, LocalDate.of(2001, 11, 22), "Sông Công - Thái Nguyên", "CNTT2"),
                    new Student(null, "Trần Khánh Huyền", false, LocalDate.of(2000, 10, 5), "Sóc Sơn - Hà Nội", "CNTT2"),
                    new Student(null, "Nguyễn Thanh Mai", false, LocalDate.of(2000, 6, 4), "Gia Lâm - Hà Nội", "CNTT2")
            );
            studentReposiroty.saveAll(students);
            System.out.println("----- Đã khởi tạo dữ liệu bảng students -------->");
        }
    }
}
