import {
  ChangeDetectorRef,
  Component,
  Input,
  OnChanges,
  SimpleChanges,
  inject,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { HistoryService } from '../../core/services/history.service';
import { ArtifactService } from '../../core/services/artifact.service';
import { HistoryEntryType, ProjectHistoryEntry } from '../../core/models/history.model';
import { ProjectArtifact, ProjectSummary } from '../../core/models/artifact.model';
import { EnumLabelPipe } from '../../shared/pipes/enum-label.pipe';

@Component({
  selector: 'app-project-history',
  standalone: true,
  imports: [DatePipe, EnumLabelPipe],
  templateUrl: './project-history.component.html',
  styleUrl: './project-history.component.css',
})
export class ProjectHistoryComponent implements OnChanges {
  private readonly historyService = inject(HistoryService);
  private readonly artifactService = inject(ArtifactService);
  // The app runs zoneless, so async (HTTP) updates must explicitly request a re-render.
  private readonly cdr = inject(ChangeDetectorRef);

  @Input() project: ProjectSummary | null = null;
  /** Increment to force a reload (e.g. after artifacts, documents or the approach change). */
  @Input() refreshKey = 0;

  readonly commentMaxLength = 2000;
  readonly authorMaxLength = 120;
  readonly entryTypes: HistoryEntryType[] = [
    'COMMENT',
    'PROJECT_CREATED',
    'APPROACH_CHANGED',
    'ARTIFACT_STATUS_CHANGED',
    'ARTIFACT_TAILORING_CHANGED',
    'ARTIFACT_CONTENT_UPDATED',
    'DOCUMENT_ADDED',
    'DOCUMENT_REMOVED',
  ];

  entries: ProjectHistoryEntry[] = [];
  artifacts: ProjectArtifact[] = [];
  loading = false;
  errorMessage = '';

  filterType: HistoryEntryType | '' = '';
  filterArtifactId: number | null = null;

  authorName = '';
  commentArtifactId: number | null = null;
  comment = '';
  posting = false;
  postError = '';

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['project']) {
      const previous = changes['project'].previousValue as ProjectSummary | null | undefined;
      if (previous?.id !== this.project?.id) {
        this.filterType = '';
        this.filterArtifactId = null;
        this.commentArtifactId = null;
        this.comment = '';
        this.postError = '';
      }
    }
    if (changes['project'] || changes['refreshKey']) {
      this.reload();
    }
  }

  reload(): void {
    if (!this.project) {
      this.entries = [];
      this.artifacts = [];
      return;
    }
    const projectId = this.project.id;
    this.loading = true;
    this.errorMessage = '';

    this.historyService
      .getHistory(projectId, {
        entryType: this.filterType || undefined,
        artifactId: this.filterArtifactId ?? undefined,
      })
      .subscribe({
        next: (entries) => {
          if (this.project?.id !== projectId) {
            return;
          }
          this.entries = entries;
          this.loading = false;
          this.cdr.markForCheck();
        },
        error: () => {
          this.errorMessage = 'Unable to load project history.';
          this.loading = false;
          this.cdr.markForCheck();
        },
      });

    this.artifactService.getArtifactsByProject(projectId).subscribe({
      next: (artifacts) => {
        if (this.project?.id !== projectId) {
          return;
        }
        this.artifacts = [...artifacts].sort((a, b) => a.title.localeCompare(b.title));
        this.cdr.markForCheck();
      },
    });
  }

  get hasFilters(): boolean {
    return !!this.filterType || this.filterArtifactId != null;
  }

  onFilterTypeChange(event: Event): void {
    this.filterType = (event.target as HTMLSelectElement).value as HistoryEntryType | '';
    this.reload();
  }

  onFilterArtifactChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.filterArtifactId = value ? Number(value) : null;
    this.reload();
  }

  clearFilters(): void {
    this.filterType = '';
    this.filterArtifactId = null;
    this.reload();
  }

  onAuthorInput(event: Event): void {
    this.authorName = (event.target as HTMLInputElement).value;
  }

  onCommentArtifactChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.commentArtifactId = value ? Number(value) : null;
  }

  onCommentInput(event: Event): void {
    this.comment = (event.target as HTMLTextAreaElement).value;
    if (this.postError && this.comment.trim()) {
      this.postError = '';
    }
  }

  postComment(event?: Event): void {
    event?.preventDefault();
    if (!this.project || this.posting) {
      return;
    }
    const text = this.comment.trim();
    if (!text) {
      this.postError = 'Write a comment first.';
      return;
    }

    this.posting = true;
    this.postError = '';
    const author = this.authorName.trim();
    this.historyService
      .addComment(this.project.id, {
        comment: text,
        authorName: author || undefined,
        artifactId: this.commentArtifactId ?? undefined,
      })
      .subscribe({
        next: () => {
          this.comment = '';
          this.posting = false;
          this.reload();
          this.cdr.markForCheck();
        },
        error: (err) => {
          const message =
            err instanceof HttpErrorResponse && typeof err.error?.message === 'string'
              ? ` ${err.error.message}`
              : '';
          this.postError = `Failed to post comment.${message}`;
          this.posting = false;
          this.cdr.markForCheck();
        },
      });
  }

  hasDiff(entry: ProjectHistoryEntry): boolean {
    return entry.entryType !== 'COMMENT' && (!!entry.previousValue || !!entry.newValue);
  }

  /** Short, readable value for diffs: enum-like values are prettified, long text is truncated. */
  displayValue(value: string | null | undefined): string {
    if (!value) {
      return '—';
    }
    return value.length > 80 ? `${value.slice(0, 79)}…` : value;
  }

  isEnumValue(value: string | null | undefined): boolean {
    return !!value && /^[A-Z][A-Z_]*$/.test(value);
  }
}
