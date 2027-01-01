package com.networknt.oas.model.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.networknt.jsonoverlay.JsonOverlay;
import com.networknt.jsonoverlay.ListOverlay;
import com.networknt.jsonoverlay.MapOverlay;
import com.networknt.jsonoverlay.Overlay;
import com.networknt.jsonoverlay.PropertiesOverlay;
import com.networknt.jsonoverlay.Reference;
import com.networknt.jsonoverlay.ReferenceManager;
import com.networknt.jsonoverlay.ScalarOverlay;
import com.networknt.oas.model.Schema;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Rewrites references in a serialized header before it leaves its source document. */
final class HeaderCopy {
	private final ReferenceManager source;
	private final Set<JsonOverlay<?>> expanding = Collections.newSetFromMap(new IdentityHashMap<>());

	HeaderCopy(ReferenceManager source) {
		this.source = source;
	}

	// The normalized alias identifies the first hop, which may exist only in
	// the source document. Compare external paths to the final target instead.
	static String externalReference(Overlay<?> target, Reference ref, ReferenceManager destination) {
		String resolved = target.getJsonReference();
		String original = ref.getRefString();
		if (destination != null && !original.startsWith("#")
				&& resolved.equals(destination.getReference(original).getNormalizedRef())) {
			return original;
		}
		return resolved;
	}

	// Follow the model's fields, not arbitrary JSON in examples, defaults or extensions.
	void rebase(Overlay<?> value, JsonNode copy) {
		if (copy instanceof ObjectNode object && value.getOverlay() instanceof PropertiesOverlay<?> props) {
			for (String field : value.getPropertyNames()) {
				var child = Overlay.of(props, field, Object.class);
				String key = child.getPathInParent();
				if (!key.isEmpty() && object.has(key)) {
					object.set(key, copyEntry(child, value.getReference(field), object.get(key)));
				}
			}
		} else if (copy instanceof ObjectNode object && value.getOverlay() instanceof MapOverlay<?> map) {
			for (String key : map.keySet()) {
				if (object.has(key)) {
					object.set(key, copyEntry(Overlay.of(map, key), value.getReference(key), object.get(key)));
				}
			}
		} else if (copy instanceof ArrayNode array && value.getOverlay() instanceof ListOverlay<?> list) {
			for (int i = 0; i < list.size(); i++) {
				array.set(i, copyEntry(Overlay.of(list, i), value.getReference(i), array.get(i)));
			}
		}
	}

	private JsonNode copyEntry(Overlay<?> child, Reference ref, JsonNode copy) {
		if (child.getOverlay() instanceof ScalarOverlay<?>) {
			return copy;
		}
		if (ref == null) {
			if (child.getOverlay() instanceof Schema && child.isPresent() && child.get() instanceof Schema schema) {
				child = Overlay.of(schema);
			}
			rebase(child, copy);
			return copy;
		}
		if (!ref.isValid()) {
			throw new IllegalArgumentException("Cannot copy unresolved header reference " + ref.getRefString());
		}
		Overlay<?> target = child.getReferenceOverlay();
		if (ref.getManager() != source) {
			return ((ObjectNode) copy).put("$ref", externalReference(target, ref, null));
		}
		// Even a named source document may exist only in memory. Snapshot its
		// local targets instead of relying on a future reload of the base URL.
		if (!expanding.add(target.getOverlay())) {
			throw new IllegalArgumentException("Cannot inline recursive header reference " + ref.getRefString());
		}
		JsonNode result = target.toJson();
		rebase(target, result);
		expanding.remove(target.getOverlay());
		return result;
	}
}
