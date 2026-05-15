import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../environments/environment';

function resolveApiUrl(apiUrl: string): string {
  if (/^https?:\/\//i.test(apiUrl)) {
    return apiUrl.replace(/\/$/, '');
  }
  const normalized = apiUrl.replace(/^\/+|\/+$/g, '');
  return `${window.location.origin}/${normalized}`;
}

@Injectable({ providedIn: 'root' })
export class CalculatorService {
  private readonly apiUrl = resolveApiUrl(environment.apiUrl);

  constructor(private http: HttpClient) {}

  generateHTML(file: File, points: number): Observable<Blob> {
    const formData = new FormData();
    formData.append('file', file, file.name);
    formData.append('points', points.toString());
    return this.http.post(`${this.apiUrl}/generateHTML`, formData, { responseType: 'blob' });
  }

  generateCSV(file: File, points: number): Observable<Blob> {
    const formData = new FormData();
    formData.append('file', file, file.name);
    formData.append('points', points.toString());
    return this.http.post(`${this.apiUrl}/generateCSV`, formData, { responseType: 'blob' });
  }
}
