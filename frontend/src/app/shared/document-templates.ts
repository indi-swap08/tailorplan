import { ArtifactType } from '../core/models/artifact.model';

/**
 * Default Markdown skeletons for living documents, so a new in-app document starts with the
 * structure PMBOK® practitioners expect for the given artifact type.
 */
const TEMPLATES: Partial<Record<ArtifactType, string[]>> = {
  PROJECT_CHARTER: [
    'Purpose & Justification',
    'Measurable Objectives & Success Criteria',
    'High-Level Requirements',
    'High-Level Risks',
    'Summary Milestones',
    'Pre-approved Financial Resources',
    'Key Stakeholders',
    'Project Approval Requirements',
    'Assigned Project Manager & Authority',
    'Sponsor Sign-off',
  ],
  ASSUMPTION_LOG: ['Assumptions (ID · Description · Owner · Date · Status)', 'Constraints'],
  STAKEHOLDER_REGISTER: [
    'Stakeholders (Name · Role · Interest · Influence · Engagement Level)',
    'Classification (Power / Interest Grid)',
  ],
  PROJECT_MANAGEMENT_PLAN: [
    'Development Approach & Life Cycle',
    'Subsidiary Plans',
    'Baselines (Scope · Schedule · Cost)',
    'Change Control Process',
    'Governance & Reviews',
  ],
  SCOPE_MANAGEMENT_PLAN: [
    'Scope Definition Process',
    'Scope Baseline / Backlog Maintenance',
    'Scope Validation & Acceptance',
    'Scope Change Control',
  ],
  REQUIREMENTS_DOCUMENTATION: [
    'Business Requirements',
    'Stakeholder Requirements',
    'Solution Requirements (Functional · Non-functional)',
    'Acceptance Criteria',
    'Traceability',
  ],
  WBS_OR_BACKLOG: ['Deliverables / Epics', 'Work Packages / User Stories', 'WBS Dictionary / Definition of Done'],
  SCHEDULE_MANAGEMENT_PLAN: [
    'Scheduling Method (Predictive / Cadence)',
    'Milestones / Releases',
    'Estimation Approach',
    'Schedule Control & Reporting',
  ],
  COST_BUDGET_PLAN: ['Cost Estimates', 'Budget & Funding Limits', 'Reserves (Contingency · Management)', 'Cost Control'],
  STAKEHOLDER_ENGAGEMENT_PLAN: [
    'Current vs. Desired Engagement',
    'Engagement Strategies',
    'Feedback Mechanisms',
  ],
  COMMUNICATIONS_PLAN: [
    'Audiences & Information Needs',
    'Channels, Frequency & Owners',
    'Escalation Path',
  ],
  RESOURCE_SOURCING_PLAN: ['Team Roles & Responsibilities (RACI)', 'Acquisition & Onboarding', 'Physical Resources'],
  RISK_MANAGEMENT_PLAN: [
    'Methodology',
    'Roles & Responsibilities',
    'Risk Categories',
    'Probability & Impact Definitions',
    'Risk Appetite / Thresholds',
    'Review Cadence',
  ],
  RISK_REGISTER: ['Risks (ID · Description · Probability · Impact · Owner · Response · Status)'],
};

export function documentTemplate(artifactType: ArtifactType, artifactTitle: string): string {
  const sections = TEMPLATES[artifactType] ?? ['Purpose', 'Content', 'Decisions', 'Open Questions'];
  return [
    `# ${artifactTitle}`,
    '',
    '_Living document — update as the project evolves._',
    '',
    ...sections.flatMap((section) => [`## ${section}`, '', '- ', '']),
  ].join('\n');
}
