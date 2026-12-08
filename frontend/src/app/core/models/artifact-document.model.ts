export type DocumentSourceType = 'CREATED' | 'UPLOADED' | 'DRIVE_LINK';

export interface ArtifactDocument {
  id: number;
  artifactId: number;
  sourceType: DocumentSourceType;
  title: string;
  externalUrl?: string | null;
  fileName?: string | null;
  mimeType?: string | null;
  fileSize?: number | null;
  content?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface LinkDocumentRequest {
  title?: string;
  externalUrl: string;
}

export interface CreateDocumentRequest {
  title: string;
  content: string;
}

export interface UpdateDocumentRequest {
  title?: string;
  content?: string;
}
