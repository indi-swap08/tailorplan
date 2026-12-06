import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CreateProjectRequest, DevelopmentApproach, Project } from '../models/project.model';

@Injectable({
  providedIn: 'root',
})
export class ProjectService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/projects`;

  getProjects(): Observable<Project[]> {
    return this.http.get<Project[]>(this.baseUrl);
  }

  createProject(payload: CreateProjectRequest): Observable<Project> {
    return this.http.post<Project>(this.baseUrl, payload);
  }

  updateApproach(projectId: number, approach: DevelopmentApproach): Observable<Project> {
    return this.http.patch<Project>(`${this.baseUrl}/${projectId}/approach`, { approach });
  }
}
