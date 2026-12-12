package com.knowrepo.knowledgerecord.recordimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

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
class RecordImportFlowApiTest {

	private static final Duration TIMEOUT = Duration.ofSeconds(20);
	private static final String VALID_CSV = "name,price\nPhone X,1\nPhone Y,2\n";

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private RecordImportRepository recordImportRepository;

	@Autowired
	private StringRedisTemplate redisTemplate;

	private KnowledgeSet set;

	@BeforeEach
	void clearCollectionsAndCreateSet() {
		recordImportRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		set = setRepository.save(newSet());
	}

	@Test
	void uploadedFileIsImported() {
		String location = upload(VALID_CSV);

		await().atMost(TIMEOUT).until(() -> "DONE".equals(read(location, "$.status")));
		assertThat((Integer) read(location, "$.importedCount")).isEqualTo(2);
	}

	@Test
	void uploadedInvalidFileFails() {
		String location = upload("name,colour\nA,red\n");

		await().atMost(TIMEOUT).until(() -> "FAILED".equals(read(location, "$.status")));
		assertThat((String) read(location, "$.errors[0].code")).isEqualTo("UNKNOWN_FIELD");
	}

	@Test
	void importIsProcessedAfterAMessageThatBreaksTheListener() {
		redisTemplate.opsForStream()
			.add(StreamRecords.string(Map.of("unexpected", "x")).withStreamKey(RecordImportQueue.STREAM_KEY));

		String location = upload(VALID_CSV);

		await().atMost(TIMEOUT).until(() -> "DONE".equals(read(location, "$.status")));
	}

	private String upload(String csv) {
		byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
		return mvc.post().uri("/api/knowledge-sets/{setId}/records/import", set.getId())
			.multipart()
			.file(new MockMultipartFile("file", "products.csv", "text/csv", bytes))
			.exchange()
			.getResponse()
			.getHeader("Location");
	}

	private <T> T read(String location, String path) {
		byte[] body = mvc.get().uri(location).exchange().getResponse().getContentAsByteArray();
		return JsonPath.read(new String(body, StandardCharsets.UTF_8), path);
	}

	private KnowledgeSet newSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet knowledgeSet = new KnowledgeSet();
		knowledgeSet.setTemplateId(templateRepository.save(template).getId());
		knowledgeSet.setName("Điện thoại");
		knowledgeSet.getFields().addAll(List.of(
			new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
			new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false)));
		return knowledgeSet;
	}
}
