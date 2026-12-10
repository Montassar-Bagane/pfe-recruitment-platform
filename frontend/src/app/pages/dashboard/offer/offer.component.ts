import { Component, OnInit } from '@angular/core';
import { AddApplication$Params } from 'src/app/services/fn/application-controller/add-application';
import { Job } from 'src/app/services/models';
import { ApplicationControllerService, JobControllerService } from 'src/app/services/services';
import { AiMatchingService, ResumeMatchResult } from 'src/app/services/ai-matching.service';

@Component({
  selector: 'app-offer',
  templateUrl: './offer.component.html',
  styleUrls: ['./offer.component.css']
})
export class OfferComponent implements OnInit {
  authority = localStorage.getItem('authority');
  searchtext: any = '';
  jobListings: Job[] = [];
  drawerVisible = false;
  selectedJob: any;
  message: string = '';
  uploadedCV: File | null = null;
  formError: string = '';
  formSuccess: string = '';
  isSubmitting = false;
  aiLoading = false;
  aiResult: ResumeMatchResult | null = null;

  constructor(
    private jobService: JobControllerService,
    private applicationService: ApplicationControllerService,
    private aiMatchingService: AiMatchingService
  ) {}

  ngOnInit(): void {
    this.jobService.getAllJobs().subscribe(jobs => {
      this.jobListings = jobs || [];
    });
  }

  cancelFileSelection(): void {
    this.uploadedCV = null;
    this.aiResult = null;
  }

  openDrawer(job: any): void {
    this.selectedJob = job;
    this.formError = '';
    this.formSuccess = '';
    this.aiResult = null;
    this.drawerVisible = true;
  }

  closeDrawer(): void {
    this.drawerVisible = false;
    this.selectedJob = null;
    this.formError = '';
    this.aiResult = null;
  }

  checkAiFit(): void {
    if (!this.uploadedCV || !this.selectedJob?.id) {
      this.formError = 'Please upload your PDF resume first to run AI Fit Check.';
      return;
    }
    this.formError = '';
    this.aiLoading = true;
    this.aiResult = null;
    this.aiMatchingService.matchUploadedCvToJob(this.selectedJob.id, this.uploadedCV, this.message).subscribe({
      next: (res) => {
        this.aiLoading = false;
        this.aiResult = res;
      },
      error: (err) => {
        this.aiLoading = false;
        this.formError = err?.error?.message || 'Could not analyze PDF resume.';
      }
    });
  }

  onFileChange(event: any): void {
    this.formError = '';
    const file: File = event.target.files?.[0];
    if (!file) {
      return;
    }
    if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
      this.formError = 'Only PDF files are accepted for your CV.';
      this.uploadedCV = null;
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      this.formError = 'CV file size must not exceed 10 MB.';
      this.uploadedCV = null;
      return;
    }
    this.uploadedCV = file;
  }

  submitApplication(): void {
    this.formError = '';
    this.formSuccess = '';

    if (!this.message || this.message.trim().length < 10) {
      this.formError = 'Please write a cover letter of at least 10 characters.';
      return;
    }
    if (!this.uploadedCV) {
      this.formError = 'Please upload your CV (PDF format).';
      return;
    }

    this.isSubmitting = true;
    const requestBody: AddApplication$Params = {
      description: this.message.trim(),
      idcandidate: localStorage.getItem('id') as unknown as number,
      idjob: this.selectedJob.id,
      body: {
        file: this.uploadedCV as File
      }
    };

    this.applicationService.addApplication(requestBody).subscribe({
      next: () => {
        this.isSubmitting = false;
        this.message = '';
        this.uploadedCV = null;
        this.formSuccess = 'Application submitted successfully!';
        setTimeout(() => {
          this.closeDrawer();
          this.formSuccess = '';
        }, 1200);
      },
      error: (err) => {
        this.isSubmitting = false;
        this.formError = err?.error?.message || 'Failed to submit application. Please check your CV and cover letter.';
      }
    });
  }
}
