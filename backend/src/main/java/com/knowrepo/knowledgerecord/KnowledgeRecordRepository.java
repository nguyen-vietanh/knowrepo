package com.knowrepo.knowledgerecord;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import com.knowrepo.knowledgerecord.embedding.EmbeddingStatus;
import com.knowrepo.knowledgerecord.embedding.RecordEmbedding;

public interface KnowledgeRecordRepository extends MongoRepository<KnowledgeRecord, String> {

	List<KnowledgeRecord> findBySetIdOrderByIdDesc(String setId, Limit limit);

	List<KnowledgeRecord> findBySetIdAndIdLessThanOrderByIdDesc(String setId, String id, Limit limit);

	boolean existsBySetId(String setId);

	long countBySetIdAndEmbeddingStatus(String setId, EmbeddingStatus status);

	List<KnowledgeRecord> findBySetIdAndEmbeddingStatus(String setId, EmbeddingStatus status);

	@Query("{ 'setId': ?0 }")
	@Update("{ '$set': { 'embedding.status': 'PENDING', 'embedding.error': null } }")
	long markAllPendingBySetId(String setId);

	@Update("{ '$set': { 'embedding': ?1 } }")
	void findAndSetEmbeddingById(String id, RecordEmbedding embedding);

	void deleteBySetId(String setId);

	void deleteBySetIdIn(Collection<String> setIds);

}
