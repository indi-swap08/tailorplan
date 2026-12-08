export type HistoryEntryType =
  | 'COMMENT'
  | 'PROJECT_CREATED'
  | 'APPROACH_CHANGED'
  | 'ARTIFACT_STATUS_CHANGED'
  | 'ARTIFACT_TAILORING_CHANGED'
  | 'ARTIFACT_CONTENT_UPDATED'
  | 'DOCUMENT_ADDED'
  | 'DOCUMENT_REMOVED';

export interface ProjectHistoryEntry {
  id: number;
  projectId: number;
  artifactId?: number | null;
  artifactTitle?: string | null;
  entryType: HistoryEntryType;
  actorName?: string | null;
  summary: string;
  previousValue?: string | null;
  newValue?: string | null;
  createdAt: string;
}

export interface CreateCommentRequest {
  authorName?: string;
  artifactId?: number;
  comment: string;
}

export interface HistoryQuery {
  entryType?: HistoryEntryType;
  artifactId?: number;
}
