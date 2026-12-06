export type DevelopmentApproach = 'PREDICTIVE' | 'ADAPTIVE' | 'HYBRID';

export interface Project {
  id: number;
  code: string;
  name: string;
  sponsorName: string;
  pmName: string;
  approach: DevelopmentApproach;
}

export interface CreateProjectRequest {
  code: string;
  name: string;
  sponsorName: string;
  pmName: string;
  approach: DevelopmentApproach;
}
