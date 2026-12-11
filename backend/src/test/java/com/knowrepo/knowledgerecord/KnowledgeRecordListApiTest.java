package com.knowrepo.knowledgerecord;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeRecordListApiTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";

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
		setId = saveSet();
	}

	@Test
	void emptySetHasNoItemsAndNoCursor() {
		assertThat(list(setId, "")).hasStatus(200).bodyJson().isStrictlyEqualTo("{\"items\":[],\"nextCursor\":null}");
	}

	@Test
	void listsNewestFirst() {
		saveRecords(setId, 3);

		MvcTestResult result = list(setId, "");

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.items[*].values.name")
			.isEqualTo(List.of("r3", "r2", "r1"));
		assertThat(result).bodyJson().extractingPath("$.nextCursor").isNull();
	}

	@Test
	void defaultSizeIs20() {
		saveRecords(setId, 21);

		MvcTestResult result = list(setId, "");

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.items").asList().hasSize(20);
		String lastId = JsonPath.read(body(result), "$.items[19].id");
		assertThat(result).bodyJson().extractingPath("$.nextCursor").isEqualTo(lastId);
	}

	@Test
	void walkingAllPagesReturnsEveryRecordOnce() {
		saveRecords(setId, 5);
		List<String> names = new ArrayList<>();
		List<Integer> pageSizes = new ArrayList<>();
		String cursor = null;
		do {
			String body = body(list(setId, "size=2" + (cursor == null ? "" : "&after=" + cursor)));
			List<String> pageNames = JsonPath.read(body, "$.items[*].values.name");
			names.addAll(pageNames);
			pageSizes.add(pageNames.size());
			cursor = JsonPath.read(body, "$.nextCursor");
		} while (cursor != null);

		assertThat(pageSizes).containsExactly(2, 2, 1);
		assertThat(names).containsExactly("r5", "r4", "r3", "r2", "r1");
	}

	@Test
	void exactlyFullLastPageHasNoCursor() {
		saveRecords(setId, 4);
		String cursor = JsonPath.read(body(list(setId, "size=2")), "$.nextCursor");

		MvcTestResult result = list(setId, "size=2&after=" + cursor);

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.items").asList().hasSize(2);
		assertThat(result).bodyJson().extractingPath("$.nextCursor").isNull();
	}

	@Test
	void afterDeletedRecordStillWorks() {
		List<String> ids = saveRecords(setId, 3);
		recordRepository.deleteById(ids.get(1));

		MvcTestResult result = list(setId, "after=" + ids.get(1));

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.items[*].values.name").isEqualTo(List.of("r1"));
	}

	@Test
	void otherSetsRecordsAreExcluded() {
		saveRecords(setId, 1);
		String otherRecordId = saveRecords(saveSet(), 1).get(0);

		assertThat(list(setId, "")).bodyJson().extractingPath("$.items[*].values.name").isEqualTo(List.of("r1"));
		assertThat(list(setId, "after=" + otherRecordId)).bodyJson().extractingPath("$.items[*].setId")
			.isEqualTo(List.of(setId));
	}

	@Test
	void invalidAfterIsBadRequest() {
		assertThat(list(setId, "after=abc")).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "101", "x" })
	void sizeOutOfRangeIsBadRequest(String size) {
		assertThat(list(setId, "size=" + size)).hasStatus(400)
			.bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
	}

	@Test
	void badQueryInMissingSetIsBadRequest() {
		assertThat(list(MISSING_ID, "size=0")).hasStatus(400)
			.bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
	}

	@ParameterizedTest
	@ValueSource(strings = { MISSING_ID, "abc" })
	void missingSetIsSetNotFound(String id) {
		assertThat(list(id, "")).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	private MvcTestResult list(String setId, String query) {
		return mvc.get().uri("/api/knowledge-sets/" + setId + "/records?" + query).exchange();
	}

	private String body(MvcTestResult result) {
		return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
	}

	private List<String> saveRecords(String setId, int count) {
		List<String> ids = new ArrayList<>();
		for (int number = 1; number <= count; number++) {
			KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
			knowledgeRecord.setSetId(setId);
			knowledgeRecord.setValues(Map.of("name", "r" + number));
			ids.add(recordRepository.save(knowledgeRecord).getId());
		}
		return ids;
	}

	private String saveSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateRepository.save(template).getId());
		set.setName("Điện thoại");
		set.getFields().add(new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true));
		return setRepository.save(set).getId();
	}
}
