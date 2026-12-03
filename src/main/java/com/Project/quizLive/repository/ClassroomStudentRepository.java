package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.ClassroomStudent;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomStudentRepository extends JpaRepository<ClassroomStudent, UUID> {
    boolean existsByClassroomAndStudent(Classroom classroom, User student);
    List<ClassroomStudent> findByStudent(User student);
    Optional<ClassroomStudent> findByClassroomAndStudent(Classroom classroom, User student);
    boolean existsByClassroom_IdAndStudent_Id(UUID classroomId, UUID studentId);
}
