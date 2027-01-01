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
package com.networknt.oas.validator;

import com.networknt.jsonoverlay.Overlay;
import com.networknt.oas.model.OpenApi3;

public class ValidationContext implements AutoCloseable {

	static ThreadLocal<ValidationContext> threadInstance = new ThreadLocal<ValidationContext>();

	private final OpenApi3 model;
	private ValidationResults validationResults;
	private VisitedObjectRegistry visitedObjectRegistry;

	public ValidationContext() {
		this(null);
	}

	private ValidationContext(OpenApi3 model) {
		this.model = model;
		ValidationContext context = threadInstance.get();
		if (context != null) {
			throw new IllegalStateException();
		}
		this.validationResults = new ValidationResults();
		this.visitedObjectRegistry = new VisitedObjectRegistry();

		threadInstance.set(this);
	}

	public static ValidationContext open() {
		return new ValidationContext();
	}

	/**
	 * Opens a validation context for the root document on the current thread.
	 * Use try-with-resources to close it after one validation pass. Contexts cannot be nested.
	 */
	public static ValidationContext open(OpenApi3 model) {
		return new ValidationContext(model);
	}

	/**
	 * Returns the active root document for validators visiting detached reference targets.
	 * Without a root-bound context, falls back to the supplied overlay's model.
	 */
	public static OpenApi3 getModel(Overlay<?> value) {
		ValidationContext context = get();
		return context != null && context.model != null ? context.model : value.getModel();
	}

	public static ValidationContext get() {
		return threadInstance.get();
	}

	public static ValidationResults getValidationResults() {
		ValidationContext context = get();
		if (context != null) {
			return context.validationResults;
		} else {
			throw new IllegalStateException();
		}
	}

	public static boolean visitIfUnvisited(Object o) {
		ValidationContext context = get();
		if (context != null) {
			return context.visitedObjectRegistry.visitIfUnvisited(o);
		} else {
			throw new IllegalStateException();
		}
	}

	@Override
	public void close() {
		threadInstance.remove();
		if (threadInstance.get() != null) {
			throw new IllegalStateException();
		}
	}
}
