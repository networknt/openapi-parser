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
package com.networknt.oas.model;

import java.util.Map;

import com.networknt.jsonoverlay.IJsonOverlay;
import com.networknt.jsonoverlay.IModelPart;

public interface EncodingProperty extends IJsonOverlay<EncodingProperty>, IModelPart<OpenApi3, EncodingProperty> {

	// ContentType
	String getContentType();

	void setContentType(String contentType);

	/** Read-only view of Header Objects keyed by part header name. Unresolved references have null values. */
	default Map<String, Header> getHeaderObjects() {
		return Map.of();
	}

	/** Returns the resolved Header Object, or null for absent or unresolved entries. */
	default Header getHeaderObject(String name) {
		return getHeaderObjects().get(name);
	}

	/**
	 * Sets a Header Object. Cross-document copies of inline headers embed local
	 * reference targets and retain external targets using absolute URLs.
	 * @throws IllegalArgumentException if a nested reference cannot be resolved
	 *         or a local reference cycle prevents copying between documents
	 * @throws UnsupportedOperationException for legacy string-only implementations
	 */
	default void setHeaderObject(String name, Header header) {
		throw new UnsupportedOperationException("Header Objects are unsupported");
	}

	/** @deprecated Only for legacy scalar strings. Use {@link #getHeaderObjects()} for OpenAPI headers. */
	@Deprecated
	Map<String, String> getHeaders();

	/** @deprecated Only for legacy scalar strings. Use {@link #getHeaderObjects()} for OpenAPI headers. */
	@Deprecated
	Map<String, String> getHeaders(boolean elaborate);

	boolean hasHeaders();

	boolean hasHeader(String name);

	/** @deprecated Only for legacy scalar strings. Use {@link #getHeaderObject(String)} for OpenAPI headers. */
	@Deprecated
	String getHeader(String name);

	/** @deprecated Only for legacy scalar strings. Use {@link #setHeaderObject(String, Header)} for OpenAPI headers. */
	@Deprecated
	void setHeaders(Map<String, String> headers);

	/** @deprecated Only for legacy scalar strings. Use {@link #setHeaderObject(String, Header)} for OpenAPI headers. */
	@Deprecated
	void setHeader(String name, String header);

	void removeHeader(String name);

	// Style
	String getStyle();

	void setStyle(String style);

	// Explode
	Boolean getExplode();

	boolean isExplode();

	void setExplode(Boolean explode);

	// AllowReserved
	Boolean getAllowReserved();

	boolean isAllowReserved();

	void setAllowReserved(Boolean allowReserved);

	// Extension
	Map<String, Object> getExtensions();

	Map<String, Object> getExtensions(boolean elaborate);

	boolean hasExtensions();

	boolean hasExtension(String name);

	Object getExtension(String name);

	void setExtensions(Map<String, Object> extensions);

	void setExtension(String name, Object extension);

	void removeExtension(String name);
}
