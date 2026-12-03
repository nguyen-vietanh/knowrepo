package com.knowrepo.knowledgetemplate;

import java.time.Instant;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Document("knowledge_templates")
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KnowledgeTemplate {

	@Id
	String id;

	String name;
	String description;

	@CreatedDate
	@Indexed(direction = IndexDirection.DESCENDING)
	Instant createdAt;

	@LastModifiedDate
	Instant updatedAt;
}
