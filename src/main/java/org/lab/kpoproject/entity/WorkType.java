package org.lab.kpoproject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "work_types")
@Getter
public class WorkType {

    @Id
    @Column(length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;
}
