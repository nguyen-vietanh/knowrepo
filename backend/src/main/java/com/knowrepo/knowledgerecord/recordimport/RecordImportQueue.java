package com.knowrepo.knowledgerecord.recordimport;

import java.util.Map;

import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

/**
 * Adds imports waiting to be processed to the Redis Stream read by the import worker.
 */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordImportQueue {

	public static final String STREAM_KEY = "knowrepo:record-import";

	StringRedisTemplate stringRedisTemplate;

	public void enqueue(String importId) {
		this.stringRedisTemplate.opsForStream()
			.add(StreamRecords.string(Map.of("importId", importId)).withStreamKey(STREAM_KEY));
	}
}
