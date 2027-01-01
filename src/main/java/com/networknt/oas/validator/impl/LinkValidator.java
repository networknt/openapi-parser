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
package com.networknt.oas.validator.impl;

import com.networknt.jsonoverlay.Overlay;
import com.networknt.oas.model.*;
import com.networknt.oas.model.impl.LinkImpl;
import com.networknt.oas.validator.ObjectValidatorBase;
import com.networknt.oas.validator.ValidationContext;
import com.networknt.oas.validator.ValidationResults;
import com.networknt.oas.validator.VisitedObjectRegistry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.networknt.oas.model.impl.LinkImpl.F_description;
import static com.networknt.oas.model.impl.LinkImpl.F_requestBody;
import static com.networknt.oas.validator.impl.OpenApi3Messages.*;
import static com.networknt.oas.validator.msg.Messages.msg;

public class LinkValidator extends ObjectValidatorBase<Link> {

	@Override
	public void runObjectValidations() {
		// TODO: Validate operationRef value (why didn't they must make it a ref
		// object???!)
		Link link = (Link) value.getOverlay();
		validateStringField(F_description, false);
		Target target = checkValidOperation(link);
		if (target != null) {
			checkParameters(link, target);
		}
		Overlay<Object> requestBody = validateField(F_requestBody, false, Object.class, null);
		checkRequestBody(requestBody);
		validateField(LinkImpl.F_server, false, Server.class, new ServerValidator());
		validateExtensions(link.getExtensions());
	}

	private record Target(Path path, Operation operation) {}

	private Target checkValidOperation(Link link) {
		OpenApi3 model = ValidationContext.getModel(value);
		String opId = link.getOperationId();
		String operationRef = link.getOperationRef();
		Target target = null;
		if (opId == null && operationRef == null) {
			results.addError(msg(NoOpIdNoOpRefInLink), value);
		} else if (opId != null && operationRef != null) {
			results.addError(msg(OpIdAndOpRefInLink), value);
		}
		if (opId != null) {
			target = findOperationById(model, opId);
			if (target == null) {
				results.addError(msg(OpIdNotFound, opId), value);
			}
		}
		String relativePath = getRelativePath(operationRef, results);
		if (relativePath != null) {
			target = findOperationByPath(model, relativePath, results);
			if (target == null) {
				results.addError(msg(OpPathNotFound, operationRef), value);
			}
		}
		return target;
	}

	private void checkParameters(Link link, Target target) {
		Map<String, String> params = link.getParameters();
		if (params.isEmpty()) {
			return;
		}
		Map<String, Set<String>> locations = new HashMap<>();
		addParameters(locations, target.path().getParameters());
		addParameters(locations, target.operation().getParameters());
		String operationId = target.operation().getOperationId();
		for (String key : params.keySet()) {
			int count = matchingParameters(locations, key);
			if (count == 0) {
				results.addError(msg(BadLinkParam, key, operationId), Overlay.of(params, key));
			} else if (count > 1) {
				results.addWarning(msg(AmbigLinkParam, key, operationId), Overlay.of(params, key));
			}
		}
	}

	private static void addParameters(Map<String, Set<String>> locations, Collection<Parameter> parameters) {
		for (Parameter parameter : parameters) {
			if (parameter != null && parameter.getName() != null && parameter.getIn() != null) {
				// An operation override has the same (name, in) identity as the inherited parameter.
				locations.computeIfAbsent(parameter.getName(), name -> new HashSet<>()).add(parameter.getIn());
			}
		}
	}

	private static int matchingParameters(Map<String, Set<String>> locations, String key) {
		// Prefer a qualified match, but a literal parameter name may itself contain dots.
		int dot = key.indexOf('.');
		if (dot > 0 && locations.getOrDefault(key.substring(dot + 1), Set.of()).contains(key.substring(0, dot))) {
			return 1;
		}
		return locations.getOrDefault(key, Set.of()).size();
	}

	private Target findOperationById(OpenApi3 model, String operationId) {
		// Lookup must not mark these objects as visited by the validation pass.
		var seen = new VisitedObjectRegistry();
		var paths = new ArrayList<>(model.getPaths().values());
		for (int i = 0; i < paths.size(); i++) {
			Path path = paths.get(i);
			if (path == null || !seen.visitIfUnvisited(path)) {
				continue;
			}
			for (Operation op : path.getOperations().values()) {
				if (op == null) {
					continue;
				}
				if (operationId.equals(op.getOperationId())) {
					return new Target(path, op);
				}
				for (Callback callback : op.getCallbacks().values()) {
					if (callback != null && seen.visitIfUnvisited(callback)) {
						paths.addAll(callback.getCallbackPaths().values());
					}
				}
			}
		}
		return null;
	}

	private Target findOperationByPath(OpenApi3 model, String relativePath, ValidationResults results) {
		Path path = model.getPath(relativePath);
		Operation op = path != null ? path.getGet(false) : null;
		return op == null ? null : new Target(path, op);
	}

	private String getRelativePath(String operationRef, ValidationResults results) {
		// TODO Q: will braces be pct-encoded as required for URIs?
		if (operationRef != null) {
			results.addWarning(msg(OpenApi3Messages.OperationRefUnSupp), value);
		}
		return null;
	}

	private void checkRequestBody(Overlay<Object> rbField) {
		if (rbField != null && rbField.isPresent() && rbField.get() instanceof String) {
			// TODO if this looks like it's meant to be an expression, check that it's a
			// valid one, and warn if not
		}
	}
}
