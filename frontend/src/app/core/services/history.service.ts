import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CreateCommentRequest, HistoryQuery, ProjectHistoryEntry } from '../models/history.model';

@Injectable({
  providedIn: 'root',
})
export class HistoryService {
  private readonly http = inject(HttpClient);
  private readonly apiBase = `${environment.apiBaseUrl}/projects`;

  getHistory(projectId: number, query: HistoryQuery = {}): Observable<ProjectHistoryEntry[]> {
    let params = new HttpParams();
    if (query.entryType) {
      params = params.set('entryType', query.entryType);
    }
    if (query.artifactId != null) {
      params = params.set('artifactId', query.artifactId);
    }
    return this.http.get<ProjectHistoryEntry[]>(`${this.apiBase}/${projectId}/history`, { params });
  }

  addComment(projectId: number, payload: CreateCommentRequest): Observable<ProjectHistoryEntry> {
    return this.http.post<ProjectHistoryEntry>(`${this.apiBase}/${projectId}/comments`, payload);
  }
}
