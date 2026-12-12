package com.knowrepo.knowledgerecord.recordimport;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamReadRequest;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

/**
 * Reads the record import stream as one consumer of a consumer group and hands each import to
 * {@link RecordImportWorker}.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordImportStreamConfiguration {

	private static final String GROUP = "record-import-workers";
	private static final String CONSUMER = "record-import-worker";

	StringRedisTemplate stringRedisTemplate;
	RecordImportWorker recordImportWorker;

	@Bean(destroyMethod = "stop")
	StreamMessageListenerContainer<String, MapRecord<String, String, String>> recordImportListenerContainer(
		RedisConnectionFactory redisConnectionFactory) {
		createGroup();
		StreamMessageListenerContainer<String, MapRecord<String, String, String>> container =
			StreamMessageListenerContainer.create(redisConnectionFactory);
		container.register(readRequest(), this::handle);
		container.start();
		return container;
	}

	private void createGroup() {
		try {
			this.stringRedisTemplate.opsForStream()
				.createGroup(RecordImportQueue.STREAM_KEY, ReadOffset.from("0"), GROUP);
		} catch (RedisSystemException exception) {
			if (!String.valueOf(exception.getMostSpecificCause().getMessage()).contains("BUSYGROUP")) {
				throw exception;
			}
		}
	}

	private StreamReadRequest<String> readRequest() {
		return StreamReadRequest.builder(StreamOffset.create(RecordImportQueue.STREAM_KEY, ReadOffset.lastConsumed()))
			.consumer(Consumer.from(GROUP, CONSUMER))
			.cancelOnError(error -> false)
			.build();
	}

	private void handle(MapRecord<String, String, String> message) {
		try {
			this.recordImportWorker.process(message.getValue().get("importId"));
		} catch (RuntimeException exception) {
			log.error("Processing record import from stream message {} failed", message.getId(), exception);
		}
		this.stringRedisTemplate.opsForStream().acknowledge(GROUP, message);
	}
}
