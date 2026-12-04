import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { RegisterRequest } from 'src/app/services/models/register-request';
import { AuthenticationControllerService } from 'src/app/services/services';

@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.css']
})
export class RegisterComponent implements OnInit {
  isLoading = false;
  errorMessage = '';

  validateForm = this.fb.group({
    firstName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(50)]],
    lastName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(50)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]],
    phoneNumber: ['', [Validators.required, Validators.pattern(/^[+]?[0-9\s\-()]{7,20}$/)]]
  });

  constructor(
    public fb: FormBuilder,
    public router: Router,
    public authService: AuthenticationControllerService
  ) {}

  ngOnInit(): void {}

  submitForm(): void {
    this.errorMessage = '';
    if (this.validateForm.valid) {
      this.isLoading = true;
      const registerRequest: RegisterRequest = {
        firstname: this.validateForm.value.firstName.trim(),
        lastname: this.validateForm.value.lastName.trim(),
        email: this.validateForm.value.email.trim(),
        password: this.validateForm.value.password,
        phone: this.validateForm.value.phoneNumber.trim()
      };
      this.authService.registerRecruiter({
        body: registerRequest
      }).subscribe({
        next: () => {
          this.isLoading = false;
          this.validateForm.reset();
          this.router.navigate(['/login']);
        },
        error: (err) => {
          this.isLoading = false;
          this.errorMessage = err?.error?.message || 'An account with this email already exists.';
        }
      });
    } else {
      Object.values(this.validateForm.controls).forEach(control => {
        if (control.invalid) {
          control.markAsDirty();
          control.markAsTouched();
          control.updateValueAndValidity({ onlySelf: true });
        }
      });
    }
  }
}
