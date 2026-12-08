import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ArtifactDocument,
  CreateDocumentRequest,
  LinkDocumentRequest,
  UpdateDocumentRequest,
} from '../models/artifact-document.model';

@Injectable({
  providedIn: 'root',
})
export class ArtifactDocumentService {
  private readonly http = inject(HttpClient);
  private readonly apiBase = `${environment.apiBaseUrl}/projects`;

  private documentsUrl(projectId: number, artifactId: number): string {
    return `${this.apiBase}/${projectId}/artifacts/${artifactId}/documents`;
  }

  getDocuments(projectId: number, artifactId: number): Observable<ArtifactDocument[]> {
    return this.http.get<ArtifactDocument[]>(this.documentsUrl(projectId, artifactId));
  }

  addLink(projectId: number, artifactId: number, payload: LinkDocumentRequest): Observable<ArtifactDocument> {
    return this.http.post<ArtifactDocument>(`${this.documentsUrl(projectId, artifactId)}/link`, payload);
  }

  upload(projectId: number, artifactId: number, file: File, title?: string): Observable<ArtifactDocument> {
    const form = new FormData();
    form.append('file', file);
    if (title) {
      form.append('title', title);
    }
    return this.http.post<ArtifactDocument>(`${this.documentsUrl(projectId, artifactId)}/upload`, form);
  }

  create(projectId: number, artifactId: number, payload: CreateDocumentRequest): Observable<ArtifactDocument> {
    return this.http.post<ArtifactDocument>(`${this.documentsUrl(projectId, artifactId)}/create`, payload);
  }

  update(
    projectId: number,
    artifactId: number,
    documentId: number,
    payload: UpdateDocumentRequest,
  ): Observable<ArtifactDocument> {
    return this.http.patch<ArtifactDocument>(
      `${this.documentsUrl(projectId, artifactId)}/${documentId}`,
      payload,
    );
  }

  delete(projectId: number, artifactId: number, documentId: number): Observable<void> {
    return this.http.delete<void>(`${this.documentsUrl(projectId, artifactId)}/${documentId}`);
  }

  downloadUrl(projectId: number, artifactId: number, documentId: number): string {
    return `${this.documentsUrl(projectId, artifactId)}/${documentId}/download`;
  }
}
