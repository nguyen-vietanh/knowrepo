package com.knowrepo.knowledgeset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.time.Instant;
import java.util.List;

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
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeSetCrudApiTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	private String templateId;

	@BeforeEach
	void clearCollectionsAndCreateTemplate() {
		setRepository.deleteAll();
		templateRepository.deleteAll();
		templateId = saveTemplate().getId();
	}

	@Test
	void createReturnsCreatedSet() {
		MvcTestResult result = post(templateId, body("Điện thoại", "Mô tả"));

		KnowledgeSet stored = setRepository.findAll().getFirst();
		assertThat(result).hasStatus(201).hasHeader("Location", "/api/knowledge-sets/" + stored.getId());
		assertThat(result).bodyJson().isLenientlyEqualTo(
			"{\"id\":\"" + stored.getId() + "\",\"templateId\":\"" + templateId
				+ "\",\"name\":\"Điện thoại\",\"description\":\"Mô tả\"}");
		assertThat(result).bodyJson()
			.hasPath("$.createdAt")
			.hasPath("$.updatedAt")
			.doesNotHavePath("$.searchText")
			.doesNotHavePath("$.fields")
			.doesNotHavePath("$.contentTemplate");
		assertThat(stored.getFields()).isEmpty();
		assertThat(stored.getContentTemplate()).isNull();
	}

	@Test
	void createWithBlankNameIsRequired() {
		MvcTestResult result = post(templateId, "{\"name\":\"  \"}");

		assertThat(result).hasStatus(400).bodyJson().isLenientlyEqualTo("""
			{"code":"VALIDATION_FAILED","errors":[{"code":"REQUIRED","fields":["name"],"params":{}}]}
			""");
	}

	@Test
	void createWithTooLongFieldsReportsEachField() {
		MvcTestResult result = post(templateId, body("a".repeat(101), "a".repeat(1001)));

		assertThat(result).hasStatus(400).bodyJson().isLenientlyEqualTo("""
			{"code":"VALIDATION_FAILED","errors":[
				{"code":"TOO_LONG","fields":["name"],"params":{"max":100}},
				{"code":"TOO_LONG","fields":["description"],"params":{"max":1000}}
			]}
			""");
	}

	@Test
	void createInMissingTemplateIsTemplateNotFound() {
		assertThat(post(MISSING_ID, body("Điện thoại", null)))
			.hasStatus(404)
			.bodyJson().isLenientlyEqualTo("""
				{"code":"TEMPLATE_NOT_FOUND","errors":[]}
				""");
		assertThat(setRepository.count()).isZero();
	}

	@Test
	void createInMalformedTemplateIdIsTemplateNotFound() {
		assertThat(post("abc", body("Điện thoại", null)))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("TEMPLATE_NOT_FOUND");
	}

	@Test
	void invalidBodyInMissingTemplateIsValidationFailed() {
		assertThat(post(MISSING_ID, "{\"name\":\"\"}"))
			.hasStatus(400)
			.bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
	}

	@Test
	void malformedJsonIsBadRequest() {
		assertThat(post(templateId, "{"))
			.hasStatus(400)
			.bodyJson().isLenientlyEqualTo("""
				{"code":"BAD_REQUEST","errors":[]}
				""");
	}

	@Test
	void getReturnsSet() {
		KnowledgeSet saved = setRepository.save(setNamed("Điện thoại"));

		assertThat(mvc.get().uri("/api/knowledge-sets/{id}", saved.getId()))
			.hasStatusOk()
			.bodyJson().isLenientlyEqualTo(
				"{\"id\":\"" + saved.getId() + "\",\"templateId\":\"" + templateId + "\",\"name\":\"Điện thoại\"}");
	}

	@Test
	void getMissingSetIsNotFound() {
		assertThat(mvc.get().uri("/api/knowledge-sets/{id}", MISSING_ID))
			.hasStatus(404)
			.bodyJson().isLenientlyEqualTo("""
				{"code":"SET_NOT_FOUND","errors":[]}
				""");
	}

	@Test
	void getMalformedIdIsNotFound() {
		assertThat(mvc.get().uri("/api/knowledge-sets/abc"))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	@Test
	void updateKeepsSchemaTemplateIdAndCreatedAt() {
		KnowledgeSet set = setNamed("Cũ");
		set.setDescription("Mô tả cũ");
		set.setFields(List.of(new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true)));
		set.setContentTemplate("{{name}}");
		KnowledgeSet saved = setRepository.save(set);
		Instant storedCreatedAt = setRepository.findById(saved.getId()).orElseThrow().getCreatedAt();

		MvcTestResult result = put(saved.getId(), "{\"name\":\"Mới\"}");

		assertThat(result).hasStatusOk().bodyJson().isLenientlyEqualTo("""
			{"name":"Mới","description":null}
			""");
		KnowledgeSet stored = setRepository.findById(saved.getId()).orElseThrow();
		assertThat(stored.getFields()).isEqualTo(set.getFields());
		assertThat(stored.getContentTemplate()).isEqualTo("{{name}}");
		assertThat(stored.getTemplateId()).isEqualTo(templateId);
		assertThat(stored.getCreatedAt()).isEqualTo(storedCreatedAt);
		assertThat(stored.getSearchText()).isEqualTo("moi");
	}

	@Test
	void updateDoesNotTouchTemplateUpdatedAt() {
		KnowledgeSet saved = setRepository.save(setNamed("Cũ"));
		Instant before = templateRepository.findById(templateId).orElseThrow().getUpdatedAt();

		put(saved.getId(), body("Mới", null));

		assertThat(templateRepository.findById(templateId).orElseThrow().getUpdatedAt()).isEqualTo(before);
	}

	@Test
	void updateValidatesLikeCreate() {
		KnowledgeSet saved = setRepository.save(setNamed("Cũ"));

		assertThat(put(saved.getId(), "{\"name\":\"\"}"))
			.hasStatus(400)
			.bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
	}

	@Test
	void updateMissingSetIsNotFound() {
		assertThat(put(MISSING_ID, body("Mới", null)))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	private MvcTestResult post(String templateId, String json) {
		return mvc.post().uri("/api/knowledge-templates/{templateId}/knowledge-sets", templateId)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private MvcTestResult put(String id, String json) {
		return mvc.put().uri("/api/knowledge-sets/{id}", id).contentType(APPLICATION_JSON).content(json).exchange();
	}

	private String body(String name, String description) {
		String descriptionJson = description == null ? "null" : "\"" + description + "\"";
		return "{\"name\":\"" + name + "\",\"description\":" + descriptionJson + "}";
	}

	private KnowledgeTemplate saveTemplate() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		return templateRepository.save(template);
	}

	private KnowledgeSet setNamed(String name) {
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateId);
		set.setName(name);
		return set;
	}
}
