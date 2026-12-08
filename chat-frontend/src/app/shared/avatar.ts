import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-avatar',
  host: {
    '[style.width.px]': 'size()',
    '[style.height.px]': 'size()',
    '[style.fontSize.px]': 'size() * 0.4',
  },
  template: `
    @if (src()) {
      <img [src]="src()" [alt]="name()" />
    } @else {
      <span>{{ initials() }}</span>
    }
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
      border-radius: 50%;
      overflow: hidden;
      background: linear-gradient(135deg, #7fb6ff, #4f7cff);
      color: #fff;
      font-weight: 600;
      user-select: none;
    }
    img { width: 100%; height: 100%; object-fit: cover; }
  `,
})
export class Avatar {
  name = input<string>('');
  src = input<string | null | undefined>(null);
  size = input<number>(40);

  initials = computed(() => {
    const parts = this.name().trim().split(/\s+/).filter(Boolean);
    if (parts.length === 0) return '?';
    const first = parts[0][0] ?? '';
    const second = parts.length > 1 ? parts[parts.length - 1][0] : '';
    return (first + second).toUpperCase();
  });
}