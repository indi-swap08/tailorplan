import { ChangeDetectorRef, Component, EventEmitter, OnInit, Output, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ProjectService } from '../../core/services/project.service';
import {
  CreateProjectRequest,
  DevelopmentApproach,
  Project,
} from '../../core/models/project.model';
import { EnumLabelPipe } from '../../shared/pipes/enum-label.pipe';

type ProjectFormField = 'code' | 'name' | 'sponsorName' | 'pmName' | 'approach';

@Component({
  selector: 'app-projects-page',
  standalone: true,
  imports: [ReactiveFormsModule, EnumLabelPipe],
  templateUrl: './projects-page.component.html',
  styleUrl: './projects-page.component.css',
})
export class ProjectsPageComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly projectService = inject(ProjectService);
  // The app runs zoneless, so async (HTTP) updates must explicitly request a re-render.
  private readonly cdr = inject(ChangeDetectorRef);

  readonly approaches: DevelopmentApproach[] = ['PREDICTIVE', 'ADAPTIVE', 'HYBRID'];
  readonly approachHints: Record<DevelopmentApproach, string> = {
    PREDICTIVE: 'Plan-driven: scope, schedule and cost defined up front.',
    ADAPTIVE: 'Iterative/agile: backlog-driven with frequent re-planning.',
    HYBRID: 'Mix of predictive governance with adaptive delivery.',
  };

  projects: Project[] = [];
  loading = false;
  loadError = '';
  submitting = false;
  errorMessage = '';
  successMessage = '';
  showCreateForm = false;
  selectedProject: Project | null = null;

  @Output() readonly projectSelected = new EventEmitter<Project>();

  readonly form = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.maxLength(32)]],
    name: ['', [Validators.required, Validators.maxLength(150)]],
    sponsorName: ['', [Validators.required, Validators.maxLength(120)]],
    pmName: ['', [Validators.required, Validators.maxLength(120)]],
    approach: ['HYBRID' as DevelopmentApproach, Validators.required],
  });

  ngOnInit(): void {
    this.loadProjects();
  }

  selectProject(project: Project): void {
    this.selectedProject = project;
    this.successMessage = '';
    this.projectSelected.emit(project);
  }

  /** Replaces a project in the list (e.g. after its approach was switched in the workspace). */
  updateProject(updated: Project): void {
    this.projects = this.projects.map((p) => (p.id === updated.id ? updated : p));
    if (this.selectedProject?.id === updated.id) {
      this.selectedProject = updated;
    }
    this.cdr.markForCheck();
  }

  isSelected(project: Project): boolean {
    return this.selectedProject?.id === project.id;
  }

  toggleCreateForm(): void {
    this.showCreateForm = !this.showCreateForm;
    this.errorMessage = '';
    this.successMessage = '';
  }

  showError(field: ProjectFormField): boolean {
    const control = this.form.controls[field];
    return control.invalid && (control.touched || control.dirty);
  }

  loadProjects(): void {
    this.loading = true;
    this.loadError = '';

    this.projectService.getProjects().subscribe({
      next: (data) => {
        this.projects = data;
        this.loading = false;
        this.showCreateForm = data.length === 0;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loadError = 'Could not load projects. Make sure the backend is running on port 8080.';
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    if (this.submitting) {
      return;
    }

    this.submitting = true;
    this.errorMessage = '';
    this.successMessage = '';
    const raw = this.form.getRawValue();
    const payload: CreateProjectRequest = {
      ...raw,
      code: raw.code.trim(),
      name: raw.name.trim(),
      sponsorName: raw.sponsorName.trim(),
      pmName: raw.pmName.trim(),
    };

    this.projectService.createProject(payload).subscribe({
      next: (created) => {
        this.projects = [...this.projects, created];
        this.form.reset({
          code: '',
          name: '',
          sponsorName: '',
          pmName: '',
          approach: 'HYBRID',
        });
        this.submitting = false;
        this.showCreateForm = false;
        this.selectedProject = created;
        this.projectSelected.emit(created);
        this.successMessage = `Project ${created.code} created with a tailored artifact checklist.`;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorMessage =
          'Failed to create project. The project code may already exist — try a different one.';
        this.submitting = false;
        this.cdr.markForCheck();
      },
    });
  }
}
