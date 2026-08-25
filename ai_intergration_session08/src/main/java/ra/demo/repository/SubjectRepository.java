package ra.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ra.demo.entity.Subject;
@Repository
public interface SubjectRepository extends JpaRepository<Subject,String> {
}
