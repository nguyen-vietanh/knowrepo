package com.knowrepo.knowledgetemplate;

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
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeTemplateDeleteApiTest {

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

	@BeforeEach
	void clearData() {
		templateRepository.deleteAll();
		setRepository.deleteAll();
		recordRepository.deleteAll();
	}

	@Test
	void deleteRemovesTemplateAndEverythingInside() {
		SavedTree doomed = saveTree("Doomed");

		assertThat(mvc.delete().uri("/api/knowledge-templates/{id}", doomed.templateId())).hasStatus(204);

		assertThat(templateRepository.existsById(doomed.templateId())).isFalse();
		assertThat(setRepository.existsById(doomed.setId())).isFalse();
		assertThat(recordRepository.existsById(doomed.recordId())).isFalse();
		assertThat(pointCountOf(doomed.templateId())).isZero();
	}

	@Test
	void deleteKeepsOtherTemplates() {
		SavedTree doomed = saveTree("Doomed");
		SavedTree kept = saveTree("Kept");

		mvc.delete().uri("/api/knowledge-templates/{id}", doomed.templateId()).exchange();

		assertThat(templateRepository.existsById(kept.templateId())).isTrue();
		assertThat(setRepository.existsById(kept.setId())).isTrue();
		assertThat(recordRepository.existsById(kept.recordId())).isTrue();
		assertThat(pointCountOf(kept.templateId())).isEqualTo(1);
	}

	@Test
	void deleteMissingTemplateIsNotFound() {
		assertThat(mvc.delete().uri("/api/knowledge-templates/507f1f77bcf86cd799439011"))
				.hasStatus(404)
				.bodyJson().extractingPath("$.code").isEqualTo("TEMPLATE_NOT_FOUND");
	}

	@Test
	void deleteMalformedIdIsNotFound() {
		assertThat(mvc.delete().uri("/api/knowledge-templates/abc"))
				.hasStatus(404)
				.bodyJson().extractingPath("$.code").isEqualTo("TEMPLATE_NOT_FOUND");
	}

	@Test
	void deleteTemplateWithoutSetsSucceeds() {
		String templateId = saveTemplate("Empty");

		assertThat(mvc.delete().uri("/api/knowledge-templates/{id}", templateId)).hasStatus(204);

		assertThat(templateRepository.existsById(templateId)).isFalse();
	}

	private SavedTree saveTree(String name) {
		String templateId = saveTemplate(name);
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateId);
		set.setName(name + " set");
		String setId = setRepository.save(set).getId();
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(setId);
		String recordId = recordRepository.save(knowledgeRecord).getId();
		Map<String, Object> metadata = Map.of("recordId", recordId, "setId", setId, "templateId", templateId);
		vectorStore.add(List.of(new Document(name + " content", metadata)));
		return new SavedTree(templateId, setId, recordId);
	}

	private String saveTemplate(String name) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName(name);
		return templateRepository.save(template).getId();
	}

	private int pointCountOf(String templateId) {
		SearchRequest request = SearchRequest.builder()
				.query("content")
				.topK(10)
				.filterExpression("templateId == '" + templateId + "'")
				.build();
		return vectorStore.similaritySearch(request).size();
	}

	private record SavedTree(String templateId, String setId, String recordId) {
	}
}
