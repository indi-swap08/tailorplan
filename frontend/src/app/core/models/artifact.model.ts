import { DevelopmentApproach } from './project.model';

export type FocusArea = 'INITIATING' | 'PLANNING';

export type PerformanceDomain =
  'GOVERNANCE' | 'SCOPE' | 'SCHEDULE' | 'FINANCE' | 'STAKEHOLDERS' | 'RESOURCES' | 'RISK';

export type ArtifactType =
  | 'PROJECT_CHARTER'
  | 'ASSUMPTION_LOG'
  | 'STAKEHOLDER_REGISTER'
  | 'PROJECT_MANAGEMENT_PLAN'
  | 'SCOPE_MANAGEMENT_PLAN'
  | 'REQUIREMENTS_DOCUMENTATION'
  | 'WBS_OR_BACKLOG'
  | 'SCHEDULE_MANAGEMENT_PLAN'
  | 'COST_BUDGET_PLAN'
  | 'STAKEHOLDER_ENGAGEMENT_PLAN'
  | 'COMMUNICATIONS_PLAN'
  | 'RESOURCE_SOURCING_PLAN'
  | 'RISK_MANAGEMENT_PLAN'
  | 'RISK_REGISTER'
  | 'CUSTOM';

export type ArtifactStatus = 'NOT_STARTED' | 'DRAFT' | 'IN_REVIEW' | 'APPROVED';

export interface ProjectArtifact {
  id: number;
  focusArea: FocusArea;
  performanceDomain: PerformanceDomain;
  artifactType: ArtifactType;
  title: string;
  requiredByTailoring: boolean;
  status: ArtifactStatus;
  tailoringNotes?: string | null;
  content?: string | null;
}

export interface ProjectSummary {
  id: number;
  code: string;
  name: string;
  approach: DevelopmentApproach;
}

export interface CreateArtifactPayload {
  focusArea: FocusArea;
  performanceDomain: PerformanceDomain;
  artifactType: ArtifactType;
  title: string;
  requiredByTailoring: boolean;
  status: ArtifactStatus;
  tailoringNotes?: string;
}

export interface UpdateArtifactPayload {
  status?: ArtifactStatus;
  requiredByTailoring?: boolean;
  tailoringNotes?: string;
  content?: string;
}
