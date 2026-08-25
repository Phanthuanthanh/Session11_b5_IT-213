package ra.demo.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "subjects")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Subject {
    @Id
    @Column(name = "subject_id", length = 15)
    private String subjectId;
    @Column(name = "subject_name",length = 100, nullable = false,unique = true)
    private String subjectName;
    private Integer semester;
}
