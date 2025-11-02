package dev.mokenye.Compulynx.Repos;

import dev.mokenye.Compulynx.Entities.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.stream.Stream;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Page<Student> findByStudentId(Long studentId, Pageable pageable);

    Page<Student> findByClassName(String className, Pageable pageable);

    Page<Student> findByStudentIdAndClassName(Long studentId, String className, Pageable pageable);

    @Query("SELECT s FROM Student s")
    Stream<Student> streamAllStudents();

    @Query("SELECT s FROM Student s WHERE (:studentId IS NULL OR s.studentId = :studentId) AND " +
            // Condition 2: If :className is NULL or empty, include all, OR s.className must match
            "(:className IS NULL OR :className = '' OR s.className = :className)")
    Page<Student> findByDynamicFilters(
            @Param("studentId") Long studentId,
            @Param("className") String className,
            Pageable pageable);

    @Query("SELECT s FROM Student s WHERE " +
            "(:studentId IS NULL OR s.studentId = :studentId) AND " +
            "(:className IS NULL OR :className = '' OR s.className = :className)")
    List<Student> findAllByDynamicFilters(
            @Param("studentId") Long studentId,
            @Param("className") String className);
}
