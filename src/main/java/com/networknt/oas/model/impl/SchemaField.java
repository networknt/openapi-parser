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
	static final OverlayFactory<Schema> factory = forPath("schema");
	static final OverlayFactory<Schema> items = forPath("items");
	static final OverlayFactory<Schema> not = forPath("not");
	static final OverlayFactory<Schema> additionalProperties = forPath("additionalProperties");

	// _createScalar assigns the JSON path. Build the value against the actual
	// owner and field node so the mutable slot never becomes its parent.
	private static final OverlayFactory<Schema> valueFactory = new SchemaImpl.SchemaFactory() {
		@Override
		public JsonOverlay<Schema> create(JsonNode ignored, JsonOverlay<?> parent, ReferenceManager manager) {
			SchemaField field = (SchemaField) parent;
			return SchemaImpl.factory.create(field.json, field.parent, manager);
		}
	};

	private static OverlayFactory<Schema> forPath(String path) {
		return new SchemaImpl.SchemaFactory() {
			@Override
			public JsonOverlay<Schema> create(JsonNode json, JsonOverlay<?> parent, ReferenceManager manager) {
				return new SchemaField(json, parent, manager, path);
			}
		};
	}

	private SchemaField(JsonNode json, JsonOverlay<?> parent, ReferenceManager manager, String path) {
		super(json, parent, SchemaImpl.factory, manager);
		if (!Reference.isReferenceNode(json)) {
			value = (Schema) _createScalar(path, path, valueFactory);
		}
	}

	static JsonOverlay<?> unwrap(JsonOverlay<?> found) {
		if (found instanceof SchemaField field) {
			// An unresolved reference still has a site. A removed field does not.
			if (field.value == null && Overlay.of(field).isPresent()) {
				return field;
			}
			return (SchemaImpl) field.value;
		}
		return found;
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
