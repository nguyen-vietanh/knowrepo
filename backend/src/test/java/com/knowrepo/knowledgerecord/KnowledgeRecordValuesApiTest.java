package com.knowrepo.knowledgerecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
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
class KnowledgeRecordValuesApiTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private MongoTemplate mongoTemplate;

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
	void missingRequiredIsRequired() {
		assertSingleError("{}", "{\"code\":\"REQUIRED\",\"fields\":[\"values.name\"],\"params\":{}}");
	}

	@Test
	void nullRequiredIsRequired() {
		assertSingleError("{\"name\":null}", "{\"code\":\"REQUIRED\",\"fields\":[\"values.name\"],\"params\":{}}");
	}

	@Test
	void blankRequiredTextIsRequired() {
		assertSingleError("{\"name\":\"  \"}", "{\"code\":\"REQUIRED\",\"fields\":[\"values.name\"],\"params\":{}}");
	}

	@Test
	void wrongKindIsInvalidType() {
		assertSingleError("{\"name\":\"A\",\"price\":\"12\"}",
			"{\"code\":\"INVALID_TYPE\",\"fields\":[\"values.price\"],\"params\":{\"type\":\"NUMBER\"}}");
	}

	@Test
	void badDateIsInvalidFormat() {
		assertSingleError("{\"name\":\"A\",\"releasedOn\":\"2026-02-30\"}",
			"{\"code\":\"INVALID_FORMAT\",\"fields\":[\"values.releasedOn\"],\"params\":{}}");
	}

	@Test
	void tooLongTextIsTooLong() {
		assertSingleError("{\"name\":\"" + "a".repeat(10_001) + "\"}",
			"{\"code\":\"TOO_LONG\",\"fields\":[\"values.name\"],\"params\":{\"max\":10000}}");
	}

	@Test
	void unknownKeyIsUnknownField() {
		assertSingleError("{\"name\":\"A\",\"color\":\"red\"}",
			"{\"code\":\"UNKNOWN_FIELD\",\"fields\":[\"values.color\"],\"params\":{}}");
	}

	@Test
	void allValueErrorsAreReportedTogether() {
		MvcTestResult result = post("{\"price\":true,\"color\":1}");

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.message")
			.isEqualTo("Request body has 3 invalid field(s)");
		assertThat(result).bodyJson().extractingPath("$.errors").asList().hasSize(3);
		assertThat(result).bodyJson().extractingPath("$.errors[*].code").asList()
			.containsExactlyInAnyOrder("REQUIRED", "INVALID_TYPE", "UNKNOWN_FIELD");
		assertThat(result).bodyJson().extractingPath("$.errors[*].fields[0]").asList()
			.containsExactlyInAnyOrder("values.name", "values.price", "values.color");
		assertThat(recordRepository.count()).isZero();
	}

	@Test
	void optionalNullIsNotStored() {
		MvcTestResult result = post("{\"name\":\"A\",\"price\":null}");

		assertThat(result).hasStatus(201).bodyJson().extractingPath("$.values").isEqualTo(Map.of("name", "A"));
		assertThat(storedValues(result)).doesNotContainKey("price");
	}

	@Test
	void optionalEmptyTextIsStored() {
		KnowledgeSet set = setRepository.findById(setId).orElseThrow();
		set.getFields().add(new KnowledgeField("note", "Ghi chú", KnowledgeFieldType.TEXT, false));
		setRepository.save(set);

		MvcTestResult result = post("{\"name\":\"A\",\"note\":\"\"}");

		assertThat(result).hasStatus(201).bodyJson().extractingPath("$.values.note").isEqualTo("");
	}

	@Test
	void numbersAreStoredWithTheirKind() {
		MvcTestResult integer = post("{\"name\":\"A\",\"price\":12}");
		MvcTestResult decimal = post("{\"name\":\"B\",\"price\":12.5}");

		assertThat(storedValues(integer).get("price")).isEqualTo(12L);
		assertThat(storedValues(decimal).get("price")).isEqualTo(12.5d);
		assertThat(integer).bodyJson().extractingPath("$.values.price").isEqualTo(12);
		assertThat(decimal).bodyJson().extractingPath("$.values.price").isEqualTo(12.5);
	}

	@Test
	void dateIsStoredAsUtcMidnight() {
		MvcTestResult result = post("{\"name\":\"A\",\"releasedOn\":\"2026-09-15\"}");

		assertThat(storedValues(result).get("releasedOn"))
			.isEqualTo(Date.from(Instant.parse("2026-09-15T00:00:00Z")));
		assertThat(result).bodyJson().extractingPath("$.values.releasedOn").isEqualTo("2026-09-15");
	}

	private void assertSingleError(String values, String error) {
		MvcTestResult result = post(values);

		assertThat(result).hasStatus(400).bodyJson().isStrictlyEqualTo("""
			{"code":"VALIDATION_FAILED","message":"Request body has 1 invalid field(s)","errors":[%s]}
			""".formatted(error));
		assertThat(recordRepository.count()).isZero();
	}

	private MvcTestResult post(String values) {
		return mvc.post().uri("/api/knowledge-sets/{setId}/records", setId)
			.contentType(APPLICATION_JSON)
			.content("{\"values\":" + values + "}")
			.exchange();
	}

	private Document storedValues(MvcTestResult result) {
		String body = new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
		String id = JsonPath.read(body, "$.id");
		Document stored = mongoTemplate.findById(new ObjectId(id), Document.class, "knowledge_records");
		return stored.get("values", Document.class);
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
