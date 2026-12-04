package com.knowrepo.knowledgetemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;
import static org.springframework.data.mongodb.core.query.Update.update;

import java.time.Instant;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.knowrepo.MongoIndexes;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.config.MongoAuditingConfig;

@DataMongoTest
@Import({ TestcontainersConfiguration.class, MongoAuditingConfig.class })
class KnowledgeTemplateRepositoryTest {

	@Autowired
	private KnowledgeTemplateRepository repository;

	@Autowired
	private MongoTemplate mongoTemplate;

	@BeforeEach
	void clearCollection() {
		repository.deleteAll();
	}

	@Test
	void saveFillsCreatedAtAndUpdatedAt() {
		KnowledgeTemplate saved = repository.save(templateNamed("Products"));

		assertThat(saved.getCreatedAt()).isNotNull();
		assertThat(saved.getUpdatedAt()).isNotNull();
	}

	@Test
	void findAllByOrderByCreatedAtDescReturnsNewestFirst() {
		saveCreatedAt(templateNamed("Older"), Instant.parse("2026-01-01T00:00:00Z"));
		saveCreatedAt(templateNamed("Newer"), Instant.parse("2026-01-02T00:00:00Z"));

		assertThat(repository.findAllByOrderByCreatedAtDesc())
				.extracting(KnowledgeTemplate::getName)
				.containsExactly("Newer", "Older");
	}

	@Test
	void createdAtIndexExists() {
		assertThat(MongoIndexes.keysOf(mongoTemplate, KnowledgeTemplate.class))
				.contains("createdAt:DESC");
	}

	@Test
	void setNameFillsSearchText() {
		assertThat(templateNamed("Sản phẩm").getSearchText()).isEqualTo("san pham");
	}

	@Test
	void findBySearchTextRegexMatchesPartOfName() {
		repository.save(templateNamed("Sản phẩm Công ty"));
		repository.save(templateNamed("Nhân sự"));

		Page<KnowledgeTemplate> page = repository.findBySearchTextRegex(Pattern.quote("pham c"), PageRequest.of(0, 20));

		assertThat(page.getContent())
				.extracting(KnowledgeTemplate::getName)
				.containsExactly("Sản phẩm Công ty");
	}

	@Test
	void regexCharactersMatchLiterally() {
		repository.save(templateNamed("a*b"));
		repository.save(templateNamed("aXXb"));

		Page<KnowledgeTemplate> page = repository.findBySearchTextRegex(Pattern.quote("a*b"), PageRequest.of(0, 20));

		assertThat(page.getContent())
				.extracting(KnowledgeTemplate::getName)
				.containsExactly("a*b");
	}

	@Test
	void updatedAtIndexExists() {
		assertThat(MongoIndexes.keysOf(mongoTemplate, KnowledgeTemplate.class))
				.contains("updatedAt:DESC,_id:DESC");
	}

	private KnowledgeTemplate templateNamed(String name) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName(name);
		return template;
	}

	private void saveCreatedAt(KnowledgeTemplate template, Instant createdAt) {
		String id = repository.save(template).getId();
		mongoTemplate.updateFirst(query(where("_id").is(id)), update("createdAt", createdAt),
				KnowledgeTemplate.class);
	}

}
