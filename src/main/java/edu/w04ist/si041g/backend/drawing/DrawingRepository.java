package edu.w04ist.si041g.backend.drawing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DrawingRepository extends JpaRepository<Drawing,Long> {
    List<Drawing> findByPostId(Long postId);
    List<Drawing> findAllByPost_IdOrderByCreatedAtAsc(Long postId);
    List<Drawing> findAllByUserId_IdOrderByCreatedAtAsc(Long userId);
    @Query("""
    SELECT d
    FROM Drawing d
    JOIN FETCH d.post p
    WHERE d.userId.id = :userId
      AND d.active = true
      AND p.active = true
""")
    List<Drawing> findActiveByCreatorId(@Param("userId") Long userId);
}
