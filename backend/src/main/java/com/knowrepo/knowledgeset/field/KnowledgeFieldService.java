package com.knowrepo.knowledgeset.field;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgeset.KnowledgeSet;
import com.knowrepo.knowledgeset.KnowledgeSetRepository;
import com.knowrepo.knowledgeset.KnowledgeSetService;
import com.knowrepo.knowledgeset.contenttemplate.ContentTemplatePlaceholders;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeFieldService {

	KnowledgeSetService knowledgeSetService;
	KnowledgeSetRepository knowledgeSetRepository;
	KnowledgeRecordRepository knowledgeRecordRepository;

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
	 *                      {@code FIELD_KEY_TAKEN} if the set already has a field with this key,
	 *                      {@code SET_HAS_RECORDS} if the field is required and the set has records
	 */
	public KnowledgeField create(String setId, KnowledgeFieldCreateRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		if (findIndex(set, request.key()) >= 0) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.FIELD_KEY_TAKEN,
				"Field " + request.key() + " already exists in knowledge set " + setId);
		}
		KnowledgeField field = request.toField();
		if (field.required()) {
			rejectIfSetHasRecords(setId, "Cannot add required field " + field.key() + ": knowledge set " + setId + " has records");
		}
		set.getFields().add(field);
		this.knowledgeSetRepository.save(set);
		return field;
	}

	/**
	 * Replaces the label, type and required flag of a field and keeps its key and position.
	 *
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist,
	 *                      {@code FIELD_NOT_FOUND} if the set has no field with this key,
	 *                      {@code SET_HAS_RECORDS} if the type changes or the field becomes
	 *                      required while the set has records
	 */
	public KnowledgeField update(String setId, String key, KnowledgeFieldUpdateRequest request) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		int index = indexOf(set, key);
		KnowledgeField field = request.toField(key);
		rejectBreakingChange(setId, set.getFields().get(index), field);
		set.getFields().set(index, field);
		this.knowledgeSetRepository.save(set);
		return field;
	}

	/**
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist,
	 *                      {@code FIELD_NOT_FOUND} if the set has no field with this key,
	 *                      {@code FIELD_IN_TEMPLATE} if the content template uses the field,
	 *                      {@code SET_HAS_RECORDS} if the set has records
	 */
	public void delete(String setId, String key) {
		KnowledgeSet set = this.knowledgeSetService.get(setId);
		int index = indexOf(set, key);
		rejectIfUsedInContentTemplate(set, key);
		rejectIfSetHasRecords(setId, "Cannot delete field " + key + ": knowledge set " + setId + " has records");
		set.getFields().remove(index);
		this.knowledgeSetRepository.save(set);
	}

	private void rejectBreakingChange(String setId, KnowledgeField current, KnowledgeField changed) {
		if (current.type() != changed.type()) {
			rejectIfSetHasRecords(setId,
				"Cannot change the type of field " + current.key() + ": knowledge set " + setId + " has records");
		} else if (!current.required() && changed.required()) {
			rejectIfSetHasRecords(setId,
				"Cannot make field " + current.key() + " required: knowledge set " + setId + " has records");
		}
	}

	private void rejectIfUsedInContentTemplate(KnowledgeSet set, String key) {
		String contentTemplate = set.getContentTemplate();
		if (contentTemplate != null && ContentTemplatePlaceholders.findAll(contentTemplate).contains(key)) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.FIELD_IN_TEMPLATE,
				"Cannot delete field " + key + ": the content template of knowledge set " + set.getId() + " uses it");
		}
	}

	private void rejectIfSetHasRecords(String setId, String message) {
		if (this.knowledgeRecordRepository.existsBySetId(setId)) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.SET_HAS_RECORDS, message);
		}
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
