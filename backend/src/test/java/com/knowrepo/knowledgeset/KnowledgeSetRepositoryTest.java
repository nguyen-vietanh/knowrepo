package com.knowrepo.knowledgeset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;
import static org.springframework.data.mongodb.core.query.Update.update;

import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

import org.bson.Document;
import org.bson.types.ObjectId;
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
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;

@DataMongoTest
@Import({ TestcontainersConfiguration.class, MongoAuditingConfig.class })
class KnowledgeSetRepositoryTest {

	private static final String TEMPLATE_A = new ObjectId().toHexString();
	private static final String TEMPLATE_B = new ObjectId().toHexString();

	@Autowired
	private KnowledgeSetRepository repository;

	@Autowired
	private MongoTemplate mongoTemplate;

	@BeforeEach
	void clearCollection() {
		repository.deleteAll();
	}

	@Test
	void fieldsAndContentTemplateRoundTrip() {
		KnowledgeSet set = setOf(TEMPLATE_A, "Phones");
		set.setFields(List.of(
				new KnowledgeField("name", "Tên sản phẩm", KnowledgeFieldType.TEXT, true),
				new KnowledgeField("price", "Giá (VNĐ)", KnowledgeFieldType.NUMBER, false)));
		set.setContentTemplate("Sản phẩm {{name}} có giá {{price}} đồng.");

		KnowledgeSet found = repository.findById(repository.save(set).getId()).orElseThrow();

		assertThat(found.getFields()).isEqualTo(set.getFields());
		assertThat(found.getContentTemplate()).isEqualTo("Sản phẩm {{name}} có giá {{price}} đồng.");
	}

	@Test
	void templateIdIsStoredAsObjectId() {
		KnowledgeSet saved = repository.save(setOf(TEMPLATE_A, "Phones"));

		Document raw = mongoTemplate.getCollection("knowledge_sets")
				.find(new Document("_id", new ObjectId(saved.getId())))
				.first();

		assertThat(raw.get("templateId")).isEqualTo(new ObjectId(TEMPLATE_A));
	}

	@Test
	void findByTemplateIdReturnsOnlyThatTemplateNewestFirst() {
		saveCreatedAt(setOf(TEMPLATE_A, "Older"), Instant.parse("2026-01-01T00:00:00Z"));
		saveCreatedAt(setOf(TEMPLATE_B, "Other template"), Instant.parse("2026-01-02T00:00:00Z"));
		saveCreatedAt(setOf(TEMPLATE_A, "Newer"), Instant.parse("2026-01-03T00:00:00Z"));

		assertThat(repository.findByTemplateIdOrderByCreatedAtDesc(TEMPLATE_A))
				.extracting(KnowledgeSet::getName)
				.containsExactly("Newer", "Older");
	}

	@Test
	void deleteByTemplateIdKeepsOtherTemplates() {
		repository.save(setOf(TEMPLATE_A, "Phones"));
		repository.save(setOf(TEMPLATE_B, "Laptops"));

		repository.deleteByTemplateId(TEMPLATE_A);

		assertThat(repository.findAll())
				.extracting(KnowledgeSet::getName)
				.containsExactly("Laptops");
	}

	@Test
	void templateIdIndexExists() {
		assertThat(MongoIndexes.keysOf(mongoTemplate, KnowledgeSet.class))
				.contains("templateId:ASC,createdAt:DESC");
	}

	@Test
	void setNameFillsSearchText() {
		KnowledgeSet set = new KnowledgeSet();

		set.setName("Điện Thoại");

		assertThat(set.getSearchText()).isEqualTo("dien thoai");
	}

	@Test
	void templateIdUpdatedAtIndexExists() {
		assertThat(MongoIndexes.keysOf(mongoTemplate, KnowledgeSet.class))
			.contains("templateId:ASC,updatedAt:DESC,_id:DESC");
	}

	@Test
	void searchRegexStaysInsideTemplate() {
		repository.save(setOf(TEMPLATE_A, "Điện thoại"));
		repository.save(setOf(TEMPLATE_B, "Điện thoại"));

		Page<KnowledgeSet> page = repository.findByTemplateIdAndSearchTextRegex(TEMPLATE_A, Pattern.quote("dien"), PageRequest.of(0, 10));

		assertThat(page.getContent())
			.extracting(KnowledgeSet::getTemplateId)
			.containsExactly(TEMPLATE_A);
	}

	private KnowledgeSet setOf(String templateId, String name) {
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateId);
		set.setName(name);
		return set;
	}

	private void saveCreatedAt(KnowledgeSet set, Instant createdAt) {
		String id = repository.save(set).getId();
		mongoTemplate.updateFirst(query(where("_id").is(id)), update("createdAt", createdAt),
				KnowledgeSet.class);
	}

}
