package com.knowrepo.knowledgeset;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface KnowledgeSetRepository extends MongoRepository<KnowledgeSet, String> {
	List<KnowledgeSet> findByTemplateIdOrderByCreatedAtDesc(String templateId);

	void deleteByTemplateId(String templateId);
}
