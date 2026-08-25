package ra.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ra.demo.entity.ExamMark;
@Repository
public interface ExamMarkRepository extends JpaRepository<ExamMark, Long> {
}
