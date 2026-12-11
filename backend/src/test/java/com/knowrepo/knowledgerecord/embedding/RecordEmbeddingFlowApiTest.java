package com.knowrepo.knowledgerecord.embedding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.knowledgerecord.KnowledgeRecord;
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
class RecordEmbeddingFlowApiTest {

	private static final Duration TIMEOUT = Duration.ofSeconds(20);

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private KnowledgeRecordRepository recordRepository;

	@Autowired
	private StringRedisTemplate redisTemplate;

	@MockitoSpyBean
	private VectorStore vectorStore;

	private KnowledgeSet set;

	@BeforeEach
	void clearCollectionsAndCreateSet() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		set = setRepository.save(newSet());
	}

	@Test
	void createdRecordIsEmbedded() {
		String id = post("Phone X");

		await().atMost(TIMEOUT).until(() -> statusOf(id) == EmbeddingStatus.DONE);
		assertThat(pointCountOfRecord(id)).isPositive();
	}

	@Test
	void laterRecordIsEmbeddedAfterAFailure() {
		doThrow(new RuntimeException("qdrant down")).doCallRealMethod().when(vectorStore).add(anyList());

		String failedId = post("Phone X");
		await().atMost(TIMEOUT).until(() -> statusOf(failedId) == EmbeddingStatus.FAILED);
		String laterId = post("Phone Y");

		await().atMost(TIMEOUT).until(() -> statusOf(laterId) == EmbeddingStatus.DONE);
	}

	@Test
	void recordIsEmbeddedAfterAMessageThatBreaksTheListener() {
		redisTemplate.opsForStream()
			.add(StreamRecords.string(Map.of("unexpected", "x")).withStreamKey(RecordEmbeddingQueue.STREAM_KEY));

		String id = post("Phone X");

		await().atMost(TIMEOUT).until(() -> statusOf(id) == EmbeddingStatus.DONE);
	}

	@Test
	void setWithoutTemplateEnqueuesNothing() {
		assertNothingEnqueuedWithTemplate(null);
	}

	@Test
	void blankTemplateEnqueuesNothing() {
		assertNothingEnqueuedWithTemplate("   ");
	}

	@Test
	void firstTemplateEmbedsPendingRecords() {
		set.setContentTemplate(null);
		setRepository.save(set);
		String id = post("Phone X");

		assertThat(putTemplate("Sản phẩm {{name}}")).hasStatus(200);

		await().atMost(TIMEOUT).until(() -> statusOf(id) == EmbeddingStatus.DONE);
		assertThat(pointCountOfRecord(id)).isPositive();
	}

	@Test
	void changedTemplateEmbedsRecordsAgain() {
		String id = saveRecordWithStatus(EmbeddingStatus.DONE);

		assertThat(putTemplate("Tên: {{name}}")).hasStatus(200);

		await().atMost(TIMEOUT).until(() -> statusOf(id) == EmbeddingStatus.DONE);
		assertThat(pointCountOfRecord(id)).isPositive();
	}

	@Test
	void sameTemplateEnqueuesNothing() {
		String id = saveRecordWithStatus(EmbeddingStatus.DONE);
		long sizeBefore = streamSize();

		assertThat(putTemplate("Sản phẩm {{name}}")).hasStatus(200);

		assertThat(streamSize()).isEqualTo(sizeBefore);
		assertThat(statusOf(id)).isEqualTo(EmbeddingStatus.DONE);
	}

	@Test
	void rejectedFirstTemplateEnqueuesNothing() {
		set.setContentTemplate(null);
		setRepository.save(set);
		saveRecordWithStatus(EmbeddingStatus.PENDING);
		long sizeBefore = streamSize();

		assertThat(putTemplate("{{nmae}}")).hasStatus(400);

		assertThat(streamSize()).isEqualTo(sizeBefore);
	}

	@Test
	void firstTemplateEnqueuesNoRecordOfOtherSets() {
		set.setContentTemplate(null);
		setRepository.save(set);
		saveRecordWithStatus(EmbeddingStatus.PENDING);
		set = setRepository.save(newSetWithoutTemplate());
		long sizeBefore = streamSize();

		assertThat(putTemplate("Sản phẩm {{name}}")).hasStatus(200);

		assertThat(streamSize()).isEqualTo(sizeBefore);
	}

	private void assertNothingEnqueuedWithTemplate(String contentTemplate) {
		set.setContentTemplate(contentTemplate);
		setRepository.save(set);
		long sizeBefore = streamSize();

		String id = post("Phone X");

		assertThat(streamSize()).isEqualTo(sizeBefore);
		assertThat(statusOf(id)).isEqualTo(EmbeddingStatus.PENDING);
	}

	private String post(String name) {
		byte[] body = mvc.post().uri("/api/knowledge-sets/{setId}/records", set.getId())
			.contentType(APPLICATION_JSON)
			.content("{\"values\":{\"name\":\"" + name + "\"}}")
			.exchange()
			.getResponse()
			.getContentAsByteArray();
		return JsonPath.read(new String(body, StandardCharsets.UTF_8), "$.id");
	}

	private MvcTestResult putTemplate(String contentTemplate) {
		return mvc.put().uri("/api/knowledge-sets/{setId}/content-template", set.getId())
			.contentType(APPLICATION_JSON)
			.content("{\"contentTemplate\":\"" + contentTemplate + "\"}")
			.exchange();
	}

	private String saveRecordWithStatus(EmbeddingStatus status) {
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(set.getId());
		knowledgeRecord.getValues().put("name", "Phone X");
		knowledgeRecord.getEmbedding().setStatus(status);
		return recordRepository.save(knowledgeRecord).getId();
	}

	private EmbeddingStatus statusOf(String id) {
		return recordRepository.findById(id).orElseThrow().getEmbedding().getStatus();
	}

	private long streamSize() {
		Long size = redisTemplate.opsForStream().size(RecordEmbeddingQueue.STREAM_KEY);
		return size == null ? 0 : size;
	}

	private int pointCountOfRecord(String recordId) {
		SearchRequest request = SearchRequest.builder()
			.query("content")
			.topK(100)
			.filterExpression("recordId == '" + recordId + "'")
			.build();
		return vectorStore.similaritySearch(request).size();
	}

	private KnowledgeSet newSetWithoutTemplate() {
		KnowledgeSet knowledgeSet = newSet();
		knowledgeSet.setContentTemplate(null);
		return knowledgeSet;
	}

	private KnowledgeSet newSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet knowledgeSet = new KnowledgeSet();
		knowledgeSet.setTemplateId(templateRepository.save(template).getId());
		knowledgeSet.setName("Điện thoại");
		knowledgeSet.setContentTemplate("Sản phẩm {{name}}");
		knowledgeSet.getFields().add(new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true));
		return knowledgeSet;
	}
}
