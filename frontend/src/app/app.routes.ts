import { Routes } from '@angular/router';
import { TrangChu } from './trang-chu/trang-chu';

export const routes: Routes = [
    { path: '', component: TrangChu },
    { path: 'login', loadComponent: () => import('./login/login').then(module => module.Login) },
    { path: 'register', loadComponent: () => import('./register/register').then(module => module.Register) },
    { path: 'san-pham/:id', loadComponent: () => import('./san-pham-detail/san-pham-detail').then(module => module.SanPhamDetail) },
    { path: 'chat/:phongChatId', loadComponent: () => import('./chat/chat').then(module => module.Chat) },
    { path: 'profile', loadComponent: () => import('./profile/profile').then(module => module.Profile) },
    { path: 'admin', loadComponent: () => import('./admin-dashboard/admin-dashboard').then(module => module.AdminDashboardComponent) }
];
