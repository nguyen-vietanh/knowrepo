package com.knowrepo.knowledgeset.contenttemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.time.Duration;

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
import com.knowrepo.knowledgerecord.embedding.EmbeddingStatus;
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
class ContentTemplateRecordsResetApiTest {

	private static final Duration TIMEOUT = Duration.ofSeconds(20);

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
	void createSetWithField() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		setId = saveSet(null).getId();
	}

	@Test
	void changedTemplateEmbedsFailedRecordsAgain() {
		setId = saveSet("{{name}}").getId();
		String failed = saveRecord(setId, EmbeddingStatus.FAILED, "boom");

		assertThat(putTemplate("Tên: {{name}}")).hasStatus(200);

		await().atMost(TIMEOUT).until(() -> storedStatus(failed) == EmbeddingStatus.DONE);
		assertThat(recordRepository.findById(failed).orElseThrow().getEmbedding().getError()).isNull();
	}

	@Test
	void sameTemplateKeepsRecordStatus() {
		setId = saveSet("{{name}}").getId();
		String done = saveRecord(setId, EmbeddingStatus.DONE, null);

		assertThat(putTemplate("{{name}}")).hasStatus(200);

		assertThat(storedStatus(done)).isEqualTo(EmbeddingStatus.DONE);
	}

	@Test
	void otherSetsKeepRecordStatus() {
		String other = saveRecord(saveSet(null).getId(), EmbeddingStatus.DONE, null);

		assertThat(putTemplate("{{name}}")).hasStatus(200);

		assertThat(storedStatus(other)).isEqualTo(EmbeddingStatus.DONE);
	}

	@Test
	void rejectedTemplateKeepsRecordStatus() {
		String done = saveRecord(setId, EmbeddingStatus.DONE, null);

		assertThat(putTemplate("{{nmae}}")).hasStatus(400);

		assertThat(storedStatus(done)).isEqualTo(EmbeddingStatus.DONE);
	}

	private EmbeddingStatus storedStatus(String recordId) {
		return recordRepository.findById(recordId).orElseThrow().getEmbedding().getStatus();
	}

	private MvcTestResult putTemplate(String contentTemplate) {
		return mvc.put().uri("/api/knowledge-sets/{setId}/content-template", setId)
			.contentType(APPLICATION_JSON)
			.content("{\"contentTemplate\":\"" + contentTemplate + "\"}")
			.exchange();
	}

	private KnowledgeSet saveSet(String contentTemplate) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateRepository.save(template).getId());
		set.setName("Điện thoại");
		set.getFields().add(new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true));
		set.setContentTemplate(contentTemplate);
		return setRepository.save(set);
	}

	private String saveRecord(String recordSetId, EmbeddingStatus status, String error) {
		KnowledgeRecord record = new KnowledgeRecord();
		record.setSetId(recordSetId);
		record.getValues().put("name", "Phone X");
		record.getEmbedding().setStatus(status);
		record.getEmbedding().setError(error);
		return recordRepository.save(record).getId();
	}
}
