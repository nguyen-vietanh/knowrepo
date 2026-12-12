package com.knowrepo.knowledgerecord.recordimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Limit;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.error.ErrorDetail;
import com.knowrepo.error.FieldErrorCode;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgerecord.KnowledgeRecordService;
import com.knowrepo.knowledgerecord.embedding.RecordEmbeddingQueue;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;
import com.knowrepo.knowledgetemplate.KnowledgeTemplate;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class RecordImportWorkerTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";
	private static final String VALID_CSV = "name,price\nPhone X,1\nPhone Y,2\n";
	private static final String INVALID_CSV = "name,price\nA,1\nB,x\n";

	@Autowired
	private RecordImportWorker recordImportWorker;

	@Autowired
	private RecordImportRepository recordImportRepository;

	@Autowired
	private RecordImportFileStore recordImportFileStore;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private KnowledgeRecordRepository recordRepository;

	@MockitoSpyBean
	private RecordEmbeddingQueue recordEmbeddingQueue;

	@MockitoSpyBean
	private KnowledgeRecordService knowledgeRecordService;

	private KnowledgeSet set;

	@BeforeEach
	void clearCollectionsAndCreateSet() {
		recordImportRepository.deleteAll();
		recordRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		set = setRepository.save(newSet());
	}

	@Test
	void validFileImportsAllRecords() {
		String id = saveImportWithFile(VALID_CSV);

		recordImportWorker.process(id);

		RecordImport recordImport = reload(id);
		assertThat(recordImport.getStatus()).isEqualTo(RecordImportStatus.DONE);
		assertThat(recordImport.getImportedCount()).isEqualTo(2);
		assertThat(recordImport.getErrors()).isEmpty();
		assertThat(recordCount()).isEqualTo(2);
	}

	@Test
	void invalidRowImportsNothing() {
		String id = saveImportWithFile(INVALID_CSV);

		recordImportWorker.process(id);

		RecordImport recordImport = reload(id);
		assertThat(recordImport.getStatus()).isEqualTo(RecordImportStatus.FAILED);
		assertThat(recordImport.getErrors()).containsExactly(new ErrorDetail(FieldErrorCode.INVALID_TYPE,
			List.of("price"), Map.of("type", "NUMBER", "row", 3L)));
		assertThat(recordCount()).isZero();
		verifyNoInteractions(recordEmbeddingQueue);
	}

	@Test
	void fileIsDeletedAfterProcessing() {
		for (String csv : List.of(VALID_CSV, INVALID_CSV)) {
			String id = saveImportWithFile(csv);

			recordImportWorker.process(id);

			assertThatThrownBy(() -> recordImportFileStore.read(id)).isInstanceOf(UncheckedIOException.class);
		}
	}

	@Test
	void missingFileFailsWithoutErrors() {
		String id = saveImport();

		recordImportWorker.process(id);

		assertFailedWithoutErrors(id);
	}

	@Test
	void deletedSetFailsWithoutErrors() {
		String id = saveImportWithFile(VALID_CSV);
		setRepository.deleteAll();

		recordImportWorker.process(id);

		assertFailedWithoutErrors(id);
		assertThatThrownBy(() -> recordImportFileStore.read(id)).isInstanceOf(UncheckedIOException.class);
	}

	@Test
	void importIsProcessedOnlyOnce() {
		String id = saveImportWithFile(VALID_CSV);

		recordImportWorker.process(id);
		recordImportWorker.process(id);

		assertThat(recordCount()).isEqualTo(2);
		assertThat(reload(id).getStatus()).isEqualTo(RecordImportStatus.DONE);
	}

	@Test
	void importNotPendingIsSkipped() {
		String id = saveImportWithFile(VALID_CSV);
		RecordImport recordImport = reload(id);
		recordImport.setStatus(RecordImportStatus.PROCESSING);
		recordImportRepository.save(recordImport);

		recordImportWorker.process(id);

		assertThat(reload(id).getStatus()).isEqualTo(RecordImportStatus.PROCESSING);
		assertThat(recordCount()).isZero();
	}

	@Test
	void missingImportIsSkipped() {
		assertThatCode(() -> recordImportWorker.process(MISSING_ID)).doesNotThrowAnyException();
	}

	@Test
	void saveFailureKeepsProcessingAndDeletesFile() {
		doThrow(new RuntimeException("mongo down")).when(knowledgeRecordService).createAll(any(), anyList());
		String id = saveImportWithFile(VALID_CSV);

		assertThatCode(() -> recordImportWorker.process(id)).doesNotThrowAnyException();

		assertThat(reload(id).getStatus()).isEqualTo(RecordImportStatus.PROCESSING);
		assertThatThrownBy(() -> recordImportFileStore.read(id)).isInstanceOf(UncheckedIOException.class);
	}

	private void assertFailedWithoutErrors(String id) {
		RecordImport recordImport = reload(id);
		assertThat(recordImport.getStatus()).isEqualTo(RecordImportStatus.FAILED);
		assertThat(recordImport.getErrors()).isEmpty();
	}

	private String saveImportWithFile(String csv) {
		String id = saveImport();
		byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
		recordImportFileStore.save(id, new MockMultipartFile("file", "products.csv", "text/csv", bytes));
		return id;
	}

	private String saveImport() {
		RecordImport recordImport = new RecordImport();
		recordImport.setId(new ObjectId().toHexString());
		recordImport.setSetId(set.getId());
		recordImport.setFileName("products.csv");
		return recordImportRepository.save(recordImport).getId();
	}

	private RecordImport reload(String id) {
		return recordImportRepository.findById(id).orElseThrow();
	}

	private int recordCount() {
		return recordRepository.findBySetIdOrderByIdDesc(set.getId(), Limit.unlimited()).size();
	}

	private KnowledgeSet newSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet knowledgeSet = new KnowledgeSet();
		knowledgeSet.setTemplateId(templateRepository.save(template).getId());
		knowledgeSet.setName("Điện thoại");
		knowledgeSet.setContentTemplate("Sản phẩm {{name}} có giá {{price}} đồng.");
		knowledgeSet.getFields().addAll(List.of(
			new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true),
			new KnowledgeField("price", "Giá", KnowledgeFieldType.NUMBER, false)));
		return knowledgeSet;
	}
}
