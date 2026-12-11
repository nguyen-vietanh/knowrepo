package com.knowrepo.knowledgerecord.embedding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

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
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class RecordEmbeddingWorkerTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";

	@Autowired
	private RecordEmbeddingWorker worker;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private KnowledgeRecordRepository recordRepository;

	@MockitoSpyBean
	private VectorStore vectorStore;

	private KnowledgeSet set;

	@BeforeEach
	void clearCollectionsAndCreateSet() {
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		set = setRepository.save(newSet("Sản phẩm {{name}} có giá {{price}} đồng."));
	}

	@Test
	void embedMarksDoneWithChunks() {
		String id = saveRecord(Map.of("name", "Phone X", "price", 12000000L));

		worker.embed(id);

		RecordEmbedding embedding = reload(id).getEmbedding();
		assertThat(embedding.getStatus()).isEqualTo(EmbeddingStatus.DONE);
		assertThat(embedding.getChunkCount()).isPositive().isEqualTo(pointsOf(id).size());
		assertThat(embedding.getError()).isNull();
		assertThat(embedding.getUpdatedAt()).isNotNull();
	}

	@Test
	void pointsCarryRecordSetAndTemplateIds() {
		String id = saveRecord(Map.of("name", "Phone X", "price", 12000000L));

		worker.embed(id);

		List<Document> points = pointsOf(id);
		assertThat(points).allSatisfy(point -> assertThat(point.getMetadata())
			.containsEntry("recordId", id)
			.containsEntry("setId", set.getId())
			.containsEntry("templateId", set.getTemplateId()));
		assertThat(points).map(point -> ((Number) point.getMetadata().get("chunkIndex")).intValue())
			.containsExactlyInAnyOrderElementsOf(IntStream.range(0, points.size()).boxed().toList());
	}

	@Test
	void pointTextIsTheRenderedContent() {
		String id = saveRecord(Map.of("name", "Phone X", "price", 12000000L));

		worker.embed(id);

		assertThat(pointsOf(id)).singleElement()
			.satisfies(point -> assertThat(point.getText()).contains("Sản phẩm Phone X có giá 12000000 đồng."));
	}

	@Test
	void longContentIsSplitIntoSeveralChunks() {
		useTemplate("{{name}}");
		String id = saveRecord(Map.of("name", "lorem ipsum ".repeat(800)));

		worker.embed(id);

		assertThat(reload(id).getEmbedding().getChunkCount()).isGreaterThan(1);
	}

	@Test
	void embedReplacesOldPoints() {
		String id = saveRecord(Map.of("name", "Phone X", "price", 12000000L));

		worker.embed(id);
		worker.embed(id);

		assertThat(pointsOf(id)).hasSize(reload(id).getEmbedding().getChunkCount());
	}

	@Test
	void blankRenderedTextMarksDoneWithoutChunks() {
		useTemplate("{{price}}");
		String id = saveRecord(Map.of("name", "Phone X"));

		worker.embed(id);

		RecordEmbedding embedding = reload(id).getEmbedding();
		assertThat(embedding.getStatus()).isEqualTo(EmbeddingStatus.DONE);
		assertThat(embedding.getChunkCount()).isZero();
		assertThat(pointsOf(id)).isEmpty();
	}

	@Test
	void vectorStoreFailureMarksFailed() {
		doThrow(new RuntimeException("qdrant down")).when(vectorStore).add(anyList());
		String id = saveRecord(Map.of("name", "Phone X", "price", 12000000L));

		worker.embed(id);

		RecordEmbedding embedding = reload(id).getEmbedding();
		assertThat(embedding.getStatus()).isEqualTo(EmbeddingStatus.FAILED);
		assertThat(embedding.getError()).isEqualTo("qdrant down");
		assertThat(embedding.getChunkCount()).isZero();
	}

	@Test
	void recordDeletedDuringEmbeddingStaysDeleted() {
		String id = saveRecord(Map.of("name", "Phone X", "price", 12000000L));
		doAnswer(invocation -> {
			recordRepository.deleteById(id);
			return invocation.callRealMethod();
		}).when(vectorStore).add(anyList());

		worker.embed(id);

		assertThat(recordRepository.findById(id)).isEmpty();
	}

	@Test
	void valuesEditedDuringEmbeddingAreKept() {
		String id = saveRecord(Map.of("name", "Phone X", "price", 12000000L));
		doAnswer(invocation -> {
			KnowledgeRecord edited = reload(id);
			edited.setValues(Map.of("name", "Phone Y"));
			recordRepository.save(edited);
			return invocation.callRealMethod();
		}).when(vectorStore).add(anyList());

		worker.embed(id);

		assertThat(reload(id).getValues()).containsEntry("name", "Phone Y");
	}

	@Test
	void missingRecordIsSkipped() {
		assertThatCode(() -> worker.embed(MISSING_ID)).doesNotThrowAnyException();
	}

	private String saveRecord(Map<String, Object> values) {
		KnowledgeRecord knowledgeRecord = new KnowledgeRecord();
		knowledgeRecord.setSetId(set.getId());
		knowledgeRecord.setValues(values);
		return recordRepository.save(knowledgeRecord).getId();
	}

	private KnowledgeRecord reload(String id) {
		return recordRepository.findById(id).orElseThrow();
	}

	private List<Document> pointsOf(String recordId) {
		SearchRequest request = SearchRequest.builder()
			.query("content")
			.topK(100)
			.filterExpression("recordId == '" + recordId + "'")
			.build();
		return vectorStore.similaritySearch(request);
	}

	private void useTemplate(String contentTemplate) {
		set.setContentTemplate(contentTemplate);
		set = setRepository.save(set);
	}

	private KnowledgeSet newSet(String contentTemplate) {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet knowledgeSet = new KnowledgeSet();
		knowledgeSet.setTemplateId(templateRepository.save(template).getId());
		knowledgeSet.setName("Điện thoại");
		knowledgeSet.setContentTemplate(contentTemplate);
		knowledgeSet.getFields().addAll(List.of(
			new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
			new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false)));
		return knowledgeSet;
	}
}
