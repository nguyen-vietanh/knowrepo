package com.knowrepo.knowledgetemplate;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface KnowledgeTemplateRepository extends MongoRepository<KnowledgeTemplate, String> {

	List<KnowledgeTemplate> findAllByOrderByCreatedAtDesc();
}
