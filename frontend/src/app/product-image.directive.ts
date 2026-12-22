import { afterNextRender, Directive, ElementRef, inject } from '@angular/core';

@Directive({
  selector: 'img[productImage]',
  host: { '(error)': 'useFallback()', referrerpolicy: 'no-referrer' },
})
export class ProductImageDirective {
  private readonly image = inject<ElementRef<HTMLImageElement>>(ElementRef).nativeElement;

  constructor() {
    // An SSR image may have failed before Angular attached the error listener.
    afterNextRender(() => {
      if (this.image.complete && !this.image.naturalWidth) this.useFallback();
    });
  }

  useFallback(): void {
    const fallback = '/assets/images/default-product.svg';
    if (this.image.getAttribute('src') !== fallback) {
      this.image.setAttribute('src', fallback);
    }
  }
}
