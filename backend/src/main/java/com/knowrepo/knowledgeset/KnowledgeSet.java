package com.knowrepo.knowledgeset;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.listing.SearchTextNormalizer;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Document("knowledge_sets")
@CompoundIndex(def = "{'templateId': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'templateId': 1, 'updatedAt': -1, '_id': -1}")
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KnowledgeSet {

	@Id
	String id;

	@Field(targetType = FieldType.OBJECT_ID)
	String templateId;

	String name;

	String description;

	@Setter(AccessLevel.NONE)
	String searchText;

	List<KnowledgeField> fields = new ArrayList<>();

	String contentTemplate;

	@CreatedDate
	Instant createdAt;

	@LastModifiedDate
	Instant updatedAt;

	public void setName(String name) {
		this.name = name;
		this.searchText = SearchTextNormalizer.normalize(name);
	}
}
