import { Routes } from '@angular/router';
import { TrangChu } from './trang-chu/trang-chu';
import { SanPhamDetail } from './san-pham-detail/san-pham-detail';

export const routes: Routes = [
    { path: '', component: TrangChu }, // Trang chủ
    { path: 'san-pham/:id', component: SanPhamDetail } // Trang chi tiết
];
