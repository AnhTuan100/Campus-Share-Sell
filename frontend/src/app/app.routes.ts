import { Routes } from '@angular/router';
import { TrangChu } from './trang-chu/trang-chu';
import { SanPhamList } from './san-pham-list/san-pham-list';
import { SanPhamDetail } from './san-pham-detail/san-pham-detail';

export const routes: Routes = [
    { path: '', component: TrangChu }, // Trang chủ
    { path: 'san-pham/:id', component: SanPhamDetail }, // Trang chi tiết
    { path: 'danh-muc/:id', component: SanPhamList } // Lọc theo danh mục
];
