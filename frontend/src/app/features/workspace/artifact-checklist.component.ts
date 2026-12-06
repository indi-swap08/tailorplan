import { Component, Input, OnChanges, SimpleChanges, inject } from '@angular/core';
import { ArtifactService } from '../../core/services/artifact.service';
import {
  ArtifactStatus,
  FocusArea,
  PerformanceDomain,
  ProjectArtifact,
  ProjectSummary, UpdateArtifactPayload,
} from '../../core/models/artifact.model';

@Component({
  selector: 'app-artifact-checklist',
  standalone: true,
  templateUrl: './artifact-checklist.component.html',
  styleUrl: './artifact-checklist.component.css',
})
export class ArtifactChecklistComponent implements OnChanges {
  private readonly artifactService = inject(ArtifactService);

  @Input() project: ProjectSummary | null = null;

  readonly focusAreas: FocusArea[] = ['INITIATING', 'PLANNING'];
  readonly domains: PerformanceDomain[] = [
    'GOVERNANCE',
    'SCOPE',
    'SCHEDULE',
    'FINANCE',
    'STAKEHOLDERS',
    'RESOURCES',
    'RISK',
  ];
  readonly statuses: ArtifactStatus[] = ['NOT_STARTED', 'DRAFT', 'IN_REVIEW', 'APPROVED'];

  artifacts: ProjectArtifact[] = [];
  selectedFocusArea: 'ALL' | FocusArea = 'ALL';
  selectedDomain: 'ALL' | PerformanceDomain = 'ALL';
  onlyRequired = false;
  loading = false;
  savingIds = new Set<number>();
  errorMessage = '';

  noteDrafts: Record<number, string> = {};

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['project']) {
      if (this.project) {
        this.loadArtifacts(this.project.id);
      } else {
        this.artifacts = [];
      }
    }
  }

  get requiredCount(): number {
    return this.artifacts.filter((a) => a.requiredByTailoring).length;
  }

  get approvedRequiredCount(): number {
    return this.artifacts.filter((a) => a.requiredByTailoring && a.status === 'APPROVED').length;
  }

  get filteredArtifacts(): ProjectArtifact[] {
    return this.artifacts.filter((item) => {
      if (this.selectedFocusArea !== 'ALL' && item.focusArea !== this.selectedFocusArea) {
        return false;
      }
      if (this.selectedDomain !== 'ALL' && item.performanceDomain !== this.selectedDomain) {
        return false;
      }
      if (this.onlyRequired && !item.requiredByTailoring) {
        return false;
      }
      return true;
    });
  }

  onFocusAreaChange(event: Event): void {
    this.selectedFocusArea = (event.target as HTMLSelectElement).value as 'ALL' | FocusArea;
  }

  onDomainChange(event: Event): void {
    this.selectedDomain = (event.target as HTMLSelectElement).value as 'ALL' | PerformanceDomain;
  }

  onRequiredOnlyChange(event: Event): void {
    this.onlyRequired = (event.target as HTMLInputElement).checked;
  }

  onStatusChange(item: ProjectArtifact, event: Event): void {
    if (!this.project) {
      return;
    }
    const nextStatus = (event.target as HTMLSelectElement).value as ArtifactStatus;
    this.patchArtifact(item.id, { status: nextStatus });
  }

  onToggleRequired(item: ProjectArtifact, event: Event): void {
    if (!this.project) {
      return;
    }
    const nextRequired = (event.target as HTMLInputElement).checked;
    this.patchArtifact(item.id, { requiredByTailoring: nextRequired });
  }

  private patchArtifact(artifactId: number, payload: UpdateArtifactPayload): void {
    if (!this.project) {
      return;
    }

    this.savingIds.add(artifactId);
    this.errorMessage = '';

    this.artifactService.updateArtifact(this.project.id, artifactId, payload).subscribe({
      next: (updated) => {
        this.artifacts = this.artifacts.map((a) => (a.id === updated.id ? updated : a));
        this.savingIds.delete(artifactId);
      },
      error: () => {
        this.errorMessage = 'Failed to update artifact. Reloading checklist to stay in sync.';
        this.savingIds.delete(artifactId);
        this.loadArtifacts(this.project!.id);
      },
    });
  }

  private loadArtifacts(projectId: number): void {
    this.loading = true;
    this.errorMessage = '';

    this.artifactService.getArtifactsByProject(projectId).subscribe({
      next: (items) => {
        this.artifacts = items;
        this.noteDrafts = {};
        for (const item of items) {
          this.noteDrafts[item.id] = item.tailoringNotes ?? '';
        }

        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Unable to load tailored artifacts for this project.';
        this.loading = false;
      },
    });
  }

  onNoteInput(artifactId: number, event: Event): void {
    this.noteDrafts[artifactId] = (event.target as HTMLInputElement).value;
  }

  saveNotes(item: ProjectArtifact): void {
    if (!this.project) {
      return;
    }
    const draft = this.noteDrafts[item.id] ?? '';
    this.patchArtifact(item.id, { tailoringNotes: draft });
  }
}
