import { Routes } from '@angular/router';
import { TrangChu } from './trang-chu/trang-chu';
import { SanPhamDetail } from './san-pham-detail/san-pham-detail';
import { Login } from './login/login';
import { Register } from './register/register';
import { Profile } from './profile/profile';
import { Chat } from './chat/chat';
import { AdminDashboardComponent } from './admin-dashboard/admin-dashboard';

export const routes: Routes = [
    { path: '', component: TrangChu },
    { path: 'login', component: Login },
    { path: 'register', component: Register },
    { path: 'san-pham/:id', component: SanPhamDetail },
    { path: 'chat/:phongChatId', component: Chat },
    { path: 'profile', component: Profile },
    { path: 'admin', component: AdminDashboardComponent }
];
