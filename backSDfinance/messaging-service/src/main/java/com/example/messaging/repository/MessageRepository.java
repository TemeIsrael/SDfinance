package com.example.messaging.repository;

import com.example.messaging.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByDiscussionIdOrderBySentAtAsc(Long discussionId);

    long countByDiscussionId(Long discussionId);
}
