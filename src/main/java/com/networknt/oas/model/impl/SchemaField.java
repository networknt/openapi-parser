package com.networknt.oas.model.impl;

import com.fasterxml.jackson.core.JsonPointer;
import com.fasterxml.jackson.databind.JsonNode;

import com.networknt.jsonoverlay.*;
import com.networknt.oas.model.Schema;

/**
 * Mutable property slot for a schema. Reassigning the slot must not change
 * the schema object returned to callers before assignment.
 */
final class SchemaField extends PropertiesOverlay<Schema> {
	static final OverlayFactory<Schema> factory = new SchemaImpl.SchemaFactory() {
		@Override
		public JsonOverlay<Schema> create(JsonNode json, JsonOverlay<?> parent, ReferenceManager manager) {
			return new SchemaField(json, parent, manager);
		}
	};

	private SchemaField(JsonNode json, JsonOverlay<?> parent, ReferenceManager manager) {
		super(json, parent, SchemaImpl.factory, manager);
		if (!Reference.isReferenceNode(json)) {
			// Share the field's pointer and source position with its concrete value.
			value = (Schema) _createScalar("value", "", SchemaImpl.factory);
		}
	}

	@Override
	public Schema _fromJson(JsonNode json) {
		return null; // The concrete overlay is created after the parent and manager are initialized.
	}

	@Override
	public boolean _isElaborated() {
		return value != null && Overlay.of(value).isElaborated();
	}

	@Override
	protected void _ensureElaborated() {
		if (value != null) {
			Overlay.of(value).get();
		}
	}

	@Override
	protected JsonNode _toJsonInternal(SerializationOptions options) {
		if (value == null) {
			return _jsonMissing();
		}
		if (!options.isFollowRefs()) {
			String target = ((SchemaImpl) value).externalTarget(refMgr);
			if (target != null) {
				return _jsonObject().put("$ref", target);
			}
		}
		return Overlay.of(value).toJson(options);
	}

	@Override
	protected JsonOverlay<?> _findInternal(JsonPointer path) {
		return value == null ? null : Overlay.of(value).find(path);
	}

	@Override
	protected OverlayFactory<?> _getFactory() {
		return SchemaImpl.factory;
	}
}
