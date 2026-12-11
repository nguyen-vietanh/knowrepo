package com.knowrepo.knowledgeset.field;

import static org.assertj.core.api.Assertions.assertThat;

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
class KnowledgeFieldTemplateRuleApiTest {

	private static final List<KnowledgeField> FIELDS = List.of(
		new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
		new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false));

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private KnowledgeRecordRepository recordRepository;

	@BeforeEach
	void cleanDatabase() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
	}

	@Test
	void usedFieldCannotBeDeleted() {
		String setId = saveSet("Sản phẩm {{name}}");

		assertThat(deleteField(setId, "name")).hasStatus(409).bodyJson().isStrictlyEqualTo(
			"{\"code\":\"FIELD_IN_TEMPLATE\",\"message\":\"Cannot delete field name: the content template of knowledge set "
				+ setId + " uses it\",\"errors\":[]}");
		assertThat(setRepository.findById(setId).orElseThrow().getFields()).isEqualTo(FIELDS);
	}

	@Test
	void unusedFieldCanBeDeleted() {
		assertThat(deleteField(saveSet("Sản phẩm {{name}}"), "price")).hasStatus(204);
	}

	@Test
	void setWithoutTemplateDoesNotBlockDelete() {
		assertThat(deleteField(saveSet(null), "name")).hasStatus(204);
	}

	@Test
	void notExactPlaceholderDoesNotBlockDelete() {
		assertThat(deleteField(saveSet("{{ name }}"), "name")).hasStatus(204);
	}

	@Test
	void missingFieldIsFoundBeforeTemplateRule() {
		assertThat(deleteField(saveSet("{{name}}"), "nope")).hasStatus(404)
			.bodyJson().extractingPath("$.code").isEqualTo("FIELD_NOT_FOUND");
	}

	@Test
	void templateRuleIsCheckedBeforeRecordsRule() {
		String setId = saveSet("{{name}}");
		KnowledgeRecord record = new KnowledgeRecord();
		record.setSetId(setId);
		record.getValues().put("name", "Phone X");
		recordRepository.save(record);

		assertThat(deleteField(setId, "name")).hasStatus(409)
			.bodyJson().extractingPath("$.code").isEqualTo("FIELD_IN_TEMPLATE");
	}

	private MvcTestResult deleteField(String setId, String key) {
		return mvc.delete().uri("/api/knowledge-sets/{setId}/fields/{key}", setId, key).exchange();
	}

	private String saveSet(String contentTemplate) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateRepository.save(template).getId());
		set.setName("Điện thoại");
		set.getFields().addAll(FIELDS);
		set.setContentTemplate(contentTemplate);
		return setRepository.save(set).getId();
	}
}
