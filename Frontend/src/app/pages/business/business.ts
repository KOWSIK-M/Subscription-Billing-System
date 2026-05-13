import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-business',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './business.html',
  styleUrl: './business.css'
})
export class BusinessPage {}
