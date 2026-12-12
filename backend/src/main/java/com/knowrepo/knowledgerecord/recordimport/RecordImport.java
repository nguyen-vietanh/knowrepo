package com.knowrepo.knowledgerecord.recordimport;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import com.knowrepo.error.ErrorDetail;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Document("record_imports")
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RecordImport {

	@Id
	String id;

	@Field(targetType = FieldType.OBJECT_ID)
	String setId;

	String fileName;

	RecordImportStatus status = RecordImportStatus.PENDING;

	int importedCount;

	List<ErrorDetail> errors = new ArrayList<>();

	@Version
	Long version;

	@CreatedDate
	Instant createdAt;

	@LastModifiedDate
	Instant updatedAt;

}
