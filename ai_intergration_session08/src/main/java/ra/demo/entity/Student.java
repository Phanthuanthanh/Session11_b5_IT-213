package ra.demo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "students")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "student_id")
    private Long stuId;
    @Column(name = "full_name",length = 70)
    private String fullName;
    private Boolean gender;
    private LocalDate birthday;
    private String address;
    @Column(name = "class_name", length = 100)
    private String className;
}
