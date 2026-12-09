package com.icanon.backend.image.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.Objects;

@Getter
@Setter
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "tag",
        indexes = {
                @Index(
                        name = "idx_name",
                        columnList = "name"
                )
        }
)
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 100, nullable = false)
    private String name;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tag)) return false;
        return Objects.equals(id, ((Tag) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
