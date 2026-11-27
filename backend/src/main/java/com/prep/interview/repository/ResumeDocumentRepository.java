package com.prep.interview.repository;

import com.prep.interview.entity.ResumeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResumeDocumentRepository extends JpaRepository<ResumeDocument, UUID> {
    List<ResumeDocument> findByCandidateProfileIdOrderByCreatedAtDesc(UUID candidateProfileId);
    Optional<ResumeDocument> findFirstByFileSha256OrderByCreatedAtDesc(String fileSha256);
}
