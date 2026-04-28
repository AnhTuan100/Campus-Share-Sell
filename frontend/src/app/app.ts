import { Component, signal } from '@angular/core';
import { TrangChu } from "./trang-chu/trang-chu";

@Component({
  selector: 'app-root',
  imports: [TrangChu],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly title = signal('frontend');
}
