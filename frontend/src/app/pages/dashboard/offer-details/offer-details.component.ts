import { Component, OnInit } from '@angular/core';
import { NzModalService } from 'ng-zorro-antd/modal';
import { ApplicationControllerService, JobControllerService } from 'src/app/services/services';
import { ApplicationToRecruiterDto, Job } from 'src/app/services/models';
import { ActivatedRoute } from '@angular/router';
import { AiMatchingService, ResumeMatchResult } from 'src/app/services/ai-matching.service';

@Component({
  selector: 'app-offer-details',
  templateUrl: './offer-details.component.html',
  styleUrls: ['./offer-details.component.css']
})
export class OfferDetailsComponent implements OnInit {

  job!: Job;
  listSbmits: ApplicationToRecruiterDto[] = [];

  aiModalVisible = false;
  aiLoading = false;
  aiError = '';
  selectedCandidateName = '';
  aiResult: ResumeMatchResult | null = null;

  constructor(
    private modalService: NzModalService,
    private applicationService: ApplicationControllerService,
    private route: ActivatedRoute,
    private jobService: JobControllerService,
    private aiMatchingService: AiMatchingService
  ) {}

  analyzeCandidate(app: ApplicationToRecruiterDto): void {
    if (!app.id) return;
    this.selectedCandidateName = `${app.firstname || ''} ${app.lastname || ''}`.trim();
    this.aiModalVisible = true;
    this.aiLoading = true;
    this.aiError = '';
    this.aiResult = null;

    this.aiMatchingService.matchApplication(app.id).subscribe({
      next: (res) => {
        this.aiLoading = false;
        this.aiResult = res;
      },
      error: (err) => {
        this.aiLoading = false;
        this.aiError = err?.error?.message || 'Unable to analyze CV right now.';
      }
    });
  }

  closeAiModal(): void {
    this.aiModalVisible = false;
    this.aiResult = null;
  }

  showConfirm(listid: number): void {
    this.modalService.success({
      nzTitle: 'Confirm',
      nzContent: 'Are you sure you want to accept this candidate?',
      nzOkText: 'Accept',
      nzCancelText: 'Cancel',
      nzOkType: 'primary',
      nzOnOk: () => this.applicationService.updateApplicationToAccepted({
        idapplication: listid
      }).subscribe({
        next: () => {
          this.loadApplications();
        }
      })
    });
  }

  showConfirm1(listid: number): void {
    this.modalService.error({
      nzTitle: 'Confirm',
      nzContent: 'Are you sure you want to refuse this candidate?',
      nzOkText: 'Refuse',
      nzCancelText: 'Cancel',
      nzOkType: 'primary',
      nzOkDanger: true,
      nzOnOk: () => this.applicationService.updateApplicationToRefused({
        idapplication: listid
      }).subscribe({
        next: () => {
          this.loadApplications();
        }
      })
    });
  }

  private loadApplications(): void {
    this.applicationService.getApplicationsByJobId({
      JobId: this.route.snapshot.params['id']
    }).subscribe({
      next: (res) => {
        this.listSbmits = res || [];
      }
    });
  }

  ngOnInit(): void {
    this.loadApplications();
    this.jobService.getJobById({
      id: this.route.snapshot.params['id']
    }).subscribe({
      next: (res) => {
        this.job = res;
      }
    });
  }
}
