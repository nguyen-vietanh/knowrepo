package com.knowrepo.knowledgeset;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.knowledgerecord.KnowledgeRecord;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeSetDeleteApiTest {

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

	private String templateId;

	@BeforeEach
	void clearDataAndCreateTemplate() {
		templateRepository.deleteAll();
		setRepository.deleteAll();
		recordRepository.deleteAll();
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		templateId = templateRepository.save(template).getId();
	}

	@Test
	void deleteRemovesSetRecordsAndPoints() {
		SavedSet doomed = saveSet("Doomed");

		assertThat(mvc.delete().uri("/api/knowledge-sets/{id}", doomed.setId())).hasStatus(204);

		assertThat(setRepository.existsById(doomed.setId())).isFalse();
		assertThat(recordRepository.existsById(doomed.recordId())).isFalse();
		assertThat(pointCountOfSet(doomed.setId())).isZero();
	}

	@Test
	void deleteKeepsSiblingSets() {
		SavedSet doomed = saveSet("Doomed");
		SavedSet kept = saveSet("Kept");

		mvc.delete().uri("/api/knowledge-sets/{id}", doomed.setId()).exchange();

		assertThat(templateRepository.existsById(templateId)).isTrue();
		assertThat(setRepository.existsById(kept.setId())).isTrue();
		assertThat(recordRepository.existsById(kept.recordId())).isTrue();
		assertThat(pointCountOfSet(kept.setId())).isEqualTo(1);
	}

	@Test
	void deleteMissingSetIsNotFound() {
		assertThat(mvc.delete().uri("/api/knowledge-sets/507f1f77bcf86cd799439011"))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	@Test
	void deleteMalformedIdIsNotFound() {
		assertThat(mvc.delete().uri("/api/knowledge-sets/abc"))
			.hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
	}

	private SavedSet saveSet(String name) {
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateId);
		set.setName(name);
		String setId = setRepository.save(set).getId();
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(setId);
		String recordId = recordRepository.save(knowledgeRecord).getId();
		Map<String, Object> metadata = Map.of("recordId", recordId, "setId", setId, "templateId", templateId);
		vectorStore.add(List.of(new Document(name + " content", metadata)));
		return new SavedSet(setId, recordId);
	}

	private int pointCountOfSet(String setId) {
		SearchRequest request = SearchRequest.builder()
			.query("content")
			.topK(10)
			.filterExpression("setId == '" + setId + "'")
			.build();
		return vectorStore.similaritySearch(request).size();
	}

	private record SavedSet(String setId, String recordId) {
	}
}
