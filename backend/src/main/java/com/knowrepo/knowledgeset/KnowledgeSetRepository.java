package com.knowrepo.knowledgeset;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface KnowledgeSetRepository extends MongoRepository<KnowledgeSet, String> {
	List<KnowledgeSet> findByTemplateIdOrderByCreatedAtDesc(String templateId);

	Page<KnowledgeSet> findByTemplateId(String templateId, Pageable pageable);

	Page<KnowledgeSet> findByTemplateIdAndSearchTextRegex(String templateId, String pattern, Pageable pageable);

	void deleteByTemplateId(String templateId);
}
