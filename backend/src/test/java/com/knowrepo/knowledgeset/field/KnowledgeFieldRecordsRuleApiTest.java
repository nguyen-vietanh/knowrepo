package com.knowrepo.knowledgeset.field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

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
import com.knowrepo.knowledgerecord.KnowledgeRecord;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeFieldRecordsRuleApiTest {

	private static final KnowledgeField PRICE = new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false);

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
	void createSetWithFieldAndRecord() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		setId = saveSet(PRICE).getId();
		saveRecord(setId);
	}

	@Test
	void addingOptionalFieldIsAllowedWithRecords() {
		assertThat(post("{\"key\":\"color\",\"label\":\"Màu\",\"type\":\"TEXT\",\"required\":false}")).hasStatus(201);
	}

	@Test
	void addingRequiredFieldIsBlocked() {
		MvcTestResult result = post("{\"key\":\"color\",\"label\":\"Màu\",\"type\":\"TEXT\",\"required\":true}");

		assertConflict(result, "Cannot add required field color: knowledge set " + setId + " has records");
		assertThat(storedFields()).containsExactly(PRICE);
	}

	@Test
	void labelOnlyUpdateIsAllowedWithRecords() {
		assertThat(put("price", "{\"label\":\"Giá bán\",\"type\":\"NUMBER\",\"required\":false}")).hasStatus(200);
	}

	@Test
	void turningRequiredOffIsAllowedWithRecords() {
		setRepository.deleteAll();
		setId = saveSet(new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, true)).getId();
		saveRecord(setId);

		assertThat(put("price", "{\"label\":\"Giá\",\"type\":\"NUMBER\",\"required\":false}")).hasStatus(200);
	}

	@Test
	void changingTypeIsBlocked() {
		MvcTestResult result = put("price", "{\"label\":\"Giá\",\"type\":\"TEXT\",\"required\":false}");

		assertConflict(result, "Cannot change the type of field price: knowledge set " + setId + " has records");
		assertThat(storedFields()).containsExactly(PRICE);
	}

	@Test
	void turningRequiredOnIsBlocked() {
		MvcTestResult result = put("price", "{\"label\":\"Giá\",\"type\":\"NUMBER\",\"required\":true}");

		assertConflict(result, "Cannot make field price required: knowledge set " + setId + " has records");
		assertThat(storedFields()).containsExactly(PRICE);
	}

	@Test
	void deletingIsBlocked() {
		MvcTestResult result = mvc.delete().uri("/api/knowledge-sets/{setId}/fields/price", setId).exchange();

		assertConflict(result, "Cannot delete field price: knowledge set " + setId + " has records");
		assertThat(storedFields()).containsExactly(PRICE);
	}

	@Test
	void recordsOfOtherSetDoNotBlock() {
		recordRepository.deleteAll();
		saveRecord(saveSet(PRICE).getId());

		assertThat(mvc.delete().uri("/api/knowledge-sets/{setId}/fields/price", setId).exchange()).hasStatus(204);
	}

	@Test
	void missingFieldIsFoundBeforeRecordsRule() {
		assertThat(mvc.delete().uri("/api/knowledge-sets/{setId}/fields/nope", setId).exchange())
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("FIELD_NOT_FOUND");
	}

	private void assertConflict(MvcTestResult result, String message) {
		assertThat(result).hasStatus(409).bodyJson().isStrictlyEqualTo(
			"{\"code\":\"SET_HAS_RECORDS\",\"message\":\"" + message + "\",\"errors\":[]}");
	}

	private MvcTestResult post(String json) {
		return mvc.post().uri("/api/knowledge-sets/{setId}/fields", setId)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private MvcTestResult put(String key, String json) {
		return mvc.put().uri("/api/knowledge-sets/{setId}/fields/{key}", setId, key)
			.contentType(APPLICATION_JSON)
			.content(json)
			.exchange();
	}

	private List<KnowledgeField> storedFields() {
		return setRepository.findById(setId).orElseThrow().getFields();
	}

	private KnowledgeSet saveSet(KnowledgeField field) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateRepository.save(template).getId());
		set.setName("Điện thoại");
		set.getFields().add(field);
		return setRepository.save(set);
	}

	private void saveRecord(String recordSetId) {
		KnowledgeRecord record = new KnowledgeRecord();
		record.setSetId(recordSetId);
		record.getValues().put("price", 100);
		recordRepository.save(record);
	}
}
