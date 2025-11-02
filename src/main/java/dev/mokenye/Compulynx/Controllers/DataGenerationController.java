package dev.mokenye.Compulynx.Controllers;

import dev.mokenye.Compulynx.Entities.Student;
import dev.mokenye.Compulynx.Services.CSVtoDBService;
import dev.mokenye.Compulynx.Services.DataGenerationService;
import dev.mokenye.Compulynx.Services.ExcelToCSVService;
import dev.mokenye.Compulynx.Services.ReportsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@RestController
@CrossOrigin(origins = "http://localhost:4200")
public class DataGenerationController {
    private final DataGenerationService dataGenerationService;
    private final CSVtoDBService csVtoDBService;
    private final ReportsService reportsService;
    private final ExcelToCSVService excelToCsvService;


    public DataGenerationController(
            DataGenerationService dataGenerationService,
            ExcelToCSVService excelToCsvService,
            CSVtoDBService csVtoDBService,
            ReportsService reportsService1
    ) {
        this.dataGenerationService = dataGenerationService;
        this.excelToCsvService = excelToCsvService;
        this.csVtoDBService = csVtoDBService;
        this.reportsService = reportsService1;
    }


    @GetMapping("/generate-excela")
    public ResponseEntity<String> generateAndExcel(@RequestParam(defaultValue = "1000") int count) throws IOException {


        String filePath = dataGenerationService.generateExcel(count);


        return ResponseEntity.ok("Excel file generated at: " + filePath);
    }


    @PostMapping("/process-excel")
    public ResponseEntity<String> processExcel(@RequestParam("file") MultipartFile file) {
        try {
            String path = excelToCsvService.convertExcelToCsv(file);
            return ResponseEntity.ok("CSV saved at: " + path);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/upload-csv")
    public ResponseEntity<String> uploadCsvToDb(
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("Please select a file to upload.");
        }

        try {
            int count = csVtoDBService.saveStudentsFromCsv(file);
            return ResponseEntity.ok("Successfully inserted " + count + " student records.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error during CSV upload: " + e.getMessage());
        }
    }

    @GetMapping("/report/students")
    public ResponseEntity<Page<Student>> getStudents(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String className,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "studentId") String sortBy) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));
        Page<Student> studentsPage = reportsService.getStudentsReport(
                studentId,
                className,
                pageable
        );

        return ResponseEntity.ok(studentsPage);
    }

    @GetMapping("/report/excel")
    public ResponseEntity<byte[]> generateExcel(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String className) throws IOException {
        byte[] excelBytes = reportsService.generateExcel(studentId, className);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "students_excel.xlsx");
        headers.setContentLength(excelBytes.length);

        return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
    }

    @GetMapping("/report/pdf")
    public ResponseEntity<byte[]> generatePDF(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String className) throws IOException {

        byte[] excelBytes = reportsService.generatePDF(studentId, className);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "students_excel.xlsx");
        headers.setContentLength(excelBytes.length);

        return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
    }

    @GetMapping("/report/csv")
    public ResponseEntity<byte[]> generateCSV(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String className) throws IOException {

        byte[] excelBytes = reportsService.generateCSV(studentId, className);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "students_excel.xlsx");
        headers.setContentLength(excelBytes.length);

        return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
    }
}
