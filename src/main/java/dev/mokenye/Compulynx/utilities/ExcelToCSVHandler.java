package dev.mokenye.Compulynx.utilities;

import com.opencsv.CSVWriter;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.model.SharedStrings;
import org.apache.poi.xssf.model.StylesTable;
import org.apache.poi.xssf.usermodel.XSSFComment;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.XMLReaderFactory;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ExcelToCSVHandler implements XSSFSheetXMLHandler.SheetContentsHandler {
    private final CSVWriter csvWriter;
    private final List<String> currentCsvRow = new ArrayList<>();
    private final StylesTable stylesTable;
    // We need access to SharedStringsTable for string cells
    private final SharedStrings sharedStringsTable;
    private int scoreColumnIndex = -1;
    private int dateColumnIndex = -1;
    private int currentRowNum;
    private int currentCol;

    // Constructor should receive the writer and any necessary constants
    public ExcelToCSVHandler(CSVWriter writer, SharedStrings strings, StylesTable styles) throws Exception {
        this.csvWriter = writer;
        //  this.scoreColumnIndex = scoreColIndex;
        // The SAX approach requires the SharedStringsTable to be read separately.
        this.sharedStringsTable = strings;
        this.stylesTable = styles;
        // NOTE: In a complete implementation, you'd pass the actual SharedStringsTable
        // from XSSFReader.getSharedStringsTable() for correctness.
    }

    @Override
    public void startRow(int rowNum) {
        // Called when a new <row> element starts
        currentRowNum = rowNum;
        currentCol = 0;
        currentCsvRow.clear(); // <-- This is the one and only place this should happen
    }

    @Override
    public void endRow(int rowNum) {
        if (currentRowNum >= 0) {
            while (currentCsvRow.size() < 6) {
                currentCsvRow.add("");
            }
            csvWriter.writeNext(currentCsvRow.toArray(new String[0]));
        }
    }


    @Override
    public void cell(String cellReference, String formattedValue, XSSFComment comment) {
        int actualColIndex = -1;

        // ✅ Parse column index first
        if (cellReference != null) {
            actualColIndex = new CellReference(cellReference).getCol();
        }

        // ✅ Skip invalid columns
        if (actualColIndex < 0 || actualColIndex >= 6) {
            return;
        }

        // ✅ Detect column indexes from header row
        if (currentRowNum == 0) {
            String header = formattedValue.trim().toLowerCase();
            if (header.contains("score")) {
                scoreColumnIndex = actualColIndex;
            } else if (header.contains("dob") || header.contains("date")) {
                dateColumnIndex = actualColIndex;
            }
        }

        String finalValue = formattedValue;

        // ✅ Apply date formatting only if column matches
        if (actualColIndex == dateColumnIndex && currentRowNum > 0) {
            if ("#####".equals(formattedValue.trim())) {
                finalValue = "Invalid Date";
            } else {
                try {
                    // Try parsing as Excel numeric date
                    double excelDate = Double.parseDouble(formattedValue);
                    Date javaDate = DateUtil.getJavaDate(excelDate);
                    finalValue = new SimpleDateFormat("dd-MM-yyyy").format(javaDate);
                } catch (NumberFormatException e) {
                    // Try parsing as string date
                    try {
                        Date parsedDate = new SimpleDateFormat("dd-MM-yyyy").parse(formattedValue);
                        finalValue = new SimpleDateFormat("dd-MM-yyyy").format(parsedDate);
                    } catch (Exception ex) {
                        finalValue = formattedValue;
                    }
                }
            }
        }

        // ✅ Ensure row is padded
        while (currentCsvRow.size() <= actualColIndex) {
            currentCsvRow.add("");
        }

        currentCsvRow.set(actualColIndex, finalValue);
    }


    @Override
    public void headerFooter(String text, boolean isHeader, String tagName) {
    }

    @Override
    public void endSheet() {
    }


    public void processSheet(InputStream sheetInputStream) throws Exception {
        XMLReader xmlReader = XMLReaderFactory.createXMLReader();

        if (!(this instanceof XSSFSheetXMLHandler.SheetContentsHandler)) {
            throw new IllegalStateException("ExcelToCsvHandler must implement XSSFSheetXMLHandler.SheetContentsHandler");
        }

        XSSFSheetXMLHandler handler = new XSSFSheetXMLHandler(
                this.stylesTable,
                this.sharedStringsTable,
                this,
                new DataFormatter(),
                false
        );

        xmlReader.setContentHandler(handler);
        xmlReader.parse(new InputSource(sheetInputStream));
    }


}
