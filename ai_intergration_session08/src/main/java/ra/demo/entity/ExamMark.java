package ra.demo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "exam_mark")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class ExamMark {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_id")
    private Integer examId;
    @Column(name = "exam_date")
    private LocalDate examDate;
    private Float mark;

    @ManyToOne
    @JoinColumn(name = "student_id",referencedColumnName = "student_id")
    private Student student;

    @ManyToOne
    @JoinColumn(name = "subject_id",referencedColumnName = "subject_id")
    private Subject subject;
}
