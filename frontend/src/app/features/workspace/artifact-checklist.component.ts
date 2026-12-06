import {
  ChangeDetectorRef,
  Component,
  ElementRef,
  HostListener,
  Input,
  OnChanges,
  SimpleChanges,
  ViewChild,
  inject,
} from '@angular/core';
import { ArtifactService } from '../../core/services/artifact.service';
import {
  ArtifactStatus,
  ArtifactType,
  CreateArtifactPayload,
  FocusArea,
  PerformanceDomain,
  ProjectArtifact,
  ProjectSummary, UpdateArtifactPayload,
} from '../../core/models/artifact.model';
import { EnumLabelPipe } from '../../shared/pipes/enum-label.pipe';

@Component({
  selector: 'app-artifact-checklist',
  standalone: true,
  imports: [EnumLabelPipe],
  templateUrl: './artifact-checklist.component.html',
  styleUrl: './artifact-checklist.component.css',
})
export class ArtifactChecklistComponent implements OnChanges {
  private readonly artifactService = inject(ArtifactService);

  // The app runs zoneless, so async (HTTP) updates must explicitly request a re-render.
  private readonly cdr = inject(ChangeDetectorRef);

  @Input() project: ProjectSummary | null = null;

  @ViewChild('newTitleInput')
  set newTitleInput(ref: ElementRef<HTMLInputElement> | undefined) {
    // Focus the title field as soon as the add form is rendered.
    if (ref) {
      setTimeout(() => ref.nativeElement.focus());
    }
  }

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
  readonly artifactTypes: ArtifactType[] = [
    'CUSTOM',
    'PROJECT_CHARTER',
    'ASSUMPTION_LOG',
    'STAKEHOLDER_REGISTER',
    'PROJECT_MANAGEMENT_PLAN',
    'SCOPE_MANAGEMENT_PLAN',
    'REQUIREMENTS_DOCUMENTATION',
    'WBS_OR_BACKLOG',
    'SCHEDULE_MANAGEMENT_PLAN',
    'COST_BUDGET_PLAN',
    'STAKEHOLDER_ENGAGEMENT_PLAN',
    'COMMUNICATIONS_PLAN',
    'RESOURCE_SOURCING_PLAN',
    'RISK_MANAGEMENT_PLAN',
    'RISK_REGISTER',
  ];
  readonly titleMaxLength = 150;
  readonly notesMaxLength = 500;

  artifacts: ProjectArtifact[] = [];
  selectedFocusArea: 'ALL' | FocusArea = 'ALL';
  selectedDomain: 'ALL' | PerformanceDomain = 'ALL';
  onlyRequired = false;
  loading = false;
  savingIds = new Set<number>();
  errorMessage = '';

  noteDrafts: Record<number, string> = {};

  showAddForm = false;
  creating = false;
  addFormError = '';
  lastAddedId: number | null = null;
  newArtifact: CreateArtifactPayload = this.emptyArtifactDraft();

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['project']) {
      this.closeAddForm();
      this.lastAddedId = null;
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

  get progressPercent(): number {
    if (this.requiredCount === 0) {
      return 0;
    }
    return Math.round((this.approvedRequiredCount / this.requiredCount) * 100);
  }

  get hasActiveFilters(): boolean {
    return this.selectedFocusArea !== 'ALL' || this.selectedDomain !== 'ALL' || this.onlyRequired;
  }

  clearFilters(): void {
    this.selectedFocusArea = 'ALL';
    this.selectedDomain = 'ALL';
    this.onlyRequired = false;
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.showAddForm && !this.creating) {
      this.closeAddForm();
    }
  }

  isNoteDirty(item: ProjectArtifact): boolean {
    return (this.noteDrafts[item.id] ?? '').trim() !== (item.tailoringNotes ?? '').trim();
  }

  resetNote(item: ProjectArtifact): void {
    this.noteDrafts[item.id] = item.tailoringNotes ?? '';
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
        if (payload.tailoringNotes !== undefined) {
          this.noteDrafts[updated.id] = updated.tailoringNotes ?? '';
        }
        this.savingIds.delete(artifactId);
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorMessage = 'Failed to update artifact. Reloading checklist to stay in sync.';
        this.savingIds.delete(artifactId);
        this.loadArtifacts(this.project!.id);
        this.cdr.markForCheck();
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
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorMessage = 'Unable to load tailored artifacts for this project.';
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  openAddForm(): void {
    this.newArtifact = this.emptyArtifactDraft();
    if (this.selectedFocusArea !== 'ALL') {
      this.newArtifact.focusArea = this.selectedFocusArea;
    }
    if (this.selectedDomain !== 'ALL') {
      this.newArtifact.performanceDomain = this.selectedDomain;
    }
    this.addFormError = '';
    this.showAddForm = true;
  }

  closeAddForm(): void {
    this.showAddForm = false;
    this.addFormError = '';
    this.creating = false;
  }

  onNewTitleInput(event: Event): void {
    this.newArtifact.title = (event.target as HTMLInputElement).value;
    if (this.addFormError && this.newArtifact.title.trim()) {
      this.addFormError = '';
    }
  }

  onNewFocusAreaChange(event: Event): void {
    this.newArtifact.focusArea = (event.target as HTMLSelectElement).value as FocusArea;
  }

  onNewDomainChange(event: Event): void {
    this.newArtifact.performanceDomain = (event.target as HTMLSelectElement)
      .value as PerformanceDomain;
  }

  onNewTypeChange(event: Event): void {
    this.newArtifact.artifactType = (event.target as HTMLSelectElement).value as ArtifactType;
  }

  onNewStatusChange(event: Event): void {
    this.newArtifact.status = (event.target as HTMLSelectElement).value as ArtifactStatus;
  }

  onNewRequiredChange(event: Event): void {
    this.newArtifact.requiredByTailoring = (event.target as HTMLInputElement).checked;
  }

  onNewNotesInput(event: Event): void {
    this.newArtifact.tailoringNotes = (event.target as HTMLTextAreaElement).value;
  }

  submitNewArtifact(event: Event): void {
    event.preventDefault();
    if (!this.project || this.creating) {
      return;
    }

    const title = this.newArtifact.title.trim();
    if (!title) {
      this.addFormError = 'Title is required.';
      return;
    }

    const notes = this.newArtifact.tailoringNotes?.trim();
    const payload: CreateArtifactPayload = {
      ...this.newArtifact,
      title,
      tailoringNotes: notes ? notes : undefined,
    };

    this.creating = true;
    this.addFormError = '';

    this.artifactService.createArtifact(this.project.id, payload).subscribe({
      next: (created) => {
        this.artifacts = [...this.artifacts, created];
        this.noteDrafts[created.id] = created.tailoringNotes ?? '';
        this.lastAddedId = created.id;
        this.creating = false;
        this.showAddForm = false;
        this.newArtifact = this.emptyArtifactDraft();
        this.cdr.markForCheck();
      },
      error: () => {
        this.addFormError = 'Failed to add artifact. Please check the inputs and try again.';
        this.creating = false;
        this.cdr.markForCheck();
      },
    });
  }

  private emptyArtifactDraft(): CreateArtifactPayload {
    return {
      focusArea: 'PLANNING',
      performanceDomain: 'GOVERNANCE',
      artifactType: 'CUSTOM',
      title: '',
      requiredByTailoring: true,
      status: 'NOT_STARTED',
      tailoringNotes: '',
    };
  }

  onNoteInput(artifactId: number, event: Event): void {
    this.noteDrafts[artifactId] = (event.target as HTMLTextAreaElement).value;
  }

  saveNotes(item: ProjectArtifact): void {
    if (!this.project) {
      return;
    }
    if (!this.isNoteDirty(item) || this.savingIds.has(item.id)) {
      return;
    }
    const draft = this.noteDrafts[item.id] ?? '';
    this.patchArtifact(item.id, { tailoringNotes: draft });
  }
}
