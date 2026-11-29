import { HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = localStorage.getItem('zly_token');
  const secured = token ? request.clone({ setHeaders: { Authorization: 'Bearer ' + token } }) : request;
  return next(secured).pipe(catchError(error => {
    if (error.status === 401 && !request.url.includes('/auth/login')) {
      localStorage.removeItem('zly_token'); localStorage.removeItem('zly_user');
      window.location.assign('/login');
    }
    return throwError(() => error);
  }));
};
