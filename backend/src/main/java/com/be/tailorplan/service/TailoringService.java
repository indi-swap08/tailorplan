package com.be.tailorplan.service;

import com.be.tailorplan.domain.Project;
import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.enums.ArtifactType;
import com.be.tailorplan.enums.DevelopmentApproach;
import com.be.tailorplan.enums.FocusArea;
import com.be.tailorplan.enums.PerformanceDomain;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TailoringService {

    public List<ProjectArtifact> generateInitialArtifacts(Project project) {
        DevelopmentApproach approach = project.getApproach();
        boolean isPredictive = approach == DevelopmentApproach.PREDICTIVE;
        boolean isAdaptive = approach == DevelopmentApproach.ADAPTIVE;

        List<ProjectArtifact> list = new ArrayList<>();

        // INITIATING Focus Area
        list.add(new ProjectArtifact(
                project,
                FocusArea.INITIATING,
                PerformanceDomain.GOVERNANCE,
                ArtifactType.PROJECT_CHARTER,
                isAdaptive ? "Project Charter / Vision Canvas" : "Project Charter",
                true
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.INITIATING,
                PerformanceDomain.GOVERNANCE,
                ArtifactType.ASSUMPTION_LOG,
                "Assumption & Constraint Log",
                true
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.INITIATING,
                PerformanceDomain.STAKEHOLDERS,
                ArtifactType.STAKEHOLDER_REGISTER,
                "Stakeholder Register",
                true
        ));

        // PLANNING Focus Area across Performance Domains
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.GOVERNANCE,
                ArtifactType.PROJECT_MANAGEMENT_PLAN,
                isAdaptive ? "Lightweight Delivery & Governance Plan" : "Project Management Plan",
                isPredictive || approach == DevelopmentApproach.HYBRID
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.SCOPE,
                ArtifactType.SCOPE_MANAGEMENT_PLAN,
                "Scope Management Plan",
                isPredictive || approach == DevelopmentApproach.HYBRID
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.SCOPE,
                ArtifactType.REQUIREMENTS_DOCUMENTATION,
                isAdaptive ? "Evolving Requirements & Acceptance Criteria" : "Requirements Documentation",
                isPredictive || approach == DevelopmentApproach.HYBRID
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.SCOPE,
                ArtifactType.WBS_OR_BACKLOG,
                isAdaptive ? "Product Backlog & Release Roadmap" : "Work Breakdown Structure (WBS)",
                true
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.SCHEDULE,
                ArtifactType.SCHEDULE_MANAGEMENT_PLAN,
                "Schedule & Cadence Management Plan",
                isPredictive || approach == DevelopmentApproach.HYBRID
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.FINANCE,
                ArtifactType.COST_BUDGET_PLAN,
                "Cost & Budget Management Plan",
                isPredictive || approach == DevelopmentApproach.HYBRID
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.STAKEHOLDERS,
                ArtifactType.STAKEHOLDER_ENGAGEMENT_PLAN,
                "Stakeholder Engagement Plan",
                true
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.RESOURCES,
                ArtifactType.COMMUNICATIONS_PLAN,
                "Communications Plan",
                true
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.RESOURCES,
                ArtifactType.RESOURCE_SOURCING_PLAN,
                "Team & Resource Sourcing Plan",
                isPredictive || approach == DevelopmentApproach.HYBRID
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.RISK,
                ArtifactType.RISK_MANAGEMENT_PLAN,
                "Risk Management Plan",
                isPredictive
        ));
        list.add(new ProjectArtifact(
                project,
                FocusArea.PLANNING,
                PerformanceDomain.RISK,
                ArtifactType.RISK_REGISTER,
                "Risk Register",
                true
        ));

        return list;
    }
}