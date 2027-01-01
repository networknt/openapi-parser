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

public abstract class ObjectValidatorBase<V> extends ValidatorBase<V> {

	@Override
	public void runValidations() {
		// Reference failures are reported at the use site. Validate the resolved object only once.
		if (!presentForValidation(value)) {
			return;
		}
		var target = value.getReferenceOverlay();
		if (target != null) {
			value = target;
		}
		if (value.isElaborated() && ValidationContext.visitIfUnvisited(value.getOverlay())) {
			runObjectValidations();
		}
	}

	public abstract void runObjectValidations();

}
