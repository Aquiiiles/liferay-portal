/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.cms.migration.web.internal.migration.structure.CMSMigrationDDMFormFieldUtil;
import com.liferay.dynamic.data.mapping.form.field.type.constants.DDMFormFieldTypeConstants;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMFormFieldOptions;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class JournalTemplateScriptRewriter {

	public JournalTemplateScriptRewriter(JSONFactory jsonFactory)
		throws Exception {

		JSONObject jsonObject = jsonFactory.createJSONObject(
			StringUtil.read(
				JournalTemplateScriptRewriter.class,
				"dependencies/journal_template_script_rewriter.json"));

		_changedReservedVariableNames = JSONUtil.toStringSet(
			jsonObject.getJSONArray("changedReservedVariableNames"));
		_reservedVariablesJSONObject = jsonObject.getJSONObject(
			"reservedVariables");
		_tokensJSONObject = jsonObject.getJSONObject("tokens");
		_unsupportedReferences = JSONUtil.toStringSet(
			jsonObject.getJSONArray("unsupportedReferences"));
	}

	public Result rewrite(
		DDMForm ddmForm, Map<String, String> literalTokens, String script,
		String templatesPath) {

		Result result = new Result();

		Map<String, DDMFormField> ddmFormFields = new LinkedHashMap<>();
		Set<String> fieldSetNames = new LinkedHashSet<>();
		Set<String> unsupportedNames = new LinkedHashSet<>();

		for (DDMFormField ddmFormField : ddmForm.getDDMFormFields()) {
			_collectDDMFormFields(
				ddmFormField, ddmFormFields, fieldSetNames, true,
				unsupportedNames);
		}

		String pathPattern = StringPool.BLANK;

		if (!fieldSetNames.isEmpty()) {
			StringBundler sb = new StringBundler();

			sb.append("(?:(?:");

			for (String fieldSetName : fieldSetNames) {
				if (sb.index() > 1) {
					sb.append(StringPool.PIPE);
				}

				sb.append(Pattern.quote(fieldSetName));
			}

			sb.append(")\\.)*");

			pathPattern = sb.toString();
		}

		for (Map.Entry<String, DDMFormField> entry : ddmFormFields.entrySet()) {
			String name = entry.getKey();

			if (unsupportedNames.contains(name)) {
				continue;
			}

			String newScript = _replaceData(
				_getDataExpression(entry.getValue()), name, pathPattern,
				script);

			if (!newScript.equals(script) &&
				_changedBusinessTypes.contains(
					CMSMigrationDDMFormFieldUtil.getBusinessType(
						entry.getValue()))) {

				result._changedVariableNames.add(name);
			}

			script = newScript;
		}

		for (String name : _reservedVariablesJSONObject.keySet()) {
			String newScript = _replaceData(
				_getDataExpression(
					_reservedVariablesJSONObject.getString(name)),
				name, StringPool.BLANK, script);

			if (!newScript.equals(script) &&
				_changedReservedVariableNames.contains(name)) {

				result._changedVariableNames.add(name);
			}

			script = newScript;
		}

		for (String name : ddmFormFields.keySet()) {
			if (_isReferenced(name, script)) {
				result._unsupportedReferences.add(name);
			}
		}

		for (String name : _reservedVariablesJSONObject.keySet()) {
			if (_isReferenced(name, script)) {
				result._unsupportedReferences.add(name);
			}
		}

		for (String unsupportedReference : _unsupportedReferences) {
			if (_isReferenced(unsupportedReference, script)) {
				result._unsupportedReferences.add(unsupportedReference);
			}
		}

		script = _replaceTokens(literalTokens, script);

		String assignments = _getAssignments(
			literalTokens.get("article_group_id"), script, templatesPath);

		result._script = assignments + script;

		return result;
	}

	public static class Result {

		public Set<String> getChangedVariableNames() {
			return _changedVariableNames;
		}

		public String getScript() {
			return _script;
		}

		public Set<String> getUnsupportedReferences() {
			return _unsupportedReferences;
		}

		private final Set<String> _changedVariableNames = new LinkedHashSet<>();
		private String _script;
		private final Set<String> _unsupportedReferences =
			new LinkedHashSet<>();

	}

	private void _collectDDMFormFields(
		DDMFormField ddmFormField, Map<String, DDMFormField> ddmFormFields,
		Set<String> fieldSetNames, boolean supported,
		Set<String> unsupportedNames) {

		if (CMSMigrationDDMFormFieldUtil.isIgnoredField(ddmFormField)) {
			return;
		}

		if (CMSMigrationDDMFormFieldUtil.isJSONField(ddmFormField)) {
			supported = false;
		}

		String name = ddmFormField.getFieldReference();

		ddmFormFields.put(name, ddmFormField);

		if (!supported) {
			unsupportedNames.add(name);
		}
		else if (Objects.equals(
					ddmFormField.getType(),
					DDMFormFieldTypeConstants.FIELDSET)) {

			fieldSetNames.add(name);
			unsupportedNames.add(name);
		}

		for (DDMFormField nestedDDMFormField :
				ddmFormField.getNestedDDMFormFields()) {

			_collectDDMFormFields(
				nestedDDMFormField, ddmFormFields, fieldSetNames, supported,
				unsupportedNames);
		}
	}

	private String _getAssignments(
		String groupId, String script, String templatesPath) {

		Map<String, String> assignments = LinkedHashMapBuilder.put(
			"articleGroupId", groupId
		).put(
			"articleLocale", "locale"
		).put(
			"groupId", groupId
		).put(
			"journalTemplatesPath", _quote(templatesPath)
		).put(
			"randomNamespace", "stringUtil.randomId() + \"_\""
		).put(
			"templatesPath", _quote(templatesPath)
		).put(
			"viewMode", "\"view\""
		).build();

		StringBundler sb = new StringBundler();

		for (Map.Entry<String, String> entry : assignments.entrySet()) {
			if (!_isReferenced(entry.getKey(), script)) {
				continue;
			}

			sb.append("<#assign ");
			sb.append(entry.getKey());
			sb.append(" = ");
			sb.append(entry.getValue());
			sb.append(" />\n");
		}

		return sb.toString();
	}

	private String _getDataExpression(DDMFormField ddmFormField) {
		String dataExpression = _getDataExpression(
			"ObjectField_" +
				CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField));

		if (Objects.equals(
				ddmFormField.getType(), DDMFormFieldTypeConstants.TEXT)) {

			return "htmlUtil.escape(" + dataExpression + ")";
		}

		if (!Objects.equals(
				CMSMigrationDDMFormFieldUtil.getBusinessType(ddmFormField),
				ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {

			return dataExpression;
		}

		StringBundler sb = new StringBundler();

		sb.append("(({");

		DDMFormFieldOptions ddmFormFieldOptions =
			ddmFormField.getDDMFormFieldOptions();

		Map<String, String> optionsReferences =
			ddmFormFieldOptions.getOptionsReferences();

		for (String optionValue : ddmFormFieldOptions.getOptionsValues()) {
			if (sb.index() > 1) {
				sb.append(", ");
			}

			sb.append(
				_quote(
					CMSMigrationDDMFormFieldUtil.getListTypeEntryKey(
						optionValue)));
			sb.append(": ");
			sb.append(
				_quote(
					optionsReferences.getOrDefault(optionValue, optionValue)));
		}

		sb.append("}[");
		sb.append(dataExpression);
		sb.append("])!");
		sb.append(dataExpression);
		sb.append(")");

		return sb.toString();
	}

	private String _getDataExpression(String variableName) {
		return StringBundler.concat(
			".vars[", _quote(variableName), "].getData()");
	}

	private boolean _isNotVariableName(String name) {
		Matcher matcher = _variableNamePattern.matcher(name);

		return !matcher.matches();
	}

	private boolean _isReferenced(String name, String script) {
		if (script.contains(_quote(name)) ||
			script.contains(
				StringPool.APOSTROPHE + name + StringPool.APOSTROPHE)) {

			return true;
		}

		if (_isNotVariableName(name)) {
			return false;
		}

		Pattern pattern = Pattern.compile(
			"(?<![\\w.\"'])" + Pattern.quote(name) + "(?![\\w\"'])");

		Matcher matcher = pattern.matcher(script);

		return matcher.find();
	}

	private String _quote(String s) {
		String escaped = StringUtil.replace(
			s, new String[] {"\\", "\"", "${", "#{"},
			new String[] {"\\\\", "\\\"", "$\\{", "#\\{"});

		return StringPool.QUOTE + escaped + StringPool.QUOTE;
	}

	private String _replaceData(
		String dataExpression, String name, String pathPattern, String script) {

		String replacement = Matcher.quoteReplacement(dataExpression);

		script = script.replaceAll(
			StringBundler.concat(
				"\\.vars\\[\\s*[\"']", Pattern.quote(name), "[\"']\\s*\\]",
				_DATA_PATTERN),
			replacement);

		if (_isNotVariableName(name)) {
			return script;
		}

		return script.replaceAll(
			StringBundler.concat(
				"(?<![\\w.\"'])", pathPattern, Pattern.quote(name),
				_DATA_PATTERN),
			replacement);
	}

	private String _replaceTokens(
		Map<String, String> literalTokens, String script) {

		Matcher matcher = _tokenPattern.matcher(script);

		StringBuilder sb = new StringBuilder();

		while (matcher.find()) {
			String token = matcher.group(1);

			String replacement = literalTokens.get(token);

			if (replacement == null) {
				replacement = _tokensJSONObject.getString(token, null);
			}

			if (replacement == null) {
				replacement = matcher.group();
			}

			matcher.appendReplacement(
				sb, Matcher.quoteReplacement(replacement));
		}

		matcher.appendTail(sb);

		return sb.toString();
	}

	private static final String _DATA_PATTERN =
		"\\.(?:getData\\(\\)|data(?![\\w(]))";

	private static final Set<String> _changedBusinessTypes = Set.of(
		ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
		ObjectFieldConstants.BUSINESS_TYPE_DATE,
		ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME,
		ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST);
	private static final Pattern _tokenPattern = Pattern.compile(
		"(?<!@)@([a-z_]+)@(?!@)");
	private static final Pattern _variableNamePattern = Pattern.compile(
		"[A-Za-z_]\\w*");

	private final Set<String> _changedReservedVariableNames;
	private final JSONObject _reservedVariablesJSONObject;
	private final JSONObject _tokensJSONObject;
	private final Set<String> _unsupportedReferences;

}