package com.knowrepo.knowledgetemplate;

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

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeTemplateListApiTest {

	private static final Instant OLDER = Instant.parse("2026-01-01T00:00:00Z");
	private static final Instant NEWER = Instant.parse("2026-01-02T00:00:00Z");

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository repository;

	@Autowired
	private MongoTemplate mongoTemplate;

	@BeforeEach
	void clearCollection() {
		repository.deleteAll();
	}

	@Test
	void defaultsToNewestUpdatedFirst() {
		saveUpdatedAt("A", OLDER);
		saveUpdatedAt("B", NEWER);

		assertThat(mvc.get().uri("/api/knowledge-templates")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
				{"content":[{"name":"B"},{"name":"A"}],
				 "page":{"size":20,"number":0,"totalElements":2,"totalPages":1}}
				""");
	}

	@Test
	void sortsByUpdatedAtAscending() {
		saveUpdatedAt("A", OLDER);
		saveUpdatedAt("B", NEWER);

		namesOf(list("sort=updatedAt,asc")).containsExactly("A", "B");
	}

	@Test
	void editedTemplateMovesToTop() {
		String olderId = saveUpdatedAt("A", OLDER);
		saveUpdatedAt("B", NEWER);

		mvc.put().uri("/api/knowledge-templates/{id}", olderId).contentType(APPLICATION_JSON)
				.content("{\"name\":\"A\"}").exchange();

		namesOf(list("")).containsExactly("A", "B");
	}

	@Test
	void searchIgnoresAccentsAndCase() {
		saveUpdatedAt("Sản phẩm Công ty", OLDER);
		saveUpdatedAt("Nhân sự", NEWER);

		namesOf(list("q=SAN PHAM")).containsExactly("Sản phẩm Công ty");
		namesOf(list("q=sản phẩm")).containsExactly("Sản phẩm Công ty");
	}

	@Test
	void blankQueryListsAll() {
		saveUpdatedAt("A", OLDER);
		saveUpdatedAt("B", NEWER);

		assertThat(mvc.get().uri("/api/knowledge-templates").param("q", "   "))
				.bodyJson().extractingPath("$.page.totalElements").isEqualTo(2);
	}

	@Test
	void pagesDoNotOverlapWhenUpdatedAtTies() {
		for (int index = 0; index < 5; index++) {
			saveUpdatedAt("T" + index, OLDER);
		}

		namesOf(list("size=2&page=0")).containsExactly("T4", "T3");
		namesOf(list("size=2&page=1")).containsExactly("T2", "T1");
		namesOf(list("size=2&page=2")).containsExactly("T0");
	}

	@Test
	void sizeAboveMaximumIsCapped() {
		assertThat(list("size=500")).hasStatusOk().bodyJson().extractingPath("$.page.size").isEqualTo(100);
	}

	@Test
	void sortingByOtherFieldIsBadRequest() {
		for (String sort : List.of("sort=name,asc", "sort=createdAt,desc")) {
			assertThat(list(sort)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
					{"code":"BAD_REQUEST","errors":[]}
					""");
		}
	}

	private MvcTestResult list(String queryString) {
		return mvc.get().uri("/api/knowledge-templates?" + queryString).exchange();
	}

	private ObjectArrayAssert<Object> namesOf(MvcTestResult result) {
		return assertThat(result).hasStatusOk().bodyJson().extractingPath("$.content[*].name").asArray();
	}

	private String saveUpdatedAt(String name, Instant updatedAt) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName(name);
		String id = repository.save(template).getId();
		mongoTemplate.updateFirst(query(where("_id").is(id)), update("updatedAt", updatedAt), KnowledgeTemplate.class);
		return id;
	}
}
