/*******************************************************************************
 *  Copyright (c) 2017 ModelSolv, Inc. and others.
 *  All rights reserved. This program and the accompanying materials
 *  are made available under the terms of the Eclipse Public License v1.0
 *  which accompanies this distribution, and is available at
 *  http://www.eclipse.org/legal/epl-v10.html
 *
 *  Contributors:
 *     ModelSolv, Inc. - initial API and implementation and/or initial documentation
 *******************************************************************************/
package com.networknt.oas.model.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.jsonoverlay.*;
import com.networknt.oas.model.EncodingProperty;
import com.networknt.oas.model.OpenApi3;
import com.networknt.oas.model.Header;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class EncodingPropertyImpl extends PropertiesOverlay<EncodingProperty> implements EncodingProperty {

	public EncodingPropertyImpl(JsonNode json, JsonOverlay<?> parent, ReferenceManager refMgr) {
		super(json, parent, factory, refMgr);
	}

	public EncodingPropertyImpl(EncodingProperty encodingProperty, JsonOverlay<?> parent, ReferenceManager refMgr) {
		super(encodingProperty, parent, factory, refMgr);
	}

	// ContentType
	@Override
	public String getContentType() {
		return _get("contentType", String.class);
	}

	@Override
	public void setContentType(String contentType) {
		_setScalar("contentType", contentType, String.class);
	}

	// Header
	@Override
	public Map<String, Header> getHeaderObjects() {
		return Collections.unmodifiableMap(_getMap(F_headers, Header.class));
	}

	@Override
	public void setHeaderObject(String name, Header header) {
		if (header == null) {
			removeHeader(name);
			return;
		}
		var source = Overlay.of(header);
		var root = source.getRoot();
		Reference ref = root._getCreatingRef();
		if (!(root instanceof OpenApi3) && ref != null && ref.getManager() != refMgr) {
			// A header may itself be referenced or be embedded in another
			// external component. Only reuse an alias if it still names this header.
			String path = source.getJsonReference();
			if (root == source.getOverlay()) {
				String alias = ref.getRefString();
				path = ref.getNormalizedRef().equals(refMgr.getReference(alias).getNormalizedRef())
						? alias : ref.getNormalizedRef();
			}
			setHeaderEntry(name, _jsonObject().put("$ref", path));
		} else {
			// Rebuild inline entries so fields edited through previously absent
			// overlays (e.g. getSchema().setType(...)) are present for validation.
			JsonNode json = ((HeaderImpl) header).copyFor(refMgr);
			setHeaderEntry(name, json.isMissingNode() ? _jsonObject() : json);
		}
	}

	private void setHeaderEntry(String name, JsonNode json) {
		var entry = HeaderImpl.encodingFactory.create(json, null, refMgr);
		_set(F_headers, name, (Header) entry, Header.class);
		if (Reference.isReferenceNode(json)) {
			// MapOverlay.set stores its argument as both entry and value. As in
			// parsed maps, keep the wrapper for serialization and expose its target.
			_getMap(F_headers, Header.class).put(name, Overlay.of(entry).get());
		}
	}

	@Override
	public boolean hasHeaders() {
		return _isPresent(F_headers) || !getHeaderObjects().isEmpty();
	}

	@Override
	public boolean hasHeader(String name) {
		return getHeaderObjects().containsKey(name);
	}

	@Override
	public void removeHeader(String name) {
		_remove(F_headers, name, Header.class);
	}

	// The original API returned null for object-valued entries. Keep its string view type safe.
	@Deprecated
	@Override
	public Map<String, String> getHeaders() {
		return getHeaders(true);
	}

	@Deprecated
	@Override
	public Map<String, String> getHeaders(boolean elaborate) {
		Map<String, String> strings = new LinkedHashMap<>();
		_getMap(F_headers, elaborate, Header.class).forEach((key, header) -> strings.put(key, scalar(header)));
		return strings;
	}

	private static String scalar(Header header) {
		JsonNode node = header == null ? null : Overlay.of(header).getParsedJson();
		return node != null && node.isTextual() ? node.textValue() : null;
	}

	@Deprecated
	@Override
	public String getHeader(String name) {
		return scalar(getHeaderObject(name));
	}

	@Deprecated
	@Override
	public void setHeaders(Map<String, String> headers) {
		List.copyOf(getHeaderObjects().keySet()).forEach(this::removeHeader);
		headers.forEach(this::setHeader);
	}

	@Deprecated
	@Override
	public void setHeader(String name, String header) {
		if (header == null) {
			removeHeader(name);
		} else {
			setHeaderEntry(name, _jsonScalar(header));
		}
	}

	// Style
	@Override
	public String getStyle() {
		return _get("style", String.class);
	}

	@Override
	public void setStyle(String style) {
		_setScalar("style", style, String.class);
	}

	// Explode
	@Override
	public Boolean getExplode() {
		return _get("explode", Boolean.class);
	}

	@Override
	public boolean isExplode() {
		Boolean bool = _get("explode", Boolean.class);
		return bool != null ? bool : false;
	}

	@Override
	public void setExplode(Boolean explode) {
		_setScalar("explode", explode, Boolean.class);
	}

	// AllowReserved
	@Override
	public Boolean getAllowReserved() {
		return _get("allowReserved", Boolean.class);
	}

	@Override
	public boolean isAllowReserved() {
		Boolean bool = _get("allowReserved", Boolean.class);
		return bool != null ? bool : false;
	}

	@Override
	public void setAllowReserved(Boolean allowReserved) {
		_setScalar("allowReserved", allowReserved, Boolean.class);
	}

	// Extension
	@Override
	public Map<String, Object> getExtensions() {
		return _getMap("extensions", Object.class);
	}

	@Override
	public Map<String, Object> getExtensions(boolean elaborate) {
		return _getMap("extensions", elaborate, Object.class);
	}

	@Override
	public boolean hasExtensions() {
		return _isPresent("extensions");
	}

	@Override
	public boolean hasExtension(String name) {
		return _getMap("extensions", Object.class).containsKey(name);
	}

	@Override
	public Object getExtension(String name) {
		return _get("extensions", name, Object.class);
	}

	@Override
	public void setExtensions(Map<String, Object> extensions) {
		_setMap("extensions", extensions, Object.class);
	}

	@Override
	public void setExtension(String name, Object extension) {
		_set("extensions", name, extension, Object.class);
	}

	@Override
	public void removeExtension(String name) {
		_remove("extensions", name, Object.class);
	}

	public static final String F_contentType = "contentType";

	public static final String F_headers = "headers";

	public static final String F_style = "style";

	public static final String F_explode = "explode";

	public static final String F_allowReserved = "allowReserved";

	public static final String F_extensions = "extensions";

	@Override
	protected void _elaborateJson() {
		super._elaborateJson();
		_createScalar("contentType", "contentType", StringOverlay.factory);
		_createMap(F_headers, F_headers, HeaderImpl.encodingFactory, null);
		_createScalar("style", "style", StringOverlay.factory);
		_createScalar("explode", "explode", BooleanOverlay.factory);
		_createScalar("allowReserved", "allowReserved", BooleanOverlay.factory);
		_createMap("extensions", "", ObjectOverlay.factory, "x-.+");
	}

	public static OverlayFactory<EncodingProperty> factory = new OverlayFactory<EncodingProperty>() {

		@Override
		protected Class<? extends JsonOverlay<? super EncodingProperty>> getOverlayClass() {
			return EncodingPropertyImpl.class;
		}

		@Override
		public JsonOverlay<EncodingProperty> _create(EncodingProperty encodingProperty, JsonOverlay<?> parent,
				ReferenceManager refMgr) {
			JsonOverlay<?> overlay;
			overlay = new EncodingPropertyImpl(encodingProperty, parent, refMgr);
			@SuppressWarnings("unchecked")
			JsonOverlay<EncodingProperty> castOverlay = (JsonOverlay<EncodingProperty>) overlay;
			return castOverlay;
		}

		@Override
		public JsonOverlay<EncodingProperty> _create(JsonNode json, JsonOverlay<?> parent, ReferenceManager refMgr) {
			JsonOverlay<?> overlay;
			overlay = new EncodingPropertyImpl(json, parent, refMgr);
			@SuppressWarnings("unchecked")
			JsonOverlay<EncodingProperty> castOverlay = (JsonOverlay<EncodingProperty>) overlay;
			return castOverlay;
		}

		@Override
		protected boolean isExtendedType() {
			return false;
		}
	};

	private static Class<? extends EncodingProperty> getSubtypeOf(EncodingProperty encodingProperty) {
		return EncodingProperty.class;
	}

	private static Class<? extends EncodingProperty> getSubtypeOf(JsonNode json) {
		return EncodingProperty.class;
	}

	@Override
	public Class<?> _getModelType() {
		return OpenApi3.class;
	}

	@Override
	protected OverlayFactory<?> _getFactory() {
		return factory;
	}

	public static <OV extends IJsonOverlay<?>> Builder<EncodingProperty> builder(OV modelMember) {
		return new Builder<EncodingProperty>(factory, modelMember);
	}

	public static <OV extends IJsonOverlay<?>> EncodingProperty create(OV modelMember) {
		return (EncodingProperty) builder(modelMember).build();
	}
}
