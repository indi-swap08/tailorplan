import { EnumLabelPipe } from './enum-label.pipe';

describe('EnumLabelPipe', () => {
  const pipe = new EnumLabelPipe();

  it('formats snake case enum values', () => {
    expect(pipe.transform('NOT_STARTED')).toBe('Not Started');
    expect(pipe.transform('PROJECT_CHARTER')).toBe('Project Charter');
  });

  it('keeps acronyms and lowercases connector words', () => {
    expect(pipe.transform('WBS_OR_BACKLOG')).toBe('WBS or Backlog');
  });

  it('handles empty values', () => {
    expect(pipe.transform(null)).toBe('');
    expect(pipe.transform(undefined)).toBe('');
  });
});
