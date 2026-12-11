package com.knowrepo.knowledgerecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.knowledgerecord.embedding.EmbeddingStatus;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;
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

	@Autowired
	private VectorStore vectorStore;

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

	@Test
	void updateReplacesAllValues() {
		String id = idOf(post(setId, "{\"values\":{\"name\":\"A\",\"price\":5}}"));

		MvcTestResult result = put(id, "{\"values\":{\"name\":\"B\"}}");

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.values").isEqualTo(Map.of("name", "B"));
		assertThat(recordRepository.findById(id).orElseThrow().getValues()).isEqualTo(Map.of("name", "B"));
	}

	@Test
	void updateResetsEmbeddingAndKeepsCreatedAt() {
		KnowledgeRecord saved = saveFailedRecord();

		MvcTestResult result = put(saved.getId(), "{\"values\":{\"name\":\"B\"}}");

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.embedding").asMap()
			.containsEntry("status", "PENDING")
			.containsEntry("error", null);
		KnowledgeRecord updated = recordRepository.findById(saved.getId()).orElseThrow();
		assertThat(updated.getEmbedding().getChunkCount()).isEqualTo(3);
		assertThat(updated.getCreatedAt()).isEqualTo(saved.getCreatedAt());
		assertThat(updated.getUpdatedAt()).isAfter(saved.getUpdatedAt());
	}

	@Test
	void updateValidatesValues() {
		String id = idOf(post(setId, "{\"values\":{\"name\":\"A\"}}"));

		MvcTestResult result = put(id, "{\"values\":{}}");

		assertThat(result).hasStatus(400).bodyJson().isLenientlyEqualTo("""
			{"code":"VALIDATION_FAILED","errors":[{"code":"REQUIRED","fields":["values.name"],"params":{}}]}
			""");
		assertThat(recordRepository.findById(id).orElseThrow().getValues()).isEqualTo(Map.of("name", "A"));
	}

	@Test
	void updateWithoutValuesIsRequired() {
		String id = idOf(post(setId, "{\"values\":{\"name\":\"A\"}}"));

		assertThat(put(id, "{}")).hasStatus(400).bodyJson().isLenientlyEqualTo("""
			{"code":"VALIDATION_FAILED","errors":[{"code":"REQUIRED","fields":["values"],"params":{}}]}
			""");
	}

	@ParameterizedTest
	@ValueSource(strings = { MISSING_ID, "abc" })
	void updateMissingRecordIsRecordNotFound(String id) {
		assertThat(put(id, PHONE)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("RECORD_NOT_FOUND");
	}

	@Test
	void deleteRemovesRecord() {
		String id = idOf(post(setId, PHONE));

		assertThat(delete(id)).hasStatus(204);
		assertThat(recordRepository.existsById(id)).isFalse();
	}

	@Test
	void deleteRemovesOnlyItsPoints() {
		String deletedId = saveRecordWithPoint("a");
		String keptId = saveRecordWithPoint("b");

		delete(deletedId);

		assertThat(pointCountOfRecord(deletedId)).isZero();
		assertThat(pointCountOfRecord(keptId)).isEqualTo(1);
	}

	@ParameterizedTest
	@ValueSource(strings = { MISSING_ID, "abc" })
	void deleteMissingRecordIsRecordNotFound(String id) {
		assertThat(delete(id)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("RECORD_NOT_FOUND");
	}

	@Test
	void createdRecordLocksSchema() {
		post(setId, PHONE);

		assertThat(mvc.delete().uri("/api/knowledge-sets/{setId}/fields/price", setId))
			.hasStatus(409)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_HAS_RECORDS");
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

	private MvcTestResult put(String id, String json) {
		return mvc.put().uri("/api/knowledge-records/{id}", id)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private MvcTestResult delete(String id) {
		return mvc.delete().uri("/api/knowledge-records/{id}", id).exchange();
	}

	private KnowledgeRecord saveFailedRecord() {
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(setId);
		knowledgeRecord.setValues(Map.of("name", "A"));
		knowledgeRecord.getEmbedding().setStatus(EmbeddingStatus.FAILED);
		knowledgeRecord.getEmbedding().setError("boom");
		knowledgeRecord.getEmbedding().setChunkCount(3);
		String id = recordRepository.save(knowledgeRecord).getId();
		return recordRepository.findById(id).orElseThrow();
	}

	private String saveRecordWithPoint(String name) {
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(setId);
		knowledgeRecord.setValues(Map.of("name", name));
		String recordId = recordRepository.save(knowledgeRecord).getId();
		vectorStore.add(List.of(new Document(name + " content", Map.of("recordId", recordId, "setId", setId))));
		return recordId;
	}

	private int pointCountOfRecord(String recordId) {
		SearchRequest request = SearchRequest.builder()
			.query("content")
			.topK(10)
			.filterExpression("recordId == '" + recordId + "'")
			.build();
		return vectorStore.similaritySearch(request).size();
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
