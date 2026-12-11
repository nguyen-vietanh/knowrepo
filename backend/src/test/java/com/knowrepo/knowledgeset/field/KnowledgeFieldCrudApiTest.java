package com.knowrepo.knowledgeset.field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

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

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeFieldCrudApiTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";

	private static final String PRICE = """
		{"key":"price","label":"Giá (VNĐ)","type":"NUMBER","required":true}
		""";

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
	void createReturnsCreatedField() {
		MvcTestResult result = post(setId, PRICE);

		assertThat(result).hasStatus(201).hasHeader("Location", "/api/knowledge-sets/" + setId + "/fields/price");
		assertThat(result).bodyJson().isStrictlyEqualTo(PRICE);
		assertThat(storedFields())
			.containsExactly(new KnowledgeField("price", "Giá (VNĐ)", KnowledgeFieldType.NUMBER, true));
	}

	@Test
	void createWithoutRequiredDefaultsToFalse() {
		MvcTestResult result = post(setId, "{\"key\":\"price\",\"label\":\"Giá\",\"type\":\"NUMBER\"}");

		assertThat(result).hasStatus(201).bodyJson().extractingPath("$.required").isEqualTo(false);
	}

	@Test
	void createAppendsFieldLast() {
		post(setId, field("a"));
		post(setId, field("b"));

		assertThat(list(setId)).hasStatus(200).bodyJson().extractingPath("$[*].key").isEqualTo(List.of("a", "b"));
	}

	@Test
	void createWithBlankFieldsIsRequired() {
		MvcTestResult result = post(setId, "{\"key\":\"\",\"label\":\" \"}");

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
		assertThat(result).bodyJson().extractingPath("$.errors[?(@.code == 'REQUIRED')].fields[0]")
			.asList().containsExactlyInAnyOrder("key", "label", "type");
	}

	@Test
	void createWithTooLongFieldsReportsMax() {
		String json = "{\"key\":\"" + "a".repeat(51) + "\",\"label\":\"" + "a".repeat(101) + "\",\"type\":\"TEXT\"}";

		assertThat(post(setId, json)).hasStatus(400).bodyJson().isLenientlyEqualTo("""
			{"code":"VALIDATION_FAILED","errors":[
				{"code":"TOO_LONG","fields":["key"],"params":{"max":50}},
				{"code":"TOO_LONG","fields":["label"],"params":{"max":100}}
			]}
			""");
	}

	@ParameterizedTest
	@ValueSource(strings = { "a.b", "$a", "1a", " a", "tên" })
	void createWithInvalidKeyIsInvalidFormat(String key) {
		MvcTestResult result = post(setId, field(key));

		assertThat(result).hasStatus(400).bodyJson().isStrictlyEqualTo("""
			{"code":"VALIDATION_FAILED","message":"Request body has 1 invalid field(s)",
				"errors":[{"code":"INVALID_FORMAT","fields":["key"],"params":{}}]}
			""");
		assertThat(storedFields()).isEmpty();
	}

	@Test
	void createWithUnknownTypeIsBadRequest() {
		MvcTestResult result = post(setId, "{\"key\":\"color\",\"label\":\"Màu\",\"type\":\"COLOR\"}");

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
	}

	@Test
	void createWithTakenKeyIsConflict() {
		post(setId, PRICE);

		assertThat(post(setId, PRICE)).hasStatus(409).bodyJson().isLenientlyEqualTo(
			"{\"code\":\"FIELD_KEY_TAKEN\",\"message\":\"Field price already exists in knowledge set " + setId
				+ "\",\"errors\":[]}");
		assertThat(storedFields()).hasSize(1);
	}

	@Test
	void keysAreCaseSensitive() {
		assertThat(post(setId, field("price"))).hasStatus(201);
		assertThat(post(setId, field("Price"))).hasStatus(201);

		assertThat(storedFields()).extracting(KnowledgeField::key).containsExactly("price", "Price");
	}

	@ParameterizedTest
	@ValueSource(strings = { MISSING_ID, "abc" })
	void createInMissingSetIsSetNotFound(String id) {
		assertThat(post(id, PRICE)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	@Test
	void invalidBodyInMissingSetIsValidationFailed() {
		assertThat(post(MISSING_ID, "{\"key\":\"\"}"))
			.hasStatus(400)
			.bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
	}

	@Test
	void listOfNewSetIsEmpty() {
		assertThat(list(setId)).hasStatus(200).bodyJson().isStrictlyEqualTo("[]");
	}

	@Test
	void listOfMissingSetIsSetNotFound() {
		assertThat(list(MISSING_ID)).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	@Test
	void getReturnsField() {
		post(setId, PRICE);

		assertThat(get(setId, "price")).hasStatus(200).bodyJson().isStrictlyEqualTo(PRICE);
	}

	@Test
	void getMissingFieldIsFieldNotFound() {
		assertThat(get(setId, "nope")).hasStatus(404).bodyJson().isLenientlyEqualTo(
			"{\"code\":\"FIELD_NOT_FOUND\",\"message\":\"Field nope not found in knowledge set " + setId
				+ "\",\"errors\":[]}");
	}

	@Test
	void updateChangesLabelTypeAndRequired() {
		post(setId, PRICE);

		MvcTestResult result = put(setId, "price", "{\"label\":\"Giá bán\",\"type\":\"TEXT\",\"required\":true}");

		assertThat(result).hasStatus(200).bodyJson().isStrictlyEqualTo("""
			{"key":"price","label":"Giá bán","type":"TEXT","required":true}
			""");
		assertThat(storedFields())
			.containsExactly(new KnowledgeField("price", "Giá bán", KnowledgeFieldType.TEXT, true));
	}

	@Test
	void updateWithoutRequiredSetsFalse() {
		post(setId, PRICE);

		MvcTestResult result = put(setId, "price", "{\"label\":\"Giá\",\"type\":\"NUMBER\"}");

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.required").isEqualTo(false);
	}

	@Test
	void updateKeepsPositionOtherFieldsAndSet() {
		KnowledgeSet before = saveSetWithFields("a", "b", "c");

		put(setId, "b", "{\"label\":\"Bê\",\"type\":\"DATE\",\"required\":true}");

		KnowledgeSet after = setRepository.findById(setId).orElseThrow();
		assertThat(after.getFields()).containsExactly(
			before.getFields().get(0),
			new KnowledgeField("b", "Bê", KnowledgeFieldType.DATE, true),
			before.getFields().get(2));
		assertThat(after.getName()).isEqualTo(before.getName());
		assertThat(after.getDescription()).isEqualTo(before.getDescription());
		assertThat(after.getContentTemplate()).isEqualTo("{{a}}");
		assertThat(after.getCreatedAt()).isEqualTo(before.getCreatedAt());
	}

	@Test
	void updateValidatesBody() {
		post(setId, PRICE);

		MvcTestResult result = put(setId, "price", "{\"label\":\"\",\"type\":null}");

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.errors[?(@.code == 'REQUIRED')].fields[0]")
			.asList().containsExactlyInAnyOrder("label", "type");
	}

	@Test
	void updateMissingFieldIsFieldNotFound() {
		assertThat(put(setId, "nope", field("nope")))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("FIELD_NOT_FOUND");
	}

	@Test
	void updateInMissingSetIsSetNotFound() {
		assertThat(put(MISSING_ID, "price", field("price")))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	@Test
	void deleteRemovesOnlyThatField() {
		saveSetWithFields("a", "b", "c");

		assertThat(delete(setId, "b")).hasStatus(204);

		assertThat(storedFields()).extracting(KnowledgeField::key).containsExactly("a", "c");
	}

	@Test
	void deleteMissingFieldIsFieldNotFound() {
		assertThat(delete(setId, "nope"))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("FIELD_NOT_FOUND");
	}

	@Test
	void deleteInMissingSetIsSetNotFound() {
		assertThat(delete(MISSING_ID, "price"))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	private MvcTestResult put(String setId, String key, String json) {
		return mvc.put().uri("/api/knowledge-sets/{setId}/fields/{key}", setId, key)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private MvcTestResult delete(String setId, String key) {
		return mvc.delete().uri("/api/knowledge-sets/{setId}/fields/{key}", setId, key).exchange();
	}

	private KnowledgeSet saveSetWithFields(String... keys) {
		KnowledgeSet set = setRepository.findById(setId).orElseThrow();
		set.setDescription("Mô tả");
		set.setContentTemplate("{{a}}");
		for (String key : keys) {
			set.getFields().add(new KnowledgeField(key, "Nhãn " + key, KnowledgeFieldType.TEXT, false));
		}
		setRepository.save(set);
		return setRepository.findById(setId).orElseThrow();
	}

	private MvcTestResult post(String setId, String json) {
		return mvc.post().uri("/api/knowledge-sets/{setId}/fields", setId)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private MvcTestResult list(String setId) {
		return mvc.get().uri("/api/knowledge-sets/{setId}/fields", setId).exchange();
	}

	private MvcTestResult get(String setId, String key) {
		return mvc.get().uri("/api/knowledge-sets/{setId}/fields/{key}", setId, key).exchange();
	}

	private String field(String key) {
		return "{\"key\":\"" + key + "\",\"label\":\"Nhãn\",\"type\":\"TEXT\"}";
	}

	private List<KnowledgeField> storedFields() {
		return setRepository.findById(setId).orElseThrow().getFields();
	}

	private KnowledgeSet newSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateRepository.save(template).getId());
		set.setName("Điện thoại");
		return set;
	}
}
