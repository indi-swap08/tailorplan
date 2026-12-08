import { documentTemplate } from './document-templates';

describe('documentTemplate', () => {
  it('builds a type-specific skeleton headed by the artifact title', () => {
    const content = documentTemplate('PROJECT_CHARTER', 'Project Charter');
    expect(content.startsWith('# Project Charter')).toBe(true);
    expect(content).toContain('## Measurable Objectives & Success Criteria');
  });

  it('falls back to a generic skeleton for custom artifacts', () => {
    const content = documentTemplate('CUSTOM', 'Quality Plan');
    expect(content).toContain('# Quality Plan');
    expect(content).toContain('## Purpose');
    expect(content).toContain('## Open Questions');
  });
});
