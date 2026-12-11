package com.knowrepo.knowledgeset.contenttemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.util.List;
import java.util.Map;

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
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class ContentTemplateApiTest {

	private static final String MISSING_SET_ID = "507f1f77bcf86cd799439011";
	private static final List<KnowledgeField> FIELDS = List.of(
		new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
		new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false));

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private KnowledgeRecordRepository recordRepository;

	private String setId;

	@BeforeEach
	void createSetWithFields() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		setId = saveSet().getId();
	}

	@Test
	void newSetHasNoTemplate() {
		assertThat(get(setId)).hasStatus(200).bodyJson().isStrictlyEqualTo("{\"contentTemplate\":null}");
	}

	@Test
	void updateStoresAndReturnsTemplate() {
		String body = "{\"contentTemplate\":\"  Sản phẩm {{name}}\\ncó giá {{price}}  \"}";
		String expected = "  Sản phẩm {{name}}\ncó giá {{price}}  ";

		assertThat(put(setId, body)).hasStatus(200)
			.bodyJson().extractingPath("$.contentTemplate").isEqualTo(expected);
		assertThat(get(setId)).hasStatus(200)
			.bodyJson().extractingPath("$.contentTemplate").isEqualTo(expected);
	}

	@Test
	void updateKeepsOtherSetData() {
		KnowledgeSet before = setRepository.findById(setId).orElseThrow();

		assertThat(put(setId, "{\"contentTemplate\":\"{{name}}\"}")).hasStatus(200);

		KnowledgeSet after = setRepository.findById(setId).orElseThrow();
		assertThat(after.getName()).isEqualTo("Điện thoại");
		assertThat(after.getDescription()).isEqualTo("Mô tả");
		assertThat(after.getFields()).isEqualTo(FIELDS);
		assertThat(after.getCreatedAt()).isEqualTo(before.getCreatedAt());
		assertThat(after.getUpdatedAt()).isAfter(before.getUpdatedAt());
	}

	@Test
	void staticTextIsValid() {
		assertThat(put(setId, "{\"contentTemplate\":\"Văn bản tĩnh\"}")).hasStatus(200);
	}

	@Test
	void missingBlankAndNullAreRequired() {
		for (String body : List.of("{}", "{\"contentTemplate\":\"\"}", "{\"contentTemplate\":\"   \"}",
			"{\"contentTemplate\":null}")) {
			assertThat(put(setId, body)).hasStatus(400).bodyJson().isStrictlyEqualTo("""
				{"code":"VALIDATION_FAILED","message":"Request body has 1 invalid field(s)","errors":[
				{"code":"REQUIRED","fields":["contentTemplate"],"params":{}}]}""");
		}
	}

	@Test
	void tooLongTemplateIsRejected() {
		assertThat(put(setId, templateBody("a".repeat(10001)))).hasStatus(400).bodyJson().isStrictlyEqualTo("""
			{"code":"VALIDATION_FAILED","message":"Request body has 1 invalid field(s)","errors":[
			{"code":"TOO_LONG","fields":["contentTemplate"],"params":{"max":10000}}]}""");
		assertThat(put(setId, templateBody("a".repeat(10000)))).hasStatus(200);
	}

	@Test
	void malformedJsonIsBadRequest() {
		assertThat(put(setId, "{")).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
	}

	@Test
	void unknownSetIsNotFound() {
		for (String id : List.of(MISSING_SET_ID, "not-an-id")) {
			assertThat(get(id)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
			assertThat(put(id, templateBody("Văn bản"))).hasStatus(404)
				.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
		}
	}

	@Test
	void invalidBodyIsCheckedBeforeSet() {
		assertThat(put(MISSING_SET_ID, "{\"contentTemplate\":\"\"}")).hasStatus(400)
			.bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
	}

	@Test
	void knownPlaceholdersAreAccepted() {
		assertThat(put(setId, templateBody("Sản phẩm {{name}} giá {{price}}"))).hasStatus(200);
	}

	@Test
	void unknownPlaceholderIsRejected() {
		assertThat(put(setId, templateBody("{{nmae}}"))).hasStatus(400).bodyJson().isStrictlyEqualTo("""
			{"code":"VALIDATION_FAILED","message":"Request body has 1 invalid field(s)","errors":[
			{"code":"UNKNOWN_PLACEHOLDER","fields":["contentTemplate"],"params":{"placeholder":"nmae"}}]}""");
	}

	@Test
	void spacedAndOtherCasePlaceholdersAreRejected() {
		assertThat(put(setId, templateBody("{{ name }} {{Name}}"))).hasStatus(400).bodyJson()
			.extractingPath("$.errors").isEqualTo(List.of(unknownPlaceholder(" name "), unknownPlaceholder("Name")));
	}

	@Test
	void repeatedUnknownPlaceholderIsReportedOnce() {
		assertThat(put(setId, templateBody("{{x}} {{x}} {{y}}"))).hasStatus(400).bodyJson()
			.extractingPath("$.errors").isEqualTo(List.of(unknownPlaceholder("x"), unknownPlaceholder("y")));
	}

	@Test
	void singleBracesAreText() {
		assertThat(put(setId, templateBody("{name} {{name"))).hasStatus(200);
	}

	@Test
	void rejectedTemplateIsNotStored() {
		put(setId, templateBody("{{name}}"));

		assertThat(put(setId, templateBody("{{nmae}}"))).hasStatus(400);
		assertThat(get(setId)).bodyJson().extractingPath("$.contentTemplate").isEqualTo("{{name}}");
	}

	@Test
	void missingSetIsCheckedBeforePlaceholders() {
		assertThat(put(MISSING_SET_ID, templateBody("{{nmae}}"))).hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	private Map<String, Object> unknownPlaceholder(String placeholder) {
		return Map.of("code", "UNKNOWN_PLACEHOLDER", "fields", List.of("contentTemplate"),
			"params", Map.of("placeholder", placeholder));
	}

	private String templateBody(String contentTemplate) {
		return "{\"contentTemplate\":\"" + contentTemplate + "\"}";
	}

	private MvcTestResult get(String id) {
		return mvc.get().uri("/api/knowledge-sets/{setId}/content-template", id).exchange();
	}

	private MvcTestResult put(String id, String json) {
		return mvc.put().uri("/api/knowledge-sets/{setId}/content-template", id)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private KnowledgeSet saveSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateRepository.save(template).getId());
		set.setName("Điện thoại");
		set.setDescription("Mô tả");
		set.getFields().addAll(FIELDS);
		return setRepository.save(set);
	}
}
