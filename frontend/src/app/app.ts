import { Component, signal } from '@angular/core';
import { Project } from './core/models/project.model';
import { ProjectsPageComponent } from './features/projects/projects-page.component';
import { ArtifactChecklistComponent } from './features/workspace/artifact-checklist.component';

@Component({
  selector: 'app-root',
  imports: [ProjectsPageComponent, ArtifactChecklistComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly selectedProject = signal<Project | null>(null);

  protected onProjectSelected(project: Project): void {
    this.selectedProject.set(project);
  }
}
