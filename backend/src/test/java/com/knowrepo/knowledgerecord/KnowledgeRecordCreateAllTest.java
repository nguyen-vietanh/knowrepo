package com.knowrepo.knowledgerecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Limit;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.knowledgerecord.embedding.EmbeddingStatus;
import com.knowrepo.knowledgerecord.embedding.RecordEmbeddingQueue;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class KnowledgeRecordCreateAllTest {

	private static final List<Map<String, Object>> VALUES = List.of(
		Map.of("name", "Phone X", "price", 12000000L),
		Map.of("name", "Phone Y"));

	@Autowired
	private KnowledgeRecordService knowledgeRecordService;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private KnowledgeRecordRepository recordRepository;

	@MockitoSpyBean
	private RecordEmbeddingQueue recordEmbeddingQueue;

	@BeforeEach
	void clearCollections() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
	}

	@Test
	void savesEveryRecordInTheSet() {
		KnowledgeSet set = saveSet("Sản phẩm {{name}}.");

		int count = knowledgeRecordService.createAll(set, VALUES);

		assertThat(count).isEqualTo(2);
		List<KnowledgeRecord> saved = recordsOf(set);
		assertThat(saved).extracting(KnowledgeRecord::getValues).containsExactlyInAnyOrderElementsOf(VALUES);
		assertThat(saved).extracting(knowledgeRecord -> knowledgeRecord.getEmbedding().getStatus())
			.containsOnly(EmbeddingStatus.PENDING);
	}

	@Test
	void queuesEmbeddingWhenSetHasTemplate() {
		KnowledgeSet set = saveSet("Sản phẩm {{name}}.");

		knowledgeRecordService.createAll(set, VALUES);

		for (KnowledgeRecord knowledgeRecord : recordsOf(set)) {
			verify(recordEmbeddingQueue).enqueue(knowledgeRecord.getId());
		}
	}

	@Test
	void queuesNothingWithoutTemplate() {
		knowledgeRecordService.createAll(saveSet(null), VALUES);
		knowledgeRecordService.createAll(saveSet("   "), VALUES);

		verifyNoInteractions(recordEmbeddingQueue);
	}

	private List<KnowledgeRecord> recordsOf(KnowledgeSet set) {
		return recordRepository.findBySetIdOrderByIdDesc(set.getId(), Limit.unlimited());
	}

	private KnowledgeSet saveSet(String contentTemplate) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet knowledgeSet = new KnowledgeSet();
		knowledgeSet.setTemplateId(templateRepository.save(template).getId());
		knowledgeSet.setName("Điện thoại");
		knowledgeSet.setContentTemplate(contentTemplate);
		knowledgeSet.getFields().addAll(List.of(
			new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
			new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false)));
		return setRepository.save(knowledgeSet);
	}
}
