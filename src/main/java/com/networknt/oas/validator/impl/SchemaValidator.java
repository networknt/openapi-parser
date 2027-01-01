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
import com.networknt.oas.model.Discriminator;
import com.networknt.oas.model.ExternalDocs;
import com.networknt.oas.model.Schema;
import com.networknt.oas.model.Xml;
import com.networknt.oas.validator.ObjectValidatorBase;
import com.networknt.oas.validator.ValidationContext;

import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

import static com.networknt.oas.model.impl.SchemaImpl.*;
import static com.networknt.oas.validator.BaseValidationMessages.PatternMatchFail;
import static com.networknt.oas.validator.BaseValidationMessages.WrongTypeJson;
import static com.networknt.oas.validator.impl.OpenApi3Messages.ROnlyAndWOnly;
import static com.networknt.oas.validator.msg.Messages.msg;

public class SchemaValidator extends ObjectValidatorBase<Schema> {

	@Override
	public void runObjectValidations() {
		var json = value.getParsedJson();
		if (json != null && !json.isMissingNode() && !json.isObject()) {
			checkJsonType(value, getAllowedJsonTypes(value), results);
			return;
		}
		Schema schema = (Schema) value.getOverlay();
		validateStringField(F_title, false);
		validateStringField(F_description, false);
		validateNumericField(F_maximum, false, null, null);
		validateBooleanField(F_exclusiveMaximum, false);
		validateNumericField(F_minimum, false, null, null);
		validateBooleanField(F_exclusiveMinimum, false);
		validateBooleanField(F_uniqueItems, false);
		validateBooleanField(F_nullable, false);
		validateField(F_example, false, Object.class, null);
		validateBooleanField(F_deprecated, false);
		validatePositiveField(F_multipleOf, false);
		validateNonNegativeField(F_maxLength, false);
		validateNonNegativeField(F_minLength, false);
		validatePatternField(F_pattern, false);
		validateNonNegativeField(F_maxItems, false);
		validateNonNegativeField(F_minItems, false);
		validateNonNegativeField(F_maxProperties, false);
		validateNonNegativeField(F_minProperties, false);
		validateListField(F_requiredFields, false, true, String.class, null);
		validateListField(F_enums, false, true, Object.class, null);
		validateType();
		{
			SchemaValidator schemaValidator = new SchemaValidator();
			validateListField(F_allOfSchemas, false, false, Schema.class, schemaValidator);
			validateListField(F_oneOfSchemas, false, false, Schema.class, schemaValidator);
			validateListField(F_anyOfSchemas, false, false, Schema.class, schemaValidator);
			validateField(F_notSchema, false, Schema.class, schemaValidator);
			validateField(F_itemsSchema, false, Schema.class, schemaValidator);
			validateMapField(F_properties, false, false, Schema.class, schemaValidator);
			if (schema.getAdditionalProperties() == null) {
				validateField(F_additionalPropertiesSchema, false, Schema.class, schemaValidator);
			}
		}
		validateFormatForTypes(F_format, false, schema.getTypes());
		validateField(F_defaultValue, false, Object.class, null, field -> checkDefault(field, schema.getType()));
		validateField(F_discriminator, false, Discriminator.class, new DiscriminatorValidator());
		checkReadWrite(schema);
		validateField(F_xml, false, Xml.class, new XmlValidator());
		validateField(F_externalDocs, false, ExternalDocs.class, new ExternalDocsValidator());
		validateExtensions(schema.getExtensions());
	}

	private static final Pattern TYPE = Pattern.compile("boolean|object|array|number|integer|string");
	private static final Pattern TYPE_31 = Pattern.compile(TYPE.pattern() + "|null");

	private void validateType() {
		var field = Overlay.of(value.get(), F_type, Object.class);
		boolean reference = value.isReference(F_type);
		if (!reference && !field.isPresent()) {
			return;
		}
		var model = ValidationContext.getModel(value);
		String version = model == null ? null : model.getOpenApi();
		boolean openApi31 = version != null && version.startsWith("3.1.");
		String allowed = openApi31 ? "Text, Array" : "Text";
		if (reference) {
			// A reference is an object at the declaration site, regardless of its target.
			results.addError(msg(WrongTypeJson, "Object", allowed), field);
			return;
		}
		Object type = field.get();
		if (type instanceof String name) {
			Pattern pattern = openApi31 ? TYPE_31 : TYPE;
			if (!pattern.matcher(name).matches()) {
				results.addError(msg(PatternMatchFail, name, pattern), field);
			}
		} else if (openApi31 && type instanceof List<?> types) {
			if (types.isEmpty() || new HashSet<>(types).size() != types.size()
					|| !types.stream().allMatch(item -> item instanceof String name && TYPE_31.matcher(name).matches())) {
				results.addError(msg(OpenApi3Messages.InvalidSchemaTypes, types), field);
			}
		} else {
			String actual = type == null ? "Null" : getJsonValueType(field.toJson().getClass());
			results.addError(msg(WrongTypeJson, actual, allowed), field);
		}
	}

	private void checkReadWrite(Schema schema) {
		if (schema.isReadOnly() && schema.isWriteOnly()) {
			results.addError(msg(ROnlyAndWOnly), value);
		}
	}
}
