import { HttpErrorResponse, HttpInterceptorFn, HttpRequest, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, defaultIfEmpty, filter, map, of, switchMap, take, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { ConfigService } from './config.service';
import { shouldCheckSession, sessionStateForProbeError, shouldExpireSession } from './session-policy';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const api = inject(ConfigService).apiUrl.replace(/\/$/, '');
  // Never forward a session token to a different origin or to the public login endpoint.
  if (!request.url.startsWith(api + '/') || request.url === api + '/auth/login') return next(request);
  const auth = inject(AuthService);
  const token = auth.token;
  if (!token) return next(request);
  const secured = request.clone({ setHeaders: { Authorization: 'Bearer ' + token } });
  return next(secured).pipe(catchError(error => {
    if (!shouldCheckSession(error.status, token, auth.token)) return throwError(() => error);
    // Only the identity endpoint may establish that the current session is invalid.
    if (request.url === api + '/auth/me') {
      auth.expireSession(token);
      return throwError(() => error);
    }
    const probe = new HttpRequest('GET', api + '/auth/me', {
      headers: secured.headers.delete('Content-Type'),
    });
    // Use the downstream handler, not HttpClient: no recursive interceptor or retry of a sale.
    return next(probe).pipe(
      filter(event => event instanceof HttpResponse),
      take(1),
      map(() => 'valid' as const),
      defaultIfEmpty('unknown' as const),
      catchError(e => of(sessionStateForProbeError(e.status))),
      switchMap(state => {
        if (shouldExpireSession(state, token, auth.token)) auth.expireSession(token);
        if (state === 'valid' && auth.token === token) {
          return throwError(() => new HttpErrorResponse({ status: 401, statusText: error.statusText,
            url: error.url || request.url, headers: error.headers, error: {
              code: 'MODULE_UNAUTHORIZED', message: 'No se pudo acceder a este módulo. Tu sesión sigue activa. Revisa los permisos o los registros del servidor.'
            } }));
        }
        return throwError(() => error);
      })
    );
  }));
};
