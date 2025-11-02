package dev.mokenye.Compulynx.Services;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import dev.mokenye.Compulynx.Entities.Student;
import dev.mokenye.Compulynx.Repos.StudentRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;


@Service
public class ReportsService {
    private static final String[] COLUMNS = {"Student ID", "First Name", "Last Name", "DOB", "Class Name", "Score"};
    private final StudentRepository studentRepository;

    public ReportsService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    // Method to handle dynamic Pagination and Filtering/Searching
    public Page<Student> getStudentsReport(
            Long studentId,
            String className,
            Pageable pageable) {
        return studentRepository.findByDynamicFilters(studentId, className, pageable);
    }

    public byte[] generatePDF(Long studentId, String className) throws IOException {
        List<Student> students = getFilteredStudents(studentId, className);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(out);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);
            document.add(new Paragraph("Student Report")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(24)
                    .setBold());

            document.add(new Paragraph("Filtered Records: " + students.size())
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(12)
                    .setMarginBottom(20));
            float[] columnWidths = {60f, 120f, 120f, 80f, 80f, 50f};
            Table table = new Table(columnWidths);
            table.setWidth(UnitValue.createPercentValue(100));
            String[] headers = {"ID", "First Name", "Last Name", "DOB", "Class", "Score"};
            for (String header : headers) {
                table.addHeaderCell(new com.itextpdf.layout.element.Cell()
                        .add(new Paragraph(header))
                        .setBold()
                        .setTextAlignment(TextAlignment.CENTER));
            }
            for (Student student : students) {
                table.addCell(String.valueOf(student.getStudentId()));
                table.addCell(student.getFirstName());
                table.addCell(student.getLastName());
                String dobString = student.getDateOfBirth() != null ? student.getDateOfBirth().toString() : "";
                table.addCell(dobString);
                table.addCell(student.getClassName());
                table.addCell(String.valueOf(student.getScore()));
            }

            document.add(table);
            document.close();

            return out.toByteArray();

        } catch (IOException e) {

            System.err.println("Error generating PDF: " + e.getMessage());
            throw new IOException("Failed to create PDF report file.", e);
        }
    }

    private void writeHeader(Sheet sheet) {
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < COLUMNS.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(COLUMNS[i]);
        }
    }

    public byte[] generateExcel(Long studentId, String className) throws IOException {

        List<Student> students = getFilteredStudents(studentId, className);
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Filtered Students Report");
            writeHeader(sheet);
            CellStyle dateCellStyle = workbook.createCellStyle();
            CreationHelper createHelper = workbook.getCreationHelper();
            dateCellStyle.setDataFormat(
                    createHelper.createDataFormat().getFormat("dd-MM-yyyy"));
            int rowNum = 1;
            for (Student student : students) {
                Row row = sheet.createRow(rowNum++);
                int col = 0;

                row.createCell(col++).setCellValue(student.getStudentId());
                row.createCell(col++).setCellValue(student.getFirstName());
                row.createCell(col++).setCellValue(student.getLastName());

                if (student.getDateOfBirth() != null) {
                    Date dobAsDate = Date.from(
                            student.getDateOfBirth().atStartOfDay(ZoneId.systemDefault()).toInstant()
                    );
                    Cell dobCell = row.createCell(col++);
                    dobCell.setCellValue(dobAsDate);
                    dobCell.setCellStyle(dateCellStyle);
                } else {
                    row.createCell(col++).setCellValue("");
                }

                row.createCell(col++).setCellValue(student.getClassName());
                row.createCell(col).setCellValue(student.getScore());
            }
            workbook.write(out);
            workbook.dispose();

            return out.toByteArray();
        }
    }

    public byte[] generateCSV(Long studentId, String className) {
        List<Student> students = getFilteredStudents(studentId, className);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             PrintWriter writer = new PrintWriter(out, true, StandardCharsets.UTF_8)) {
            String[] headers = {"Student ID", "First Name", "Last Name", "DOB", "Class Name", "Score"};
            writer.println(String.join(",", headers));

            for (Student student : students) {
                String[] data = new String[]{
                        String.valueOf(student.getStudentId()),
                        student.getFirstName(),
                        student.getLastName(),
                        student.getDateOfBirth() != null ? student.getDateOfBirth().toString() : "",
                        student.getClassName(),
                        String.valueOf(student.getScore())
                };
                String formattedLine = formatCsvLine(data);
                writer.println(formattedLine);
            }
            writer.flush();
            return out.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate CSV file.", e);
        }
    }

    private String formatCsvLine(String[] values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            String value = values[i];

            // Check for characters that require quoting
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                // Escape existing double quotes and wrap the whole field in quotes
                sb.append("\"")
                        .append(value.replace("\"", "\"\""))
                        .append("\"");
            } else {
                sb.append(value);
            }
        }
        return sb.toString();
    }

    private List<Student> getFilteredStudents(Long studentId, String className) {
        return studentRepository.findAllByDynamicFilters(studentId, className);
    }
}
