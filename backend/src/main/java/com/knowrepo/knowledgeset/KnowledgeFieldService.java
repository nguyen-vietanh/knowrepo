package com.knowrepo.knowledgeset;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeFieldService {

	KnowledgeSetService knowledgeSetService;
	KnowledgeSetRepository knowledgeSetRepository;

	public List<KnowledgeField> list(String setId) {
		return this.knowledgeSetService.get(setId).getFields();
	}

	/**
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist,
	 *                      {@code FIELD_NOT_FOUND} if the set has no field with this key
	 */
	public KnowledgeField get(String setId, String key) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		return set.getFields().get(indexOf(set, key));
	}

	/**
	 * Appends a field to the schema of a set.
	 *
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist,
	 *                      {@code FIELD_KEY_TAKEN} if the set already has a field with this key
	 */
	public KnowledgeField create(String setId, KnowledgeFieldCreateRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		if (findIndex(set, request.key()) >= 0) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.FIELD_KEY_TAKEN,
				"Field " + request.key() + " already exists in knowledge set " + setId);
		}
		KnowledgeField field = request.toField();
		set.getFields().add(field);
		this.knowledgeSetRepository.save(set);
		return field;
	}

	/**
	 * Replaces the label, type and required flag of a field and keeps its key and position.
	 *
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist,
	 *                      {@code FIELD_NOT_FOUND} if the set has no field with this key
	 */
	public KnowledgeField update(String setId, String key, KnowledgeFieldUpdateRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		int index = indexOf(set, key);
		KnowledgeField field = request.toField(key);
		set.getFields().set(index, field);
		this.knowledgeSetRepository.save(set);
		return field;
	}

	/**
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist,
	 *                      {@code FIELD_NOT_FOUND} if the set has no field with this key
	 */
	public void delete(String setId, String key) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		set.getFields().remove(indexOf(set, key));
		this.knowledgeSetRepository.save(set);
	}

	private int indexOf(KnowledgeSet set, String key) {
		int index = findIndex(set, key);
		if (index < 0) {
			throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.FIELD_NOT_FOUND,
				"Field " + key + " not found in knowledge set " + set.getId());
		}
		return index;
	}

	private int findIndex(KnowledgeSet set, String key) {
		List<KnowledgeField> fields = set.getFields();
		for (int index = 0; index < fields.size(); index++) {
			if (fields.get(index).key().equals(key)) {
				return index;
			}
		}
		return -1;
	}
}
