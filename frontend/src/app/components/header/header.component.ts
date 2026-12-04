import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css']
})
export class HeaderComponent implements OnInit {

  constructor(private router: Router) { }

  ngOnInit(): void {
  }

  goToServices(event: Event): void {
    event.preventDefault();
    if (this.router.url.startsWith('/home')) {
      document.getElementById('services')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    } else {
      this.router.navigate(['/home'], { fragment: 'services' }).then(() => {
        setTimeout(() => {
          document.getElementById('services')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }, 100);
      });
    }
  }

}
