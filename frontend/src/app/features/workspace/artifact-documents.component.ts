import {
  ChangeDetectorRef,
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  inject,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { ArtifactDocumentService } from '../../core/services/artifact-document.service';
import { ArtifactDocument, DocumentSourceType } from '../../core/models/artifact-document.model';
import { ProjectArtifact } from '../../core/models/artifact.model';
import { documentTemplate } from '../../shared/document-templates';

type AddMode = 'link' | 'upload' | 'create' | null;

@Component({
  selector: 'app-artifact-documents',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './artifact-documents.component.html',
  styleUrl: './artifact-documents.component.css',
})
export class ArtifactDocumentsComponent implements OnChanges {
  private readonly documentService = inject(ArtifactDocumentService);
  // The app runs zoneless, so async (HTTP) updates must explicitly request a re-render.
  private readonly cdr = inject(ChangeDetectorRef);

  @Input({ required: true }) projectId!: number;
  @Input({ required: true }) artifact!: ProjectArtifact;

  /** Emits after any document is added, edited or removed (used to refresh project history). */
  @Output() readonly changed = new EventEmitter<void>();

  readonly titleMaxLength = 200;
  readonly maxFileSizeBytes = 20 * 1024 * 1024;
  readonly sourceLabels: Record<DocumentSourceType, string> = {
    DRIVE_LINK: 'Drive link',
    UPLOADED: 'Uploaded',
    CREATED: 'Living doc',
  };

  documents: ArtifactDocument[] = [];
  loading = false;
  busy = false;
  errorMessage = '';

  addMode: AddMode = null;
  formTitle = '';
  formUrl = '';
  formContent = '';
  formFile: File | null = null;

  expandedId: number | null = null;
  editingId: number | null = null;
  editTitle = '';
  editContent = '';

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['projectId'] || changes['artifact']?.previousValue?.id !== this.artifact?.id) {
      this.load();
    }
  }

  load(): void {
    if (!this.projectId || !this.artifact) {
      return;
    }
    this.loading = true;
    this.errorMessage = '';
    this.documentService.getDocuments(this.projectId, this.artifact.id).subscribe({
      next: (docs) => {
        this.documents = docs;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.errorMessage = this.describeError(err, 'Unable to load documents.');
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  openAdd(mode: Exclude<AddMode, null>): void {
    this.addMode = this.addMode === mode ? null : mode;
    this.errorMessage = '';
    this.formTitle = '';
    this.formUrl = '';
    this.formFile = null;
    this.formContent = '';
    if (mode === 'create') {
      this.formTitle = this.artifact.title;
      this.formContent = documentTemplate(this.artifact.artifactType, this.artifact.title);
    }
  }

  cancelAdd(): void {
    this.addMode = null;
    this.errorMessage = '';
  }

  onInput(field: 'formTitle' | 'formUrl' | 'formContent' | 'editTitle' | 'editContent', event: Event): void {
    this[field] = (event.target as HTMLInputElement | HTMLTextAreaElement).value;
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.formFile = input.files?.[0] ?? null;
    this.errorMessage = '';
    if (this.formFile && this.formFile.size > this.maxFileSizeBytes) {
      this.errorMessage = 'File is too large (max 20 MB).';
      this.formFile = null;
      input.value = '';
    }
  }

  get canSubmit(): boolean {
    if (this.busy) {
      return false;
    }
    switch (this.addMode) {
      case 'link':
        return this.isValidUrl(this.formUrl);
      case 'upload':
        return !!this.formFile;
      case 'create':
        return !!this.formTitle.trim();
      default:
        return false;
    }
  }

  submitAdd(event: Event): void {
    event.preventDefault();
    if (!this.canSubmit) {
      if (this.addMode === 'link' && this.formUrl.trim()) {
        this.errorMessage = 'Enter a valid http(s) URL, e.g. https://drive.google.com/…';
      }
      return;
    }

    const title = this.formTitle.trim() || undefined;
    const request$ =
      this.addMode === 'link'
        ? this.documentService.addLink(this.projectId, this.artifact.id, {
            title,
            externalUrl: this.formUrl.trim(),
          })
        : this.addMode === 'upload'
          ? this.documentService.upload(this.projectId, this.artifact.id, this.formFile!, title)
          : this.documentService.create(this.projectId, this.artifact.id, {
              title: this.formTitle.trim(),
              content: this.formContent,
            });

    this.busy = true;
    this.errorMessage = '';
    request$.subscribe({
      next: (doc) => {
        this.documents = [doc, ...this.documents];
        this.busy = false;
        this.addMode = null;
        this.changed.emit();
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.errorMessage = this.describeError(err, 'Failed to add document.');
        this.busy = false;
        this.cdr.markForCheck();
      },
    });
  }

  toggleExpanded(doc: ArtifactDocument): void {
    this.expandedId = this.expandedId === doc.id ? null : doc.id;
    if (this.editingId === doc.id) {
      this.editingId = null;
    }
  }

  startEdit(doc: ArtifactDocument): void {
    this.editingId = doc.id;
    this.expandedId = doc.id;
    this.editTitle = doc.title;
    this.editContent = doc.content ?? '';
    this.errorMessage = '';
  }

  cancelEdit(): void {
    this.editingId = null;
  }

  saveEdit(doc: ArtifactDocument): void {
    if (this.busy || !this.editTitle.trim()) {
      return;
    }
    this.busy = true;
    this.errorMessage = '';
    this.documentService
      .update(this.projectId, this.artifact.id, doc.id, {
        title: this.editTitle.trim(),
        content: this.editContent,
      })
      .subscribe({
        next: (updated) => {
          this.documents = this.documents.map((d) => (d.id === updated.id ? updated : d));
          this.editingId = null;
          this.busy = false;
          this.changed.emit();
          this.cdr.markForCheck();
        },
        error: (err) => {
          this.errorMessage = this.describeError(err, 'Failed to save document.');
          this.busy = false;
          this.cdr.markForCheck();
        },
      });
  }

  remove(doc: ArtifactDocument): void {
    if (this.busy || !confirm(`Remove "${doc.title}" from this artifact?`)) {
      return;
    }
    this.busy = true;
    this.errorMessage = '';
    this.documentService.delete(this.projectId, this.artifact.id, doc.id).subscribe({
      next: () => {
        this.documents = this.documents.filter((d) => d.id !== doc.id);
        this.busy = false;
        this.changed.emit();
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.errorMessage = this.describeError(err, 'Failed to remove document.');
        this.busy = false;
        this.cdr.markForCheck();
      },
    });
  }

  downloadUrl(doc: ArtifactDocument): string {
    return this.documentService.downloadUrl(this.projectId, this.artifact.id, doc.id);
  }

  formatSize(bytes: number | null | undefined): string {
    if (bytes == null) {
      return '';
    }
    if (bytes < 1024) {
      return `${bytes} B`;
    }
    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(1)} KB`;
    }
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }

  private isValidUrl(value: string): boolean {
    try {
      const url = new URL(value.trim());
      return (url.protocol === 'http:' || url.protocol === 'https:') && !!url.hostname;
    } catch {
      return false;
    }
  }

  private describeError(err: unknown, fallback: string): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 413) {
        return 'File is too large (max 20 MB).';
      }
      const message = typeof err.error?.message === 'string' ? err.error.message : '';
      if (message) {
        return `${fallback} ${message}`;
      }
    }
    return fallback;
  }
}
