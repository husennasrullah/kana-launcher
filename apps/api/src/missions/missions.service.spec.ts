import { nextStatus, reward } from './missions.service';

describe('Misi harian', () => {
  it('allows retry after parental review', () => {
    expect(nextStatus('OPEN', 'SUBMIT')).toBe('PENDING');
    expect(nextStatus('PENDING', 'RETRY')).toBe('RETRY');
    expect(nextStatus('RETRY', 'SUBMIT')).toBe('PENDING');
    expect(nextStatus('PENDING', 'APPROVE')).toBe('DONE');
  });
  it('protects final decisions', () => {
    expect(nextStatus('OPEN', 'APPROVE')).toBe('DONE');
    expect(() => nextStatus('DONE', 'APPROVE')).toThrow();
    expect(() => nextStatus('DONE', 'RETRY')).toThrow();
    expect(() => nextStatus('PENDING', 'SUBMIT')).toThrow();
  });
  it('never grants a partial bonus or overrides bedtime', () => {
    expect(reward(10, 20, true)).toBe(10);
    expect(reward(15, 20, true)).toBe(0);
    expect(reward(5, 0, false)).toBe(0);
  });
});
