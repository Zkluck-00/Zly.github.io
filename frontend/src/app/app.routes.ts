import { Routes } from '@angular/router';
import { authGuard, adminGuard, sellGuard, stockGuard } from './core/guards';
import { LoginComponent } from './pages/login.component';
import { ShellComponent } from './shell/shell.component';
import { ReportsComponent } from './business/reports.component';
import { ProductsComponent } from './pages/products.component';
import { SalesComponent } from './pages/sales.component';
import { NewSaleComponent } from './pages/new-sale.component';
import { UsersComponent } from './pages/users.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'app', component: ShellComponent, canActivate: [authGuard], children: [
    { path: '', component: ReportsComponent },
    { path: 'cash', canActivate:[sellGuard], loadComponent:()=>import('./business/cash.component').then(m=>m.CashComponent) },
    { path: 'inventory', canActivate:[stockGuard], loadComponent:()=>import('./business/inventory.component').then(m=>m.InventoryComponent) },
    { path: 'customers', canActivate:[sellGuard], data:{mode:'customers'}, loadComponent:()=>import('./business/directory.component').then(m=>m.DirectoryComponent) },
    { path: 'suppliers', canActivate:[stockGuard], data:{mode:'suppliers'}, loadComponent:()=>import('./business/directory.component').then(m=>m.DirectoryComponent) },
    { path: 'categories', canActivate:[adminGuard], data:{mode:'categories'}, loadComponent:()=>import('./business/directory.component').then(m=>m.DirectoryComponent) },
    { path: 'purchases', canActivate:[stockGuard], data:{mode:'purchases'}, loadComponent:()=>import('./business/orders.component').then(m=>m.OrdersComponent) },
    { path: 'quotes', canActivate:[sellGuard], data:{mode:'quotes'}, loadComponent:()=>import('./business/orders.component').then(m=>m.OrdersComponent) },
    { path: 'returns', canActivate:[adminGuard], loadComponent:()=>import('./business/returns.component').then(m=>m.ReturnsComponent) },
    { path: 'reports', canActivate:[sellGuard], data:{mode:'reports'}, loadComponent:()=>import('./business/reports.component').then(m=>m.ReportsComponent) },
    { path: 'settings', canActivate:[adminGuard], data:{mode:'settings'}, loadComponent:()=>import('./business/admin.component').then(m=>m.AdminComponent) },
    { path: 'audit', canActivate:[adminGuard], data:{mode:'audit'}, loadComponent:()=>import('./business/admin.component').then(m=>m.AdminComponent) },
    { path: 'products', component: ProductsComponent },
    { path: 'sales', component: SalesComponent, canActivate:[sellGuard] },
    { path: 'sales/new', component: NewSaleComponent, canActivate:[sellGuard] },
    { path: 'sales/:id/receipt', canActivate:[sellGuard], loadComponent: () => import('./receipt/receipt.component').then(m => m.ReceiptComponent) },
    { path: 'team', component: UsersComponent, canActivate: [adminGuard] }
  ]},
  { path: '', pathMatch: 'full', redirectTo: 'app' },
  { path: '**', redirectTo: 'app' }
];
