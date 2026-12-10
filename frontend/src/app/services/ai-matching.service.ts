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
}
