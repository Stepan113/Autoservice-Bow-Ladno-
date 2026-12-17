package org.lab.kpoproject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "work_type_part_requirements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkTypePartRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_type_code", nullable = false)
    private WorkType workType;

    @Column(nullable = false)
    private String partId;

    @Column(nullable = false)
    private int quantity;

    WorkTypePartRequirement(
            final WorkType workType, final String partId, final int quantity) {
        this.workType = workType;
        this.partId = partId;
        this.quantity = quantity;
    }
}
