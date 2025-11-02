package dev.mokenye.Compulynx.Services;

import com.opencsv.CSVWriter;
import dev.mokenye.Compulynx.utilities.ExcelToCSVHandler;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.model.SharedStrings;
import org.apache.poi.xssf.model.StylesTable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.util.Iterator;
import java.util.logging.Logger;

@Service
public class ExcelToCSVService {
    private static final Logger LOGGER = Logger.getLogger(ExcelToCSVService.class.getName());
    private static final String BASE_CSV_PATH = "C:\\var\\log\\applications\\API\\dataprocessing\\";
    private static final String DEFAULT_CSV_NAME = "students_processed.csv";


    public String convertExcelToCsv(MultipartFile file) throws Exception {
        long startTime = System.currentTimeMillis();
        String csvPath = BASE_CSV_PATH + DEFAULT_CSV_NAME;
        File csvFile = new File(csvPath);

        // Ensure directory exists
        if (!csvFile.getParentFile().exists() && !csvFile.getParentFile().mkdirs()) {
            throw new IOException("Failed to create directory: " + csvFile.getParentFile().getAbsolutePath());
        }

        // Use a temporary file for OPCPackage creation
        File tempFile = File.createTempFile("upload", ".xlsx");
        file.transferTo(tempFile);

        try (
                OPCPackage pkg = OPCPackage.open(tempFile); // OPCPackage is AutoCloseable
                BufferedWriter bufferedWriter = new BufferedWriter(new FileWriter(csvPath));
                CSVWriter csvWriter = new CSVWriter(bufferedWriter) // Guarantees flush() and close()
        ) {
            XSSFReader reader = new XSSFReader(pkg);
            SharedStrings strings = reader.getSharedStringsTable();
            StylesTable stylesTable = reader.getStylesTable();

            ExcelToCSVHandler handler = new ExcelToCSVHandler(csvWriter, strings, stylesTable);
            Iterator<InputStream> sheets = reader.getSheetsData();
            if (sheets.hasNext()) {
                try (InputStream sheetStream = sheets.next()) {
                    handler.processSheet(sheetStream);
                }
            }

        } catch (Exception e) {
            // Log the severe error and rethrow the custom IOException
            LOGGER.severe("Error processing Excel file: " + e.getMessage());
            throw new IOException("Error during Excel streaming conversion.", e);

        } finally {
            if (tempFile.exists() && !tempFile.delete()) {
                LOGGER.warning("Could not delete temporary file: " + tempFile.getAbsolutePath());
            }
        }
        long endTime = System.currentTimeMillis();
        long durationMs = endTime - startTime;

        double durationMins = durationMs / (1000.0 * 60.0);

        System.out.println("Conversion Time: " + durationMins + " minutes");
        return csvPath;
    }
}
