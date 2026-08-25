package ra.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ra.demo.entity.Student;
@Repository
public interface StudentReposiroty extends JpaRepository<Student,Long> {
}
