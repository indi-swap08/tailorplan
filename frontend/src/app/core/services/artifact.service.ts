import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  CreateArtifactPayload,
  ProjectArtifact,
  UpdateArtifactPayload,
} from '../models/artifact.model';

@Injectable({
  providedIn: 'root',
})
export class ArtifactService {
  private readonly http = inject(HttpClient);
  private readonly apiBase = `${environment.apiBaseUrl}/projects`;

  getArtifactsByProject(projectId: number): Observable<ProjectArtifact[]> {
    return this.http.get<ProjectArtifact[]>(`${this.apiBase}/${projectId}/artifacts`);
  }

  createArtifact(projectId: number, payload: CreateArtifactPayload): Observable<ProjectArtifact> {
    return this.http.post<ProjectArtifact>(`${this.apiBase}/${projectId}/artifacts`, payload);
  }

  updateArtifact(
    projectId: number,
    artifactId: number,
    payload: UpdateArtifactPayload,
  ): Observable<ProjectArtifact> {
    return this.http.patch<ProjectArtifact>(
      `${this.apiBase}/${projectId}/artifacts/${artifactId}`,
      payload,
    );
  }
}
