package com.knowrepo;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class FakeEmbeddingModelConfiguration {

	private static final int DIMENSIONS = 1536;

	@Bean
	@Primary
	EmbeddingModel fakeEmbeddingModel() {
		return new EmbeddingModel() {

			@Override
			public EmbeddingResponse call(EmbeddingRequest request) {
				return new EmbeddingResponse(IntStream.range(0, request.getInstructions().size())
						.mapToObj(index -> new Embedding(fixedVector(), index))
						.toList());
			}

			@Override
			public float[] embed(Document document) {
				return fixedVector();
			}
		};
	}

	private static float[] fixedVector() {
		float[] vector = new float[DIMENSIONS];
		Arrays.fill(vector, 1f);
		return vector;
	}
}
