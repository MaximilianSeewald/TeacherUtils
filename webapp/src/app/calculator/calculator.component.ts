import { Component } from '@angular/core';
import {NgIf} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {MatIcon} from '@angular/material/icon';
import { CalculatorService } from '../services/calculator.service';

@Component({
  selector: 'app-calculator',
  imports: [
    NgIf,
    FormsModule,
    MatIcon
  ],
  templateUrl: './calculator.component.html',
  standalone: true,
  styleUrl: './calculator.component.css'
})
export class CalculatorComponent {

  points: number = 0;
  fileName: string = '';
  message: string = '';
  file: File | null = null;

  constructor(private calculatorService: CalculatorService) {}

  onFileSelected(event: any) {
    const file: File = event.target.files[0];

    if (file) {
      this.fileName = file.name;
      this.file = file;
    }
  }

  onGenerateHTML() {
    this.generateGrades('html');
  }

  onGenerateCSV() {
    this.generateGrades('csv');
  }

  private generateGrades(format: 'html' | 'csv') {
    if (!this.fileName) {
      this.message = "Please select a file first!";
      return;
    }
    if(this.file != null) {
      const request = format === 'html'
        ? this.calculatorService.generateHTML(this.file, this.points)
        : this.calculatorService.generateCSV(this.file, this.points);

      request.subscribe(
        (response) => {
          const contentType = format === 'html' ? 'text/html;charset=utf-8' : 'text/csv;charset=utf-8';
          const extension = format === 'html' ? 'html' : 'csv';
          const blob = new Blob([response], { type: contentType });
          const link = document.createElement('a');
          link.href = window.URL.createObjectURL(blob);
          link.download = `grades.${extension}`;
          link.click();
        },
        (error) => {
          this.message = 'Error calculating grades';
          console.log(error)
        }
      );
    }

  }
}

