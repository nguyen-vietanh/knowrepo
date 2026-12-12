package com.knowrepo.knowledgerecord.recordimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
class RecordImportApiTest {

	private static final String MISSING_ID = "507f1f77bcf86cd799439011";
	private static final byte[] CSV = "name\nPhone X\n".getBytes(StandardCharsets.UTF_8);

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private KnowledgeTemplateRepository templateRepository;

	@Autowired
	private KnowledgeSetRepository setRepository;

	@Autowired
	private RecordImportRepository recordImportRepository;

	@Autowired
	private RecordImportFileStore recordImportFileStore;

	@MockitoBean
	private RecordImportQueue recordImportQueue;

	private KnowledgeSet set;

	@BeforeEach
	void clearCollectionsAndCreateSet() {
		recordImportRepository.deleteAll();
		setRepository.deleteAll();
		templateRepository.deleteAll();
		set = setRepository.save(newSet());
	}

	@Test
	void uploadReturnsPendingImport() {
		MvcTestResult result = upload(set.getId());

		assertThat(result).hasStatus(202);
		assertThat(result).bodyJson().extractingPath("$.setId").isEqualTo(set.getId());
		assertThat(result).bodyJson().extractingPath("$.fileName").isEqualTo("products.csv");
		assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("PENDING");
		assertThat(result).bodyJson().extractingPath("$.importedCount").isEqualTo(0);
		assertThat(result).bodyJson().extractingPath("$.errors").asArray().isEmpty();
		assertThat(result).bodyJson().extractingPath("$.createdAt").isNotNull();
		assertThat(result.getResponse().getHeader("Location")).isEqualTo("/api/record-imports/" + idOf(result));
	}

	@Test
	void uploadStoresFileAndQueuesImport() {
		String id = idOf(upload(set.getId()));

		assertThat(recordImportFileStore.read(id)).isEqualTo(CSV);
		verify(recordImportQueue).enqueue(id);
	}

	@Test
	void uploadToMissingSetIsNotFound() {
		MvcTestResult result = upload(MISSING_ID);

		assertThat(result).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("SET_NOT_FOUND");
		assertThat(recordImportRepository.count()).isZero();
	}

	@Test
	void uploadWithoutFileIsBadRequest() {
		MvcTestResult result = mvc.post().uri("/api/knowledge-sets/{setId}/records/import", set.getId())
			.multipart()
			.file(new MockMultipartFile("other", "products.csv", "text/csv", CSV))
			.exchange();

		assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
	}

	@Test
	void getReturnsImport() {
		MvcTestResult uploaded = upload(set.getId());

		MvcTestResult result = mvc.get().uri(uploaded.getResponse().getHeader("Location")).exchange();

		assertThat(result).hasStatus(200);
		assertThat(result).bodyJson().extractingPath("$.id").isEqualTo(idOf(uploaded));
		assertThat(result).bodyJson().extractingPath("$.setId").isEqualTo(set.getId());
		assertThat(result).bodyJson().extractingPath("$.fileName").isEqualTo("products.csv");
		assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("PENDING");
		assertThat(result).bodyJson().extractingPath("$.errors").asArray().isEmpty();
	}

	@Test
	void getMissingImportIsNotFound() {
		for (String id : List.of(MISSING_ID, "abc")) {
			MvcTestResult result = mvc.get().uri("/api/record-imports/{id}", id).exchange();

			assertThat(result).hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("IMPORT_NOT_FOUND");
		}
	}

	private MvcTestResult upload(String setId) {
		return mvc.post().uri("/api/knowledge-sets/{setId}/records/import", setId)
			.multipart()
			.file(new MockMultipartFile("file", "products.csv", "text/csv", CSV))
			.exchange();
	}

	private String idOf(MvcTestResult result) {
		return JsonPath.read(new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8), "$.id");
	}

	private KnowledgeSet newSet() {
		KnowledgeTemplate template = new KnowledgeTemplate();
		template.setName("Sản phẩm");
		KnowledgeSet knowledgeSet = new KnowledgeSet();
		knowledgeSet.setTemplateId(templateRepository.save(template).getId());
		knowledgeSet.setName("Điện thoại");
		knowledgeSet.getFields().add(new KnowledgeField("name", "Tên", KnowledgeFieldType.TEXT, true));
		return knowledgeSet;
	}
}
