import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/**
 * Portada pública con acceso al login e información general del producto.
 */
@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './home.component.html',
  styleUrl: './home.component.scss'
})
export class HomeComponent {
}
