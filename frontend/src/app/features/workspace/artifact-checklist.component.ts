import {
  ChangeDetectorRef,
  Component,
  ElementRef,
  EventEmitter,
  HostListener,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  ViewChild,
  inject,
} from '@angular/core';
import { ArtifactService } from '../../core/services/artifact.service';
import { ProjectService } from '../../core/services/project.service';
import { DevelopmentApproach, Project } from '../../core/models/project.model';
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
import { ArtifactDocumentsComponent } from './artifact-documents.component';

@Component({
  selector: 'app-artifact-checklist',
  standalone: true,
  imports: [EnumLabelPipe, ArtifactDocumentsComponent],
  templateUrl: './artifact-checklist.component.html',
  styleUrl: './artifact-checklist.component.css',
})
export class ArtifactChecklistComponent implements OnChanges {
  private readonly artifactService = inject(ArtifactService);
  private readonly projectService = inject(ProjectService);

  // The app runs zoneless, so async (HTTP) updates must explicitly request a re-render.
  private readonly cdr = inject(ChangeDetectorRef);

  @Input() project: ProjectSummary | null = null;

  /** Emits whenever artifacts or their documents change, so dependent views (history) can refresh. */
  @Output() readonly changed = new EventEmitter<void>();
  /** Emits the updated project after its development approach was switched. */
  @Output() readonly projectUpdated = new EventEmitter<Project>();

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
  readonly approaches: DevelopmentApproach[] = ['PREDICTIVE', 'ADAPTIVE', 'HYBRID'];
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
  openDocumentIds = new Set<number>();
  switchingApproach = false;
  approachMessage = '';

  showAddForm = false;
  creating = false;
  addFormError = '';
  lastAddedId: number | null = null;
  newArtifact: CreateArtifactPayload = this.emptyArtifactDraft();

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['project']) {
      const previous = changes['project'].previousValue as ProjectSummary | null | undefined;
      if (previous?.id === this.project?.id) {
        // Same project with refreshed data (e.g. after an approach switch) — keep the UI state.
        return;
      }
      this.closeAddForm();
      this.lastAddedId = null;
      this.openDocumentIds = new Set<number>();
      this.approachMessage = '';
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

  toggleDocuments(item: ProjectArtifact): void {
    if (this.openDocumentIds.has(item.id)) {
      this.openDocumentIds.delete(item.id);
    } else {
      this.openDocumentIds.add(item.id);
    }
  }

  onDocumentsChanged(): void {
    this.changed.emit();
  }

  onApproachChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    const next = select.value as DevelopmentApproach;
    if (!this.project || this.switchingApproach || next === this.project.approach) {
      return;
    }
    const confirmed = confirm(
      `Switch ${this.project.code} to the ${next.toLowerCase()} approach? Artifact titles and ` +
        'required flags will be re-tailored; statuses, notes and documents are kept.',
    );
    if (!confirmed) {
      select.value = this.project.approach;
      return;
    }

    const projectId = this.project.id;
    this.switchingApproach = true;
    this.errorMessage = '';
    this.approachMessage = '';
    this.projectService.updateApproach(projectId, next).subscribe({
      next: (updated) => {
        this.switchingApproach = false;
        this.approachMessage = `Checklist re-tailored for the ${next.toLowerCase()} approach.`;
        this.projectUpdated.emit(updated);
        this.loadArtifacts(projectId);
        this.changed.emit();
        this.cdr.markForCheck();
      },
      error: () => {
        this.switchingApproach = false;
        select.value = this.project?.approach ?? next;
        this.errorMessage = 'Failed to switch the development approach.';
        this.cdr.markForCheck();
      },
    });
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
        this.changed.emit();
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
        this.changed.emit();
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
