package com.knowrepo;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;

public final class MongoIndexes {

	private MongoIndexes() {
	}

	public static List<String> keysOf(MongoTemplate mongoTemplate, Class<?> documentClass) {
		return mongoTemplate.indexOps(documentClass).getIndexInfo().stream()
			.map(MongoIndexes::joinFields)
			.toList();
	}

	private static String joinFields(IndexInfo index) {
		return index.getIndexFields().stream()
			.map(field -> field.getKey() + ":" + field.getDirection())
			.collect(Collectors.joining(","));
	}
}
