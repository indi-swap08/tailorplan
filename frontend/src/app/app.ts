import { Component, signal } from '@angular/core';
import { ProjectsPageComponent } from './features/projects/projects-page.component';

@Component({
  selector: 'app-root',
  imports: [ProjectsPageComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly title = signal('tailorplan-ui');
}
