import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiConfiguration } from './api-configuration';

export interface ResumeMatchResult {
  score: number;
  matchLevel: string;
  matchedSkills: string[];
  missingSkills: string[];
  summary: string;
  engine: string;
  extractedEmail?: string;
  extractedPhone?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AiMatchingService {

  constructor(private http: HttpClient, private config: ApiConfiguration) {}

  matchApplication(applicationId: number): Observable<ResumeMatchResult> {
    return this.http.get<ResumeMatchResult>(`${this.config.rootUrl}/api/ai/matchApplication/${applicationId}`);
  }

  matchUploadedCvToJob(jobId: number, file: File, description?: string): Observable<ResumeMatchResult> {
    const formData = new FormData();
    formData.append('file', file);
    if (description) {
      formData.append('description', description);
    }
    return this.http.post<ResumeMatchResult>(`${this.config.rootUrl}/api/ai/matchJob/${jobId}`, formData);
  }

  submitApplicationWithPdfs(candidateId: number, jobId: number, cvFile: File, coverLetterFile: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', cvFile);
    formData.append('coverLetter', coverLetterFile);
    formData.append('description', 'PDF Cover Letter attached');
    return this.http.post(`${this.config.rootUrl}/api/applications/addApplication/${candidateId}/${jobId}`, formData);
  }

  getCoverLetterPdf(applicationId: number): Observable<Blob> {
    return this.http.get(`${this.config.rootUrl}/api/applications/getCoverLetter/${applicationId}`, {
      responseType: 'blob'
    });
  }
}
