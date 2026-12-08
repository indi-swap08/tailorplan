import { Component, signal, viewChild } from '@angular/core';
import { Project } from './core/models/project.model';
import { ProjectsPageComponent } from './features/projects/projects-page.component';
import { ArtifactChecklistComponent } from './features/workspace/artifact-checklist.component';
import { ProjectHistoryComponent } from './features/workspace/project-history.component';

@Component({
  selector: 'app-root',
  imports: [ProjectsPageComponent, ArtifactChecklistComponent, ProjectHistoryComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly projectsPage = viewChild(ProjectsPageComponent);

  protected readonly selectedProject = signal<Project | null>(null);
  /** Bumped whenever something in the workspace changes, so the history feed reloads. */
  protected readonly historyRefreshKey = signal(0);

  protected onProjectSelected(project: Project): void {
    this.selectedProject.set(project);
    this.refreshHistory();
  }

  protected onProjectUpdated(project: Project): void {
    this.selectedProject.set(project);
    this.projectsPage()?.updateProject(project);
  }

  protected refreshHistory(): void {
    this.historyRefreshKey.update((key) => key + 1);
  }
}
