package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, UUID> {
    List<Classroom> findByTeacher(User teacher);
}
