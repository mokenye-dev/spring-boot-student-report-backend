package dev.mokenye.Compulynx.Services;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import dev.mokenye.Compulynx.Entities.Student;
import dev.mokenye.Compulynx.Repos.StudentRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.Reader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CSVtoDBService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final int SCORE_BONUS = 5;
    @Autowired
    private StudentRepository studentRepository;

    @Transactional
    public int saveStudentsFromCsv(MultipartFile file) throws Exception {
        long startTime = System.currentTimeMillis();
        List<Student> studentsToSave = new ArrayList<>();
        int recordsSaved = 0;

        try (Reader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
            CSVReader csvReader = new CSVReaderBuilder(reader).build();
            Map<String, Integer> columnMap = getColumnMap(csvReader);

            String[] nextRecord;
            while ((nextRecord = csvReader.readNext()) != null) {
                if (nextRecord.length < 6) continue;
                Student student = mapCsvRecordToStudent(nextRecord, columnMap);
                student.setScore(student.getScore() + SCORE_BONUS);

                studentsToSave.add(student);
                if (studentsToSave.size() >= 5000) {
                    studentRepository.saveAll(studentsToSave);
                    studentsToSave.clear();
                    recordsSaved += 5000;
                }
            }

            if (!studentsToSave.isEmpty()) {
                studentRepository.saveAll(studentsToSave);
                recordsSaved += studentsToSave.size();
            }

        } catch (Exception e) {
            throw new Exception("Failed to read or save CSV data.", e);
        }
        long endTime = System.currentTimeMillis();
        long durationMs = endTime - startTime;

        double durationMins = durationMs / (1000.0 * 60.0);

        System.out.println("Saving data to DB Time: " + durationMins + " minutes");
        return recordsSaved;
    }

    private Student mapCsvRecordToStudent(String[] record, Map<String, Integer> columnMap) {
        Student student = new Student();
        int studentIdIdx = columnMap.get("studentid");
        int firstNameIdx = columnMap.get("firstname");
        int lastNameIdx = columnMap.get("lastname");
        int dobIdx = columnMap.get("dob");
        int classIdx = columnMap.get("class");
        int scoreIdx = columnMap.get("score");

        student.setStudentId(Long.parseLong(record[studentIdIdx].trim()));


        student.setFirstName(record[firstNameIdx].trim());
        student.setLastName(record[lastNameIdx].trim());


        student.setDateOfBirth(LocalDate.parse(record[dobIdx].trim(), DATE_FORMATTER));

        student.setClassName(record[classIdx].trim());

        student.setScore(Integer.parseInt(record[scoreIdx].trim()));

        return student;
    }

    private Map<String, Integer> getColumnMap(CSVReader csvReader) throws Exception {
        String[] header = csvReader.readNext();
        if (header == null) {
            throw new IllegalArgumentException("CSV file is empty and has no header.");
        }

        Map<String, Integer> columnMap = new HashMap<>();
        for (int i = 0; i < header.length; i++) {
            columnMap.put(header[i].trim().toLowerCase(), i);
        }
        return columnMap;
    }
}
