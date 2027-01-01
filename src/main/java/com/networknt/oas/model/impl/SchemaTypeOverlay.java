package com.networknt.oas.model.impl;

import com.fasterxml.jackson.core.JsonPointer;
import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.jsonoverlay.*;

import java.util.List;
import java.util.Objects;

/** A scalar or array declaration with navigable array elements at the same JSON path. */
final class SchemaTypeOverlay extends PropertiesOverlay<Object> {
	static final OverlayFactory<Object> factory = new OverlayFactory<>() {
		@Override
		protected Class<SchemaTypeOverlay> getOverlayClass() {
			return SchemaTypeOverlay.class;
		}

		@Override
		protected SchemaTypeOverlay _create(JsonNode json, JsonOverlay<?> parent, ReferenceManager manager) {
			return new SchemaTypeOverlay(json, parent, manager);
		}

		@Override
		protected SchemaTypeOverlay _create(Object value, JsonOverlay<?> parent, ReferenceManager manager) {
			return new SchemaTypeOverlay(value == null ? _jsonMissing() : mapper.valueToTree(value), parent, manager);
		}
	};

	private SchemaTypeOverlay(JsonNode json, JsonOverlay<?> parent, ReferenceManager manager) {
		super(json, parent, factory, manager);
	}

	@Override
	public Object _fromJson(JsonNode json) {
		return json.isMissingNode() ? null : mapper.convertValue(json, Object.class);
	}

	@Override
	protected JsonNode _toJsonInternal(SerializationOptions options) {
		return value == null ? _jsonMissing() : mapper.valueToTree(value);
	}

	@Override
	protected synchronized JsonOverlay<?> _findInternal(JsonPointer path) {
		int index = path.getMatchingIndex();
		if (!(value instanceof List<?> types) || index < 0 || index >= types.size() || !path.tail().matches()) {
			return null;
		}
		// Bind the index to this field so position and path lookups include /type.
		// The scalar setter may have replaced the parsed array since the last lookup.
		String key = Integer.toString(index);
		var member = _getOverlay(key, Object.class);
		if (member == null) {
			member = _createScalar(key, key, ObjectOverlay.factory);
		}
		if (!Objects.equals(Overlay.get(member), types.get(index))) {
			_setScalar(key, types.get(index), Object.class);
		}
		return member;
	}

	@Override
	protected OverlayFactory<Object> _getFactory() {
		return factory;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof SchemaTypeOverlay that && Objects.equals(value, that.value);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(value);
	}
}
