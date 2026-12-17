package org.lab.kpoproject.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "repair_works")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairWork {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repair_request_id", nullable = false)
    private RepairRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_type_code", nullable = false)
    private WorkType workType;

    @OneToMany(mappedBy = "work", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private List<RepairPartAssignment> parts = new ArrayList<>();

    RepairWork(final RepairRequest request, final WorkType workType) {
        this.request = request;
        this.workType = workType;
    }

    public void addPart(final Part part, final int quantity) {
        parts.add(new RepairPartAssignment(this, part, quantity));
    }
}
