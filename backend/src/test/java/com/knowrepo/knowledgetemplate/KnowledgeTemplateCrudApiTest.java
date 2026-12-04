package com.knowrepo.knowledgetemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeTemplateCrudApiTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository repository;

	@BeforeEach
	void clearCollection() {
		repository.deleteAll();
	}

	@Test
	void createReturnsCreatedTemplate() {
		MvcTestResult result = post("{\"name\":\"Sản phẩm\",\"description\":\"Mô tả\"}");

		String id = repository.findAll().getFirst().getId();
		assertThat(result).hasStatus(201).hasHeader("Location", "/api/knowledge-templates/" + id);
		assertThat(result).bodyJson().isLenientlyEqualTo(
				"{\"id\":\"" + id + "\",\"name\":\"Sản phẩm\",\"description\":\"Mô tả\"}");
		assertThat(result).bodyJson().hasPath("$.createdAt").hasPath("$.updatedAt").doesNotHavePath("$.searchText");
	}

	@Test
	void createWithBlankNameIsRequired() {
		MvcTestResult result = post("{\"name\":\"   \"}");

		assertThat(result).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[{"code":"REQUIRED","fields":["name"],"params":{}}]}
				""");
	}

	@Test
	void createWithTooLongFieldsReportsEachField() {
		MvcTestResult result = post(body("a".repeat(101), "a".repeat(1001)));

		assertThat(result).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[
				  {"code":"TOO_LONG","fields":["name"],"params":{"max":100}},
				  {"code":"TOO_LONG","fields":["description"],"params":{"max":1000}}
				]}
				""");
	}

	@Test
	void oneFieldCanHaveTwoErrors() {
		MvcTestResult result = post(body(" ".repeat(101), null));

		assertThat(result).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{"code":"VALIDATION_FAILED","errors":[
				  {"code":"REQUIRED","fields":["name"],"params":{}},
				  {"code":"TOO_LONG","fields":["name"],"params":{"max":100}}
				]}
				""");
	}

	@Test
	void malformedJsonIsBadRequest() {
		MvcTestResult result = post("{");

		assertThat(result).hasStatus(400).bodyJson().isLenientlyEqualTo("""
				{"code":"BAD_REQUEST","errors":[]}
				""");
	}

	@Test
	void getReturnsTemplate() {
		KnowledgeTemplate saved = repository.save(templateNamed("Sản phẩm"));

		assertThat(mvc.get().uri("/api/knowledge-templates/{id}", saved.getId()))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("{\"id\":\"" + saved.getId() + "\",\"name\":\"Sản phẩm\"}");
	}

	@Test
	void getMissingTemplateIsNotFound() {
		assertThat(mvc.get().uri("/api/knowledge-templates/{id}", MISSING_ID))
				.hasStatus(404)
				.bodyJson().isLenientlyEqualTo("""
						{"code":"TEMPLATE_NOT_FOUND","errors":[]}
						""");
	}

	@Test
	void malformedIdIsNotFound() {
		assertThat(mvc.get().uri("/api/knowledge-templates/abc"))
				.hasStatus(404)
				.bodyJson().extractingPath("$.code").isEqualTo("TEMPLATE_NOT_FOUND");
		assertThat(put("abc", body("Tên", null)))
				.hasStatus(404)
				.bodyJson().extractingPath("$.code").isEqualTo("TEMPLATE_NOT_FOUND");
	}

	@Test
	void updateKeepsCreatedAtAndClearsMissingDescription() {
		KnowledgeTemplate saved = repository.save(templateNamed("Cũ"));
		Instant storedCreatedAt = repository.findById(saved.getId()).orElseThrow().getCreatedAt();

		MvcTestResult result = put(saved.getId(), body("Mới", null));

		assertThat(result).hasStatusOk().bodyJson().isLenientlyEqualTo("""
				{"name":"Mới","description":null}
				""");
		KnowledgeTemplate stored = repository.findById(saved.getId()).orElseThrow();
		assertThat(stored.getCreatedAt()).isEqualTo(storedCreatedAt);
		assertThat(stored.getUpdatedAt()).isAfter(storedCreatedAt);
		assertThat(stored.getSearchText()).isEqualTo("moi");
	}

	@Test
	void updateValidatesLikeCreate() {
		KnowledgeTemplate saved = repository.save(templateNamed("Cũ"));

		assertThat(put(saved.getId(), "{\"name\":\"\"}"))
				.hasStatus(400)
				.bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
	}

	@Test
	void unknownPathKeepsItsStatus() {
		assertThat(mvc.get().uri("/api/does-not-exist"))
				.hasStatus(404)
				.bodyJson().isLenientlyEqualTo("""
						{"code":"BAD_REQUEST","errors":[]}
						""");
	}

	private MvcTestResult post(String json) {
		return mvc.post().uri("/api/knowledge-templates").contentType(APPLICATION_JSON).content(json).exchange();
	}

	private MvcTestResult put(String id, String json) {
		return mvc.put().uri("/api/knowledge-templates/{id}", id).contentType(APPLICATION_JSON).content(json)
				.exchange();
	}

	private String body(String name, String description) {
		String descriptionJson = description == null ? "null" : "\"" + description + "\"";
		return "{\"name\":\"" + name + "\",\"description\":" + descriptionJson + "}";
	}

	private KnowledgeTemplate templateNamed(String name) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName(name);
		return template;
	}
}
