import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ProjectService } from '../../core/services/project.service';
import {
  CreateProjectRequest,
  DevelopmentApproach,
  Project,
} from '../../core/models/project.model';
import { ArtifactChecklistComponent } from '../workspace/artifact-checklist.component';

@Component({
  selector: 'app-projects-page',
  standalone: true,
  imports: [ReactiveFormsModule, ArtifactChecklistComponent],
  templateUrl: './projects-page.component.html',
  styleUrl: './projects-page.component.css',
})
export class ProjectsPageComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly projectService = inject(ProjectService);

  readonly approaches: DevelopmentApproach[] = ['PREDICTIVE', 'ADAPTIVE', 'HYBRID'];

  projects: Project[] = [];
  loading = false;
  submitting = false;
  errorMessage = '';
  selectedProject: Project | null = null;

  selectProject(project: Project): void {
    this.selectedProject = project;
  }

  readonly form = this.fb.nonNullable.group({
    code: ['', Validators.required],
    name: ['', Validators.required],
    sponsorName: ['', Validators.required],
    pmName: ['', Validators.required],
    approach: ['HYBRID' as DevelopmentApproach, Validators.required],
  });

  ngOnInit(): void {
    this.loadProjects();
  }

  loadProjects(): void {
    this.loading = true;
    this.errorMessage = '';

    this.projectService.getProjects().subscribe({
      next: (data) => {
        this.projects = data;
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Could not load projects from the API.';
        this.loading = false;
      },
    });
  }

  onSubmit(): void {
    if (this.form.invalid || this.submitting) {
      return;
    }

    this.submitting = true;
    this.errorMessage = '';
    const payload: CreateProjectRequest = this.form.getRawValue();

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

        this.projects = [...this.projects, created];
        this.selectedProject = created;
      },
      error: () => {
        this.errorMessage = 'Failed to create project. Check backend logs or duplicate code.';
        this.submitting = false;
      },
    });
  }
}
