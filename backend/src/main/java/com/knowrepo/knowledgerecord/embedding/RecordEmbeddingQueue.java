package com.knowrepo.knowledgerecord.embedding;

import java.util.Map;

import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

/**
 * Adds records waiting to be embedded to the Redis Stream read by {@link RecordEmbeddingWorker}.
 */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordEmbeddingQueue {

	public static final String STREAM_KEY = "knowrepo:record-embedding";

	StringRedisTemplate stringRedisTemplate;

	public void enqueue(String recordId) {
		this.stringRedisTemplate.opsForStream()
			.add(StreamRecords.string(Map.of("recordId", recordId)).withStreamKey(STREAM_KEY));
	}
}
