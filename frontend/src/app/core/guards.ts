import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService); const router = inject(Router);
  if (auth.authenticated) return true;
  return router.createUrlTree(['/login']);
};
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService); const router = inject(Router);
  if (auth.authenticated && auth.isAdmin) return true;
  return router.createUrlTree(['/app']);
};

export const sellGuard:CanActivateFn=()=>{const auth=inject(AuthService);return auth.authenticated&&auth.canSell?true:inject(Router).createUrlTree(['/app']);};
export const stockGuard:CanActivateFn=()=>{const auth=inject(AuthService);return auth.authenticated&&auth.canStock?true:inject(Router).createUrlTree(['/app']);};
