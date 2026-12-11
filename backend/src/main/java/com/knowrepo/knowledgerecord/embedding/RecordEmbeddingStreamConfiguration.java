package com.knowrepo.knowledgerecord.embedding;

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
 * Reads the record embedding stream as one consumer of a consumer group and hands each record to
 * {@link RecordEmbeddingWorker}.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RecordEmbeddingStreamConfiguration {

	private static final String GROUP = "record-embedding-workers";
	private static final String CONSUMER = "record-embedding-worker";

	StringRedisTemplate stringRedisTemplate;
	RecordEmbeddingWorker recordEmbeddingWorker;

	@Bean(destroyMethod = "stop")
	StreamMessageListenerContainer<String, MapRecord<String, String, String>> recordEmbeddingListenerContainer(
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
				.createGroup(RecordEmbeddingQueue.STREAM_KEY, ReadOffset.from("0"), GROUP);
		} catch (RedisSystemException exception) {
			if (!String.valueOf(exception.getMostSpecificCause().getMessage()).contains("BUSYGROUP")) {
				throw exception;
			}
		}
	}

	private StreamReadRequest<String> readRequest() {
		return StreamReadRequest.builder(StreamOffset.create(RecordEmbeddingQueue.STREAM_KEY, ReadOffset.lastConsumed()))
			.consumer(Consumer.from(GROUP, CONSUMER))
			.cancelOnError(error -> false)
			.build();
	}

	private void handle(MapRecord<String, String, String> message) {
		try {
			this.recordEmbeddingWorker.embed(message.getValue().get("recordId"));
		} catch (RuntimeException exception) {
			log.error("Embedding record from stream message {} failed", message.getId(), exception);
		}
		this.stringRedisTemplate.opsForStream().acknowledge(GROUP, message);
	}
}
