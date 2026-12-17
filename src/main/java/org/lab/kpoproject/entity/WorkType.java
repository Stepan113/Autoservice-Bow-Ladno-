package org.lab.kpoproject.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "work_types")
@Getter
public class WorkType {

    @Id
    @Column(length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false)
    private boolean partsConfigured;

    @OneToMany(mappedBy = "workType", cascade = CascadeType.ALL,
            orphanRemoval = true)
    @OrderBy("partId ASC")
    private List<WorkTypePartRequirement> partRequirements = new ArrayList<>();

    public void configureParts(final Map<String, Integer> quantities) {
        quantities.forEach((id, quantity) ->
                partRequirements.add(new WorkTypePartRequirement(
                        this, id, quantity)));
        partsConfigured = true;
    }
}
