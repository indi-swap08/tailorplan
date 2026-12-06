import { Pipe, PipeTransform } from '@angular/core';

/**
 * Converts SCREAMING_SNAKE_CASE enum values into human-readable labels,
 * e.g. `NOT_STARTED` -> `Not Started`, `WBS_OR_BACKLOG` -> `WBS or Backlog`.
 */
@Pipe({
  name: 'enumLabel',
  standalone: true,
})
export class EnumLabelPipe implements PipeTransform {
  private static readonly acronyms = new Set(['WBS', 'PM']);
  private static readonly lowerWords = new Set(['OR', 'AND', 'OF']);

  transform(value: string | null | undefined): string {
    if (!value) {
      return '';
    }
    return value
      .split('_')
      .map((word, index) => {
        if (EnumLabelPipe.acronyms.has(word)) {
          return word;
        }
        if (index > 0 && EnumLabelPipe.lowerWords.has(word)) {
          return word.toLowerCase();
        }
        return word.charAt(0) + word.slice(1).toLowerCase();
      })
      .join(' ');
  }
}
