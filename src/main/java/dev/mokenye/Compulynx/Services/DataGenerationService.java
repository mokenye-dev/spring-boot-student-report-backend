package dev.mokenye.Compulynx.Services;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class DataGenerationService {
    private static final List<String> CLASS_OPTIONS = List.of("Class1", "Class2", "Class3", "Class4", "Class5");


    private static final long DATE_START_EPOCH = LocalDate.of(2000, 1, 1).toEpochDay();
    private static final long DATE_END_EPOCH = LocalDate.of(2010, 12, 31).toEpochDay();

    private static final char[] ALPHABET = "abcdefghijklmnopqrstuvwxyz".toCharArray();


    private static final String BASE_FILE_PATH = "C:\\var\\log\\applications\\API\\dataprocessing\\";

    private static final String[] COLUMNS = {"studentId", "firstName", "lastName", "DOB", "class", "score"};

    public String generateExcel(int count) throws IOException {
        long startTime = System.currentTimeMillis();

        String fileName = "students_" + count + ".xlsx";
        String filePath = BASE_FILE_PATH + fileName;
        File file = new File(filePath);
        File parentDir = file.getParentFile();

        // Check if the directory exists and create it if necessary
        if (parentDir != null && !parentDir.exists()) {
            // Creates the directory and any necessary parent directories
            if (!parentDir.mkdirs()) {
                throw new IOException("Failed to create directory path: " + parentDir.getAbsolutePath());
            }
        }


        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100);
             FileOutputStream out = new FileOutputStream(filePath)) {

            Sheet sheet = workbook.createSheet("Students");

            writeHeader(sheet);
            CellStyle dateCellStyle = workbook.createCellStyle();
            CreationHelper createHelper = workbook.getCreationHelper();
            dateCellStyle.setDataFormat(
                    createHelper.createDataFormat().getFormat("dd-MM-yyyy"));

            for (int i = 1; i <= count; i++) {
                LocalDate localDate = randomDate();

                Date dobAsDate = Date.from(
                        localDate.atStartOfDay(ZoneId.systemDefault()).toInstant()
                );
                Row row = sheet.createRow(i);
                int col = 0;

                row.createCell(col++).setCellValue(i); // studentId (int)
                row.createCell(col++).setCellValue(randomString(3, 8)); // firstName (String)
                row.createCell(col++).setCellValue(randomString(3, 8)); // lastName (String)
                Cell dobCell = row.createCell(col++);
                dobCell.setCellValue(dobAsDate);
                dobCell.setCellStyle(dateCellStyle); // DOB
                row.createCell(col++).setCellValue(randomClass()); // class (String)
                row.createCell(col).setCellValue(randomScore());
            }


            /*
            for (int i = 0; i < COLUMNS.length; i++) {
                sheet.autoSizeColumn(i);
            }

             */

            workbook.write(out);
        }
        long endTime = System.currentTimeMillis();
        long durationMs = endTime - startTime;

        double durationMins = durationMs / (1000.0 * 60.0);

        System.out.println("Data Generation Time: " + durationMins + " minutes");
        return filePath;
    }

    private void writeHeader(Sheet sheet) {
        Row header = sheet.createRow(0);
        for (int i = 0; i < COLUMNS.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(COLUMNS[i]);

        }
    }

    private String randomString(int min, int max) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int length = random.nextInt(min, max + 1);
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }


    private LocalDate randomDate() {
        long randomDay = ThreadLocalRandom.current().nextLong(DATE_START_EPOCH, DATE_END_EPOCH);
        return LocalDate.ofEpochDay(randomDay);
    }

    private String randomClass() {
        return CLASS_OPTIONS.get(ThreadLocalRandom.current().nextInt(CLASS_OPTIONS.size()));
    }

    private int randomScore() {
        return ThreadLocalRandom.current().nextInt(55, 76);
    }

}
