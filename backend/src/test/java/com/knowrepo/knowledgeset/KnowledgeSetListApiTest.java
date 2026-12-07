package com.knowrepo.knowledgeset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;
import static org.springframework.data.mongodb.core.query.Update.update;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.time.Instant;
import java.util.List;

import org.assertj.core.api.ObjectArrayAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeSetListApiTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";
	private static final Instant OLDER = Instant.parse("2026-01-01T00:00:00Z");
	private static final Instant NEWER = Instant.parse("2026-01-02T00:00:00Z");

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private MongoTemplate mongoTemplate;

	private String templateId;
	private String otherTemplateId;

	@BeforeEach
	void clearCollectionsAndCreateTemplates() {
		setRepository.deleteAll();
		templateRepository.deleteAll();
		templateId = saveTemplate("Sản phẩm");
		otherTemplateId = saveTemplate("Nhân sự");
	}

	@Test
	void defaultsToNewestUpdatedFirst() {
		saveUpdatedAt(templateId, "A", OLDER);
		saveUpdatedAt(templateId, "B", NEWER);

		assertThat(list(templateId, "")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
			{"content":[{"name":"B"},{"name":"A"}],
			 "page":{"size":20,"number":0,"totalElements":2,"totalPages":1}}
			""");
	}

	@Test
	void sortsByUpdatedAtAscending() {
		saveUpdatedAt(templateId, "A", OLDER);
		saveUpdatedAt(templateId, "B", NEWER);

		namesOf(list(templateId, "sort=updatedAt,asc")).containsExactly("A", "B");
	}

	@Test
	void editedSetMovesToTop() {
		String olderId = saveUpdatedAt(templateId, "A", OLDER);
		saveUpdatedAt(templateId, "B", NEWER);

		mvc.put().uri("/api/knowledge-sets/{id}", olderId).contentType(APPLICATION_JSON)
			.content("{\"name\":\"A\"}")
			.exchange();

		namesOf(list(templateId, "")).containsExactly("A", "B");
	}

	@Test
	void listsOnlySetsOfThatTemplate() {
		saveUpdatedAt(templateId, "Own", OLDER);
		saveUpdatedAt(otherTemplateId, "Other", NEWER);

		namesOf(list(templateId, "")).containsExactly("Own");
	}

	@Test
	void searchIgnoresAccentsAndCase() {
		saveUpdatedAt(templateId, "Điện thoại", OLDER);
		saveUpdatedAt(templateId, "Máy tính", NEWER);

		namesOf(list(templateId, "q=DIEN THOAI")).containsExactly("Điện thoại");
		namesOf(list(templateId, "q=điện thoại")).containsExactly("Điện thoại");
	}

	@Test
	void searchStaysInsideTemplate() {
		saveUpdatedAt(templateId, "Điện thoại", OLDER);
		saveUpdatedAt(otherTemplateId, "Điện thoại", NEWER);

		assertThat(list(templateId, "q=dien"))
			.bodyJson().extractingPath("$.page.totalElements").isEqualTo(1);
	}

	@Test
	void regexCharactersMatchLiterally() {
		saveUpdatedAt(templateId, "a.b", OLDER);
		saveUpdatedAt(templateId, "axb", NEWER);

		namesOf(list(templateId, "q=a.b")).containsExactly("a.b");
	}

	@Test
	void blankQueryListsAll() {
		saveUpdatedAt(templateId, "A", OLDER);
		saveUpdatedAt(templateId, "B", NEWER);

		assertThat(mvc.get().uri("/api/knowledge-templates/{templateId}/knowledge-sets", templateId).param("q", "   "))
			.bodyJson().extractingPath("$.page.totalElements").isEqualTo(2);
	}

	@Test
	void pagesDoNotOverlapWhenUpdatedAtTies() {
		for (int index = 0; index < 5; index++) {
			saveUpdatedAt(templateId, "T" + index, OLDER);
		}

		namesOf(list(templateId, "size=2&page=0")).containsExactly("T4", "T3");
		namesOf(list(templateId, "size=2&page=1")).containsExactly("T2", "T1");
		namesOf(list(templateId, "size=2&page=2")).containsExactly("T0");
	}

	@Test
	void sortingByOtherFieldIsBadRequest() {
		for (String sort : List.of("sort=name,asc", "sort=createdAt,desc")) {
			assertThat(list(templateId, sort)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{"code":"BAD_REQUEST","errors":[]}
				""");
		}
	}

	@Test
	void missingTemplateIsTemplateNotFound() {
		assertThat(list(MISSING_ID, "")).hasStatus(404).bodyJson().isLenientlyEqualTo("""
			{"code":"TEMPLATE_NOT_FOUND","errors":[]}
			""");
	}

	private MvcTestResult list(String templateId, String queryString) {
		return mvc.get().uri("/api/knowledge-templates/" + templateId + "/knowledge-sets?" + queryString).exchange();
	}

	private ObjectArrayAssert<Object> namesOf(MvcTestResult result) {
		return assertThat(result).hasStatusOk().bodyJson().extractingPath("$.content[*].name").asArray();
	}

	private String saveTemplate(String name) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName(name);
		return templateRepository.save(template).getId();
	}

	private String saveUpdatedAt(String templateId, String name, Instant updatedAt) {
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateId);
		set.setName(name);
		String id = setRepository.save(set).getId();
		mongoTemplate.updateFirst(query(where("_id").is(id)), update("updatedAt", updatedAt), KnowledgeSet.class);
		return id;
	}
}
