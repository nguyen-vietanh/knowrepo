package com.knowrepo.knowledgerecord;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Limit;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.knowrepo.MongoIndexes;
import com.knowrepo.TestcontainersConfiguration;
import com.knowrepo.config.MongoAuditingConfig;
import com.knowrepo.knowledgerecord.embedding.EmbeddingStatus;
import com.knowrepo.knowledgerecord.embedding.RecordEmbedding;

@DataMongoTest
@Import({ TestcontainersConfiguration.class, MongoAuditingConfig.class })
class KnowledgeRecordRepositoryTest {

	private static final String SET_A = new ObjectId().toHexString();
	private static final String SET_B = new ObjectId().toHexString();
	private static final String SET_C = new ObjectId().toHexString();

	@Autowired
	private KnowledgeRecordRepository repository;

	@Autowired
	private MongoTemplate mongoTemplate;

	@BeforeEach
	void clearCollection() {
		repository.deleteAll();
	}

	@Test
	void newRecordStartsPending() {
		KnowledgeRecord saved = repository.save(recordIn(SET_A));

		assertThat(saved.getEmbedding().getStatus()).isEqualTo(EmbeddingStatus.PENDING);
	}

	@Test
	void valuesKeepTheirTypes() {
		Date releasedOn = Date.from(Instant.parse("2026-01-15T00:00:00Z"));
		KnowledgeRecord record = recordIn(SET_A);
		record.setValues(Map.of("name", "Phone X", "price", 12000000, "inStock", true, "releasedOn", releasedOn));

		KnowledgeRecord found = repository.findById(repository.save(record).getId()).orElseThrow();

		assertThat(found.getValues().get("price")).isEqualTo(12000000);
		assertThat(found.getValues().get("inStock")).isEqualTo(true);
		assertThat(found.getValues().get("releasedOn")).isEqualTo(releasedOn);
	}

	@Test
	void setIdIsStoredAsObjectId() {
		KnowledgeRecord saved = repository.save(recordIn(SET_A));

		Document raw = mongoTemplate.getCollection("knowledge_records")
				.find(new Document("_id", new ObjectId(saved.getId())))
				.first();

		assertThat(raw.get("setId")).isEqualTo(new ObjectId(SET_A));
	}

	@Test
	void pagesDoNotOverlap() {
		List<String> savedIds = saveRecords(SET_A, 5);

		List<KnowledgeRecord> firstPage = repository.findBySetIdOrderByIdDesc(SET_A, Limit.of(2));
		String lastId = firstPage.getLast().getId();
		List<KnowledgeRecord> secondPage = repository.findBySetIdAndIdLessThanOrderByIdDesc(SET_A, lastId,
				Limit.of(2));

		assertThat(firstPage).extracting(KnowledgeRecord::getId)
				.containsExactly(savedIds.get(4), savedIds.get(3));
		assertThat(secondPage).extracting(KnowledgeRecord::getId)
				.containsExactly(savedIds.get(2), savedIds.get(1));
	}

	@Test
	void countBySetIdAndEmbeddingStatusCountsOnlyMatchingRecords() {
		repository.save(recordIn(SET_A, EmbeddingStatus.FAILED));
		repository.save(recordIn(SET_A, EmbeddingStatus.DONE));
		repository.save(recordIn(SET_B, EmbeddingStatus.FAILED));

		assertThat(repository.countBySetIdAndEmbeddingStatus(SET_A, EmbeddingStatus.FAILED)).isEqualTo(1);
	}

	@Test
	void markAllPendingBySetIdTouchesOnlyThatSet() {
		repository.save(recordIn(SET_A, EmbeddingStatus.DONE));
		repository.save(recordIn(SET_A, EmbeddingStatus.FAILED));
		repository.save(recordIn(SET_B, EmbeddingStatus.DONE));

		long modified = repository.markAllPendingBySetId(SET_A);

		assertThat(modified).isEqualTo(2);
		assertThat(repository.countBySetIdAndEmbeddingStatus(SET_A, EmbeddingStatus.PENDING)).isEqualTo(2);
		assertThat(repository.countBySetIdAndEmbeddingStatus(SET_B, EmbeddingStatus.DONE)).isEqualTo(1);
	}

	@Test
	void markAllPendingBySetIdClearsError() {
		KnowledgeRecord failed = recordIn(SET_A, EmbeddingStatus.FAILED);
		failed.getEmbedding().setError("boom");
		String id = repository.save(failed).getId();

		repository.markAllPendingBySetId(SET_A);

		RecordEmbedding embedding = repository.findById(id).orElseThrow().getEmbedding();
		assertThat(embedding.getStatus()).isEqualTo(EmbeddingStatus.PENDING);
		assertThat(embedding.getError()).isNull();
	}

	@Test
	void deleteBySetIdKeepsOtherSets() {
		repository.save(recordIn(SET_A));
		repository.save(recordIn(SET_B));

		repository.deleteBySetId(SET_A);

		assertThat(repository.findAll()).extracting(KnowledgeRecord::getSetId).containsExactly(SET_B);
	}

	@Test
	void deleteBySetIdInKeepsOtherSets() {
		repository.save(recordIn(SET_A));
		repository.save(recordIn(SET_B));
		repository.save(recordIn(SET_C));

		repository.deleteBySetIdIn(List.of(SET_A, SET_B));

		assertThat(repository.findAll()).extracting(KnowledgeRecord::getSetId).containsExactly(SET_C);
	}

	@Test
	void paginationAndStatusIndexesExist() {
		assertThat(MongoIndexes.keysOf(mongoTemplate, KnowledgeRecord.class))
				.contains("setId:ASC,_id:DESC", "setId:ASC,embedding.status:ASC");
	}

	private KnowledgeRecord recordIn(String setId) {
		KnowledgeRecord record = new KnowledgeRecord();
		record.setSetId(setId);
		return record;
	}

	private KnowledgeRecord recordIn(String setId, EmbeddingStatus status) {
		KnowledgeRecord record = recordIn(setId);
		record.getEmbedding().setStatus(status);
		return record;
	}

	private List<String> saveRecords(String setId, int count) {
		List<String> ids = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			ids.add(repository.save(recordIn(setId)).getId());
		}
		return ids;
	}

}
