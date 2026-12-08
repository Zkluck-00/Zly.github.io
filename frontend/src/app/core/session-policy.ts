// A 401 on an ordinary business endpoint is not sufficient to expire a session.
export type SessionState = 'valid' | 'invalid' | 'unknown';
export function shouldCheckSession(status: number, sentToken: string, currentToken: string | null): boolean {
  return status === 401 && sentToken === currentToken;
}
export function sessionStateForProbeError(status: number): SessionState {
  return status === 401 ? 'invalid' : 'unknown';
}
export function shouldExpireSession(state: SessionState, sentToken: string, currentToken: string | null): boolean {
  return state === 'invalid' && sentToken === currentToken;
}
