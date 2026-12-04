import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthenticationRequest } from 'src/app/services/models';
import { AuthenticationControllerService } from 'src/app/services/services';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {
  isLoading = false;
  errorMessage = '';

  validateForm: FormGroup = this.fb.group({
    userName: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
    remember: [true]
  });

  constructor(
    public fb: FormBuilder,
    public router: Router,
    public authService: AuthenticationControllerService
  ) {}

  ngOnInit(): void {}

  fillDemo(email: string, password: string): void {
    this.errorMessage = '';
    this.validateForm.patchValue({
      userName: email,
      password: password
    });
  }

  submitForm(): void {
    this.errorMessage = '';
    if (this.validateForm.valid) {
      this.isLoading = true;
      const authReq: AuthenticationRequest = {
        email: this.validateForm.value.userName.trim(),
        password: this.validateForm.value.password
      };
      this.authService.authenticate({
        body: authReq
      }).subscribe({
        next: (res) => {
          this.isLoading = false;
          localStorage.setItem('token', res.token as string);
          localStorage.setItem('id', res.id as unknown as string);
          localStorage.setItem('authority', res.authority as string);
          this.router.navigate(['/dashboard/home']);
        },
        error: (err) => {
          this.isLoading = false;
          this.errorMessage = err?.error?.message || 'Invalid email or password. Please try again.';
        }
      });
    } else {
      Object.values(this.validateForm.controls).forEach(control => {
        if (control.invalid) {
          control.markAsDirty();
          control.updateValueAndValidity({ onlySelf: true });
        }
      });
    }
  }
}
