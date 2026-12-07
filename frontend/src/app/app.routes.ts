import { Routes } from '@angular/router';
import { authGuard, adminGuard } from './core/guards';
import { LoginComponent } from './pages/login.component';
import { ShellComponent } from './shell/shell.component';
import { DashboardComponent } from './pages/dashboard.component';
import { ProductsComponent } from './pages/products.component';
import { SalesComponent } from './pages/sales.component';
import { NewSaleComponent } from './pages/new-sale.component';
import { UsersComponent } from './pages/users.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'app', component: ShellComponent, canActivate: [authGuard], children: [
    { path: '', component: DashboardComponent },
    { path: 'products', component: ProductsComponent },
    { path: 'sales', component: SalesComponent },
    { path: 'sales/new', component: NewSaleComponent },
    { path: 'sales/:id/receipt', loadComponent: () => import('./receipt/receipt.component').then(m => m.ReceiptComponent) },
    { path: 'team', component: UsersComponent, canActivate: [adminGuard] }
  ]},
  { path: '', pathMatch: 'full', redirectTo: 'app' },
  { path: '**', redirectTo: 'app' }
];
