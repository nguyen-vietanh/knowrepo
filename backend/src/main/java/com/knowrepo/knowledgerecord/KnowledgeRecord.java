package com.knowrepo.knowledgerecord;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import com.knowrepo.knowledgerecord.embedding.RecordEmbedding;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Document("knowledge_records")
@CompoundIndex(def = "{'setId': 1, '_id': -1}")
@CompoundIndex(def = "{'setId': 1, 'embedding.status': 1}")
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KnowledgeRecord {

	@Id
	String id;

	@Field(targetType = FieldType.OBJECT_ID)
	String setId;

	Map<String, Object> values = new HashMap<>();

	RecordEmbedding embedding = new RecordEmbedding();

	@CreatedDate
	Instant createdAt;

	@LastModifiedDate
	Instant updatedAt;

}
