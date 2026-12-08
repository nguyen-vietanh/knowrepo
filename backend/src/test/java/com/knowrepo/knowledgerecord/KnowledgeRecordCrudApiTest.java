package com.knowrepo.knowledgerecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.knowledgeset.KnowledgeField;
import com.knowrepo.knowledgeset.KnowledgeFieldType;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeRecordCrudApiTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";

	private static final String PHONE_VALUES = """
		{"name":"Phone X","price":12000000,"inStock":true,"releasedOn":"2026-09-15"}""";

	private static final String PHONE = "{\"values\":" + PHONE_VALUES + "}";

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
	void clearCollectionsAndCreateSet() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		setId = setRepository.save(newSet()).getId();
	}

	@Test
	void createReturnsCreatedRecord() {
		MvcTestResult result = post(setId, PHONE);

		String id = idOf(result);
		assertThat(result).hasStatus(201).hasHeader("Location", "/api/knowledge-records/" + id);
		assertThat(result).bodyJson().isLenientlyEqualTo("{\"setId\":\"" + setId + "\",\"values\":" + PHONE_VALUES
			+ ",\"embedding\":{\"status\":\"PENDING\",\"error\":null}}");
		assertThat(result).bodyJson().extractingPath("$.values").isEqualTo(JsonPath.parse(PHONE_VALUES).json());
		assertThat(result).bodyJson().extractingPath("$.createdAt").isNotNull();
		assertThat(result).bodyJson().extractingPath("$.updatedAt").isNotNull();
	}

	@Test
	void createLeavesSetUntouched() {
		Instant before = setRepository.findById(setId).orElseThrow().getUpdatedAt();

		post(setId, PHONE);

		assertThat(setRepository.findById(setId).orElseThrow().getUpdatedAt()).isEqualTo(before);
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"values\":null}" })
	void createWithoutValuesIsRequired(String json) {
		assertThat(post(setId, json)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
			{"code":"VALIDATION_FAILED","errors":[{"code":"REQUIRED","fields":["values"],"params":{}}]}
			""");
	}

	@ParameterizedTest
	@ValueSource(strings = { "{\"values\":[1]}", "not json" })
	void createWithUnreadableBodyIsBadRequest(String json) {
		assertThat(post(setId, json)).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
	}

	@ParameterizedTest
	@ValueSource(strings = { MISSING_ID, "abc" })
	void createInMissingSetIsSetNotFound(String id) {
		assertThat(post(id, PHONE)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	@Test
	void getReturnsRecord() {
		MvcTestResult created = post(setId, PHONE);

		String id = idOf(created);

		MvcTestResult result = get(id);

		assertThat(result).hasStatus(200).bodyJson().isLenientlyEqualTo("{\"id\":\"" + id + "\",\"setId\":\"" + setId
			+ "\",\"values\":" + PHONE_VALUES + ",\"embedding\":{\"status\":\"PENDING\",\"error\":null}}");
		assertThat(result).bodyJson().extractingPath("$.createdAt").isNotNull();
	}

	@Test
	void getReturnsValuesInFieldOrder() {
		String id = idOf(post(setId, "{\"values\":{\"releasedOn\":\"2026-09-15\",\"name\":\"A\"}}"));

		assertThat(body(get(id))).contains("\"values\":{\"name\":\"A\",\"releasedOn\"");
	}

	@ParameterizedTest
	@ValueSource(strings = { MISSING_ID, "abc" })
	void getMissingRecordIsRecordNotFound(String id) {
		assertThat(get(id)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("RECORD_NOT_FOUND");
	}

	private MvcTestResult post(String setId, String json) {
		return mvc.post().uri("/api/knowledge-sets/{setId}/records", setId)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private MvcTestResult get(String id) {
		return mvc.get().uri("/api/knowledge-records/{id}", id).exchange();
	}

	private String idOf(MvcTestResult result) {
		return JsonPath.read(body(result), "$.id");
	}

	private String body(MvcTestResult result) {
		return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
	}

	private KnowledgeSet newSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateRepository.save(template).getId());
		set.setName("Điện thoại");
		set.getFields().addAll(List.of(
			new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
			new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false),
			new KnowledgeField("inStock", "Còn hàng", KnowledgeFieldType.BOOLEAN, false),
			new KnowledgeField("releasedOn", "Ngày ra mắt", KnowledgeFieldType.DATE, false)));
		return set;
	}
}
