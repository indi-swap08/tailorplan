package com.be.tailorplan.domain;

import com.be.tailorplan.enums.DevelopmentApproach;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 120)
    private String sponsorName;

    @Column(nullable = false, length = 120)
    private String pmName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DevelopmentApproach approach;

    public Project() {
    }

    public Project(String code, String name, String sponsorName, String pmName, DevelopmentApproach approach) {
        this.code = code;
        this.name = name;
        this.sponsorName = sponsorName;
        this.pmName = pmName;
        this.approach = approach;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSponsorName() {
        return sponsorName;
    }

    public void setSponsorName(String sponsorName) {
        this.sponsorName = sponsorName;
    }

    public String getPmName() {
        return pmName;
    }

    public void setPmName(String pmName) {
        this.pmName = pmName;
    }

    public DevelopmentApproach getApproach() {
        return approach;
    }

    public void setApproach(DevelopmentApproach approach) {
        this.approach = approach;
    }
}