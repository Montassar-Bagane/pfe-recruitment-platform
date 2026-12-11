import { Component, OnInit } from '@angular/core';
import { Job } from 'src/app/services/models';
import { JobControllerService } from 'src/app/services/services';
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
  uploadedCV: File | null = null;
  uploadedCoverLetter: File | null = null;
  formError: string = '';
  formSuccess: string = '';
  isSubmitting = false;
  aiLoading = false;
  aiResult: ResumeMatchResult | null = null;

  constructor(
    private jobService: JobControllerService,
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

  cancelCoverLetterSelection(): void {
    this.uploadedCoverLetter = null;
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

  onFileChange(event: any): void {
    const file = this.validatePdfFile(event, 'CV');
    if (file) {
      this.uploadedCV = file;
    }
  }

  onCoverLetterChange(event: any): void {
    const file = this.validatePdfFile(event, 'Cover Letter');
    if (file) {
      this.uploadedCoverLetter = file;
    }
  }

  private validatePdfFile(event: any, label: string): File | null {
    this.formError = '';
    const file: File = event.target.files?.[0];
    if (!file) {
      return null;
    }
    if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
      this.formError = `Only PDF files are accepted for your ${label}.`;
      return null;
    }
    if (file.size > 10 * 1024 * 1024) {
      this.formError = `${label} file size must not exceed 10 MB.`;
      return null;
    }
    return file;
  }

  checkAiFit(): void {
    if (!this.uploadedCV || !this.selectedJob?.id) {
      this.formError = 'Please upload your PDF resume first to run AI Fit Check.';
      return;
    }
    this.formError = '';
    this.aiLoading = true;
    this.aiResult = null;
    this.aiMatchingService.matchUploadedCvToJob(this.selectedJob.id, this.uploadedCV).subscribe({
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

  submitApplication(): void {
    this.formError = '';
    this.formSuccess = '';

    if (!this.uploadedCoverLetter) {
      this.formError = 'Please upload your Cover Letter (PDF format).';
      return;
    }
    if (!this.uploadedCV) {
      this.formError = 'Please upload your Resume / CV (PDF format).';
      return;
    }

    this.isSubmitting = true;
    const candidateId = Number(localStorage.getItem('id'));

    this.aiMatchingService.submitApplicationWithPdfs(
      candidateId,
      this.selectedJob.id,
      this.uploadedCV,
      this.uploadedCoverLetter
    ).subscribe({
      next: () => {
        this.isSubmitting = false;
        this.uploadedCV = null;
        this.uploadedCoverLetter = null;
        this.formSuccess = 'Application submitted successfully!';
        setTimeout(() => {
          this.closeDrawer();
          this.formSuccess = '';
        }, 1200);
      },
      error: (err) => {
        this.isSubmitting = false;
        this.formError = err?.error?.message || 'Failed to submit application. Please check your PDF files.';
      }
    });
  }
}
