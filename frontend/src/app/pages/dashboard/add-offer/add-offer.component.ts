import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Job } from 'src/app/services/models';
import { JobControllerService } from 'src/app/services/services';

@Component({
  selector: 'app-add-offer',
  templateUrl: './add-offer.component.html',
  styleUrls: ['./add-offer.component.css']
})
export class AddOfferComponent implements OnInit {
  isSubmitting = false;
  errorMessage = '';

  myForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    title: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    type: ['', Validators.required],
    salary: [null, [Validators.required, Validators.min(1)]],
    unit: ['USD', [Validators.required, Validators.maxLength(20)]],
    timeType: ['year', Validators.required],
    description: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(2000)]]
  });

  constructor(
    private fb: FormBuilder,
    private jobService: JobControllerService,
    private route: Router
  ) {}

  ngOnInit(): void {}

  onSubmit(): void {
    this.errorMessage = '';
    if (this.myForm.valid) {
      this.isSubmitting = true;
      const job: Job = {
        company: this.myForm.value.name.trim(),
        title: this.myForm.value.title.trim(),
        type: this.myForm.value.type,
        salary: String(this.myForm.value.salary),
        unit: this.myForm.value.unit.trim(),
        timeType: this.myForm.value.timeType,
        description: this.myForm.value.description.trim()
      };
      this.jobService.addJob({
        idrecruiter: localStorage.getItem('id') as unknown as number,
        body: job
      }).subscribe({
        next: () => {
          this.isSubmitting = false;
          this.route.navigate(['/dashboard/my-offer']);
        },
        error: (err) => {
          this.isSubmitting = false;
          this.errorMessage = err?.error?.message || 'Failed to publish job offer. Please check your inputs.';
        }
      });
    } else {
      Object.values(this.myForm.controls).forEach(control => {
        control.markAsDirty();
        control.markAsTouched();
        control.updateValueAndValidity({ onlySelf: true });
      });
    }
  }
}
