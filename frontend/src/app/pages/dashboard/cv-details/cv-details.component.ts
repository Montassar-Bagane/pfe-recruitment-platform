import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { ApplicationControllerService } from 'src/app/services/services';
import { AiMatchingService } from 'src/app/services/ai-matching.service';

@Component({
  selector: 'app-cv-details',
  templateUrl: './cv-details.component.html',
  styleUrls: ['./cv-details.component.css']
})
export class CvDetailsComponent implements OnInit {
  pdfFileUrl: any;

  constructor(
    private route: ActivatedRoute,
    private applicationService: ApplicationControllerService,
    private aiMatchingService: AiMatchingService
  ) {}

  afterLoadComplete(event: any) {}

  ngOnInit(): void {
    const id = this.route.snapshot.params['id'];
    const docType = this.route.snapshot.queryParams['type'];

    const pdf$ = docType === 'cover-letter'
      ? this.aiMatchingService.getCoverLetterPdf(id)
      : this.applicationService.getCv({ id });

    pdf$.subscribe({
      next: (response) => {
        const blob: Blob = new Blob([response], { type: 'application/pdf' });
        this.pdfFileUrl = window.URL.createObjectURL(blob);
      },
      error: (error) => {
        console.log(error);
      }
    });
  }
}
