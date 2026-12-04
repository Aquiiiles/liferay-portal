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

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.function.BiFunction;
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

		_getLayoutFriendlyURLFunction = StringUtil.read(
			JournalTemplateScriptRewriter.class.getClassLoader(),
			"com/liferay/cms/migration/web/internal/migration/template" +
				"/dependencies/get_layout_friendly_url.ftl");

		_changedReservedVariableNames = JSONUtil.toStringSet(
			jsonObject.getJSONArray("changedReservedVariableNames"));
		_reservedVariablesJSONObject = jsonObject.getJSONObject(
			"reservedVariables");
		_tokensJSONObject = jsonObject.getJSONObject("tokens");
		_unsupportedReferences = JSONUtil.toStringSet(
			jsonObject.getJSONArray("unsupportedReferences"));

		_serviceCallRewriter = new ServiceCallRewriter(jsonFactory);
	}

	public Result rewrite(
		DDMForm ddmForm, Map<String, String> literalTokens,
		String objectDefinitionClassName, long objectDefinitionId,
		BiFunction<DDMFormField, Long, RepeatableGroup>
			repeatableGroupBiFunction,
		String script, String templatesPath) {

		Result result = new Result();

		String originalScript = script;

		script = _serviceCallRewriter.rewrite(
			objectDefinitionClassName, script);

		Map<String, RepeatableGroupNode> repeatableGroupNodes =
			new LinkedHashMap<>();

		_collectRepeatableGroupNodes(
			ddmForm.getDDMFormFields(), objectDefinitionId,
			repeatableGroupBiFunction, repeatableGroupNodes);

		StringBundler repeatableGroupAssignmentsSB = new StringBundler();

		script = _rewriteRepeatableGroups(
			repeatableGroupAssignmentsSB, repeatableGroupNodes, result, script);

		Map<String, DDMFormField> ddmFormFields = new LinkedHashMap<>();
		Set<String> fieldSetNames = new LinkedHashSet<>();
		Set<String> unsupportedNames = new LinkedHashSet<>();

		for (DDMFormField ddmFormField : ddmForm.getDDMFormFields()) {
			_collectDDMFormFields(
				ddmFormField, ddmFormFields, fieldSetNames, true,
				unsupportedNames);
		}

		String pathRegex = _getPathRegex(fieldSetNames);

		for (Map.Entry<String, DDMFormField> entry : ddmFormFields.entrySet()) {
			String name = entry.getKey();

			if (unsupportedNames.contains(name)) {
				continue;
			}

			DDMFormField ddmFormField = entry.getValue();

			if (CMSMigrationDDMFormFieldUtil.isTypeImage(ddmFormField)) {
				String altObjectFieldName =
					CMSMigrationDDMFormFieldUtil.getAltObjectFieldName(
						ddmFormField);

				script = _replaceAltAttribute(
					_getDataExpression("ObjectField_" + altObjectFieldName),
					name, pathRegex, script);
			}

			String objectFieldName =
				CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField);

			script = _replaceExistsOperator(
				name, pathRegex, script, "ObjectField_" + objectFieldName);

			if (Objects.equals(
					ddmFormField.getType(),
					DDMFormFieldTypeConstants.LINK_TO_LAYOUT) &&
				!_isNotVariableName(name)) {

				script = script.replaceAll(
					StringBundler.concat(
						_REGEX_BOUNDARY, pathRegex, Pattern.quote(name),
						_REGEX_FRIENDLY_URL),
					Matcher.quoteReplacement(
						StringBundler.concat(
							"getLayoutFriendlyURL(",
							_getDataExpression(ddmFormField), ")")));
			}

			String newScript = _replaceData(
				_getDataExpression(ddmFormField), name, pathRegex, script);

			if (!newScript.equals(script) &&
				_changedBusinessTypes.contains(
					CMSMigrationDDMFormFieldUtil.getBusinessType(
						ddmFormField))) {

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

		String layoutFriendlyURLFunction = StringPool.BLANK;

		if (script.contains("getLayoutFriendlyURL(")) {
			layoutFriendlyURLFunction =
				_getLayoutFriendlyURLFunction + StringPool.NEW_LINE;
		}

		JournalArticleTagRewriter.Result journalArticleTagRewriterResult =
			_journalArticleTagRewriter.rewrite(
				StringBundler.concat(
					layoutFriendlyURLFunction,
					_getAssignments(
						literalTokens.get("article_group_id"), script,
						templatesPath),
					repeatableGroupAssignmentsSB, script));

		if (journalArticleTagRewriterResult.isDefaultTemplate()) {
			result._changedVariableNames.add("getDDMTemplateKey");
		}

		result._script = _serviceCallRewriter.removeUnusedServiceVariables(
			originalScript, journalArticleTagRewriterResult.getScript());

		result._customServiceClassNames.addAll(
			_serviceCallRewriter.getCustomServiceClassNames(result._script));
		result._unsupportedServiceCalls.addAll(
			_serviceCallRewriter.getUnsupportedServiceCalls(result._script));

		return result;
	}

	public static class Result {

		public Set<String> getChangedVariableNames() {
			return _changedVariableNames;
		}

		public Set<String> getCustomServiceClassNames() {
			return _customServiceClassNames;
		}

		public String getScript() {
			return _script;
		}

		public Set<String> getUnsupportedReferences() {
			return _unsupportedReferences;
		}

		public Set<String> getUnsupportedServiceCalls() {
			return _unsupportedServiceCalls;
		}

		private final Set<String> _changedVariableNames = new LinkedHashSet<>();
		private final Set<String> _customServiceClassNames =
			new LinkedHashSet<>();
		private String _script;
		private final Set<String> _unsupportedReferences =
			new LinkedHashSet<>();
		private final Set<String> _unsupportedServiceCalls =
			new LinkedHashSet<>();

	}

	private void _addRepeatableGroupAliases(
		String expression, Queue<Map.Entry<String, RepeatableGroupNode>> queue,
		RepeatableGroupNode repeatableGroupNode, String script,
		Set<String> visitedKeys) {

		Pattern pattern = Pattern.compile(
			StringBundler.concat(
				"<#list\\s+", Pattern.quote(expression),
				"\\s+as\\s+([\\p{L}_][\\p{L}\\p{N}_]*)"));

		Matcher matcher = pattern.matcher(script);

		while (matcher.find()) {
			String alias = matcher.group(1);

			if (visitedKeys.add(
					alias + StringPool.POUND +
						System.identityHashCode(repeatableGroupNode))) {

				queue.add(Map.entry(alias, repeatableGroupNode));
			}
		}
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

			DDMFormField mainDDMFormField = _getMainDDMFormField(ddmFormField);

			if (mainDDMFormField != null) {
				fieldSetNames.add(mainDDMFormField.getFieldReference());
			}

			unsupportedNames.add(name);
		}

		for (DDMFormField nestedDDMFormField :
				ddmFormField.getNestedDDMFormFields()) {

			_collectDDMFormFields(
				nestedDDMFormField, ddmFormFields, fieldSetNames, supported,
				unsupportedNames);
		}
	}

	private void _collectRepeatableGroupItems(
		List<DDMFormField> ddmFormFields,
		BiFunction<DDMFormField, Long, RepeatableGroup>
			repeatableGroupBiFunction,
		RepeatableGroupNode repeatableGroupNode) {

		for (DDMFormField ddmFormField : ddmFormFields) {
			if (CMSMigrationDDMFormFieldUtil.isIgnoredField(ddmFormField)) {
				continue;
			}

			String name = ddmFormField.getFieldReference();

			if (ddmFormField.isRepeatable()) {
				RepeatableGroup repeatableGroup =
					repeatableGroupBiFunction.apply(
						ddmFormField,
						repeatableGroupNode._repeatableGroup.
							getObjectDefinitionId());

				if (repeatableGroup == null) {
					continue;
				}

				RepeatableGroupNode nestedRepeatableGroupNode =
					new RepeatableGroupNode(ddmFormField, repeatableGroup);

				_collectRepeatableGroupItems(
					ddmFormField.getNestedDDMFormFields(),
					repeatableGroupBiFunction, nestedRepeatableGroupNode);

				repeatableGroupNode._nestedRepeatableGroupNodes.put(
					name, nestedRepeatableGroupNode);

				continue;
			}

			if (Objects.equals(
					ddmFormField.getType(),
					DDMFormFieldTypeConstants.FIELDSET)) {

				repeatableGroupNode._fieldSetNames.add(name);

				DDMFormField mainDDMFormField = _getMainDDMFormField(
					ddmFormField);

				if (mainDDMFormField != null) {
					repeatableGroupNode._fieldSetNames.add(
						mainDDMFormField.getFieldReference());
				}
			}
			else {
				repeatableGroupNode._itemDDMFormFields.put(name, ddmFormField);
			}

			_collectRepeatableGroupItems(
				ddmFormField.getNestedDDMFormFields(),
				repeatableGroupBiFunction, repeatableGroupNode);
		}
	}

	private void _collectRepeatableGroupNodes(
		List<DDMFormField> ddmFormFields, long objectDefinitionId,
		BiFunction<DDMFormField, Long, RepeatableGroup>
			repeatableGroupBiFunction,
		Map<String, RepeatableGroupNode> repeatableGroupNodes) {

		for (DDMFormField ddmFormField : ddmFormFields) {
			if (CMSMigrationDDMFormFieldUtil.isIgnoredField(ddmFormField)) {
				continue;
			}

			if (!ddmFormField.isRepeatable()) {
				_collectRepeatableGroupNodes(
					ddmFormField.getNestedDDMFormFields(), objectDefinitionId,
					repeatableGroupBiFunction, repeatableGroupNodes);

				continue;
			}

			RepeatableGroup repeatableGroup = repeatableGroupBiFunction.apply(
				ddmFormField, objectDefinitionId);

			if (repeatableGroup == null) {
				continue;
			}

			RepeatableGroupNode repeatableGroupNode = new RepeatableGroupNode(
				ddmFormField, repeatableGroup);

			_collectRepeatableGroupItems(
				ddmFormField.getNestedDDMFormFields(),
				repeatableGroupBiFunction, repeatableGroupNode);

			repeatableGroupNodes.put(
				ddmFormField.getFieldReference(), repeatableGroupNode);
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
		String objectFieldName =
			CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField);

		return _getDataExpression(
			_getDataExpression("ObjectField_" + objectFieldName), ddmFormField);
	}

	private String _getDataExpression(String variableName) {
		return StringBundler.concat(
			".vars[", _quote(variableName), "].getData()");
	}

	private String _getDataExpression(
		String dataExpression, DDMFormField ddmFormField) {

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

	private String _getItemDataExpression(
		String alias, DDMFormField ddmFormField) {

		String businessType = CMSMigrationDDMFormFieldUtil.getBusinessType(
			ddmFormField);
		String reference = StringBundler.concat(
			alias, StringPool.PERIOD,
			CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField));

		if (businessType.equals(ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN)) {
			return "((" + reference + ")!false)?c";
		}

		String dataExpression = "((" + reference + ")!\"\")";

		if (businessType.equals(
				ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

			dataExpression = "((" + reference + ".fileURL)!\"\")";
		}
		else if (businessType.equals(
					ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {

			dataExpression = "((" + reference + ".key)!\"\")";
		}

		return _getDataExpression(dataExpression, ddmFormField);
	}

	private DDMFormField _getMainDDMFormField(DDMFormField ddmFormField) {
		String name = ddmFormField.getFieldReference();

		if (!Objects.equals(
				ddmFormField.getType(), DDMFormFieldTypeConstants.FIELDSET) ||
			!name.endsWith("FieldSet")) {

			return null;
		}

		String mainName = name.substring(0, name.lastIndexOf("FieldSet"));

		for (DDMFormField nestedDDMFormField :
				ddmFormField.getNestedDDMFormFields()) {

			if (Objects.equals(
					nestedDDMFormField.getFieldReference(), mainName) &&
				!Objects.equals(
					nestedDDMFormField.getType(),
					DDMFormFieldTypeConstants.FIELDSET)) {

				return nestedDDMFormField;
			}
		}

		return null;
	}

	private String _getNameRegex(DDMFormField ddmFormField) {
		String nameRegex = Pattern.quote(ddmFormField.getFieldReference());

		DDMFormField mainDDMFormField = _getMainDDMFormField(ddmFormField);

		if (mainDDMFormField == null) {
			return nameRegex;
		}

		return StringBundler.concat(
			"(?:", nameRegex, StringPool.PIPE,
			Pattern.quote(mainDDMFormField.getFieldReference()), ")");
	}

	private String _getPathRegex(Set<String> fieldSetNames) {
		if (fieldSetNames.isEmpty()) {
			return StringPool.BLANK;
		}

		StringBundler sb = new StringBundler();

		sb.append("(?:(?:");

		for (String fieldSetName : fieldSetNames) {
			if (sb.index() > 1) {
				sb.append(StringPool.PIPE);
			}

			sb.append(Pattern.quote(fieldSetName));
		}

		sb.append(")\\.)*");

		return sb.toString();
	}

	private boolean _isListAlias(String name, String script) {
		Pattern pattern = Pattern.compile(
			"\\sas\\s+" + Pattern.quote(name) + "(?![\\p{L}\\p{N}_])");

		Matcher matcher = pattern.matcher(script);

		return matcher.find();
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
			_REGEX_BOUNDARY + Pattern.quote(name) + "(?![\\p{L}\\p{N}_\"'])");

		Matcher matcher = pattern.matcher(script);

		return matcher.find();
	}

	private String _quote(String s) {
		String escaped = StringUtil.replace(
			s, new String[] {"\\", "\"", "${", "#{"},
			new String[] {"\\\\", "\\\"", "$\\{", "#\\{"});

		return StringPool.QUOTE + escaped + StringPool.QUOTE;
	}

	private String _replaceAltAttribute(
		String altExpression, String name, String pathRegex, String script) {

		if (_isNotVariableName(name)) {
			return script;
		}

		return script.replaceAll(
			StringBundler.concat(
				_REGEX_BOUNDARY, pathRegex, Pattern.quote(name),
				_REGEX_ALT_ATTRIBUTE),
			Matcher.quoteReplacement(altExpression));
	}

	private String _replaceData(
		String dataExpression, String name, String pathRegex, String script) {

		String replacement = Matcher.quoteReplacement(dataExpression);

		script = script.replaceAll(
			StringBundler.concat(
				"\\.vars\\[\\s*[\"']", Pattern.quote(name), "[\"']\\s*\\]",
				_REGEX_DATA),
			replacement);

		if (_isNotVariableName(name)) {
			return script;
		}

		return script.replaceAll(
			StringBundler.concat(
				_REGEX_BOUNDARY, pathRegex, Pattern.quote(name), _REGEX_DATA),
			replacement);
	}

	private String _replaceExistsOperator(
		String name, String pathRegex, String script, String variableName) {

		if (_isNotVariableName(name)) {
			return script;
		}

		return script.replaceAll(
			StringBundler.concat(
				_REGEX_BOUNDARY, pathRegex, Pattern.quote(name),
				_REGEX_EXISTS_OPERATOR),
			Matcher.quoteReplacement(
				StringBundler.concat(".vars[", _quote(variableName), "]??")));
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

	private String _rewriteRepeatableGroupAlias(
		String alias, Queue<Map.Entry<String, RepeatableGroupNode>> queue,
		RepeatableGroupNode repeatableGroupNode, Result result, String script,
		Set<String> visitedKeys) {

		String aliasRegex = _REGEX_BOUNDARY + Pattern.quote(alias);

		String prefix = StringBundler.concat(
			aliasRegex, "\\.",
			_getPathRegex(repeatableGroupNode._fieldSetNames));

		for (Map.Entry<String, RepeatableGroupNode> entry :
				repeatableGroupNode._nestedRepeatableGroupNodes.entrySet()) {

			RepeatableGroupNode nestedRepeatableGroupNode = entry.getValue();

			String expression = StringBundler.concat(
				"((", alias, StringPool.PERIOD,
				nestedRepeatableGroupNode._repeatableGroup.
					getObjectRelationshipName(),
				")![])?sort_by(\"id\")");

			script = script.replaceAll(
				StringBundler.concat(
					prefix,
					_getNameRegex(nestedRepeatableGroupNode._ddmFormField),
					_REGEX_SIBLINGS),
				Matcher.quoteReplacement(expression));

			_addRepeatableGroupAliases(
				expression, queue, nestedRepeatableGroupNode, script,
				visitedKeys);
		}

		Map<String, DDMFormField> itemDDMFormFields = new LinkedHashMap<>(
			repeatableGroupNode._itemDDMFormFields);

		DDMFormField ddmFormField = repeatableGroupNode._ddmFormField;

		DDMFormField mainDDMFormField = _getMainDDMFormField(ddmFormField);

		if (mainDDMFormField != null) {
			itemDDMFormFields.put(StringPool.BLANK, mainDDMFormField);
		}
		else if (!Objects.equals(
					ddmFormField.getType(),
					DDMFormFieldTypeConstants.FIELDSET)) {

			itemDDMFormFields.put(
				StringPool.BLANK,
				CMSMigrationDDMFormFieldUtil.getNonrepeatableDDMFormField(
					ddmFormField));
		}

		for (Map.Entry<String, DDMFormField> entry :
				itemDDMFormFields.entrySet()) {

			String itemRegex = aliasRegex;
			String name = entry.getKey();

			if (!name.isEmpty()) {
				itemRegex = prefix + Pattern.quote(name);
			}

			DDMFormField itemDDMFormField = entry.getValue();

			String reference = StringBundler.concat(
				alias, StringPool.PERIOD,
				CMSMigrationDDMFormFieldUtil.getObjectFieldName(
					itemDDMFormField));

			if (!name.isEmpty()) {
				script = script.replaceAll(
					itemRegex + _REGEX_EXISTS_OPERATOR,
					Matcher.quoteReplacement("(" + reference + ")??"));
			}

			script = script.replaceAll(
				itemRegex + _REGEX_ALT_ATTRIBUTE,
				Matcher.quoteReplacement("((" + reference + "Alt)!\"\")"));

			if (Objects.equals(
					itemDDMFormField.getType(),
					DDMFormFieldTypeConstants.LINK_TO_LAYOUT)) {

				script = script.replaceAll(
					itemRegex + _REGEX_FRIENDLY_URL,
					Matcher.quoteReplacement(
						"getLayoutFriendlyURL(((" + reference + ")!\"\"))"));
			}

			script = script.replaceAll(
				itemRegex + _REGEX_FILE_ENTRY_ID_ATTRIBUTE,
				Matcher.quoteReplacement("((" + reference + ".id?c)!\"\")"));

			String newScript = script.replaceAll(
				itemRegex + _REGEX_DATA,
				Matcher.quoteReplacement(
					_getItemDataExpression(alias, itemDDMFormField)));

			if (!newScript.equals(script) &&
				_changedBusinessTypes.contains(
					CMSMigrationDDMFormFieldUtil.getBusinessType(
						itemDDMFormField))) {

				result._changedVariableNames.add(
					itemDDMFormField.getFieldReference());
			}

			script = newScript;
		}

		Pattern pattern = Pattern.compile(
			aliasRegex + "((?:\\.[\\p{L}_][\\p{L}\\p{N}_]*)+)\\(");

		Matcher matcher = pattern.matcher(script);

		while (matcher.find()) {
			String[] names = StringUtil.split(
				matcher.group(1), StringPool.PERIOD);

			if (names.length > 1) {
				result._unsupportedReferences.add(names[names.length - 2]);
			}
			else {
				result._unsupportedReferences.add(
					ddmFormField.getFieldReference());
			}
		}

		return script;
	}

	private String _rewriteRepeatableGroups(
		StringBundler assignmentsSB,
		Map<String, RepeatableGroupNode> repeatableGroupNodes, Result result,
		String script) {

		Queue<Map.Entry<String, RepeatableGroupNode>> queue =
			new ArrayDeque<>();
		Set<String> visitedKeys = new HashSet<>();

		for (Map.Entry<String, RepeatableGroupNode> entry :
				repeatableGroupNodes.entrySet()) {

			String name = entry.getKey();

			if (_isNotVariableName(name)) {
				continue;
			}

			String itemVariableName = name + "RepeatableGroupItem";
			String itemsVariableName = name + "RepeatableGroupItems";

			RepeatableGroupNode repeatableGroupNode = entry.getValue();

			String nameRegex = StringBundler.concat(
				_REGEX_BOUNDARY, "(?:[\\p{L}_][\\p{L}\\p{N}_]*\\.)*",
				_getNameRegex(repeatableGroupNode._ddmFormField));

			String newScript = script.replaceAll(
				nameRegex + _REGEX_SIBLINGS, itemsVariableName);

			String itemsScript = newScript;

			if (!_isListAlias(name, newScript)) {
				newScript = newScript.replaceAll(
					nameRegex + "(?![\\p{L}\\p{N}_\"'])", itemVariableName);
			}

			if (newScript.equals(script)) {
				continue;
			}

			script = newScript;

			RepeatableGroup repeatableGroup =
				repeatableGroupNode._repeatableGroup;

			assignmentsSB.append("<#assign ");
			assignmentsSB.append(itemsVariableName);
			assignmentsSB.append(" = ((restClient.get(\"");
			assignmentsSB.append(repeatableGroup.getRESTContextPath());
			assignmentsSB.append("/\" + .vars[\"ObjectEntry_objectEntryId\"].");
			assignmentsSB.append("getData() + \"/");
			assignmentsSB.append(repeatableGroup.getObjectRelationshipName());
			assignmentsSB.append(StringPool.QUESTION);

			Set<String> nestedFields = new LinkedHashSet<>();

			int depth = repeatableGroupNode.collectNestedFields(nestedFields);

			if (!nestedFields.isEmpty()) {
				assignmentsSB.append("nestedFields=");
				assignmentsSB.append(StringUtil.merge(nestedFields));
				assignmentsSB.append("&nestedFieldsDepth=");
				assignmentsSB.append(depth);
				assignmentsSB.append(StringPool.AMPERSAND);
			}

			assignmentsSB.append(
				"pageSize=-1\").items)![])?sort_by(\"id\") />\n");

			_addRepeatableGroupAliases(
				itemsVariableName, queue, repeatableGroupNode, script,
				visitedKeys);

			if (itemsScript.equals(script)) {
				continue;
			}

			assignmentsSB.append("<#assign ");
			assignmentsSB.append(itemVariableName);
			assignmentsSB.append(" = (");
			assignmentsSB.append(itemsVariableName);
			assignmentsSB.append("?first)!{} />\n");

			queue.add(Map.entry(itemVariableName, repeatableGroupNode));
		}

		Map.Entry<String, RepeatableGroupNode> entry = null;

		while ((entry = queue.poll()) != null) {
			script = _rewriteRepeatableGroupAlias(
				entry.getKey(), queue, entry.getValue(), result, script,
				visitedKeys);
		}

		return script;
	}

	private static final String _REGEX_ALT_ATTRIBUTE =
		"\\.getAttribute\\(\\s*[\"']alt[\"']\\s*\\)";

	private static final String _REGEX_BOUNDARY = "(?<![\\p{L}\\p{N}_.\"'])";

	private static final String _REGEX_DATA =
		"\\.(?:getData\\(\\)|data(?![\\p{L}\\p{N}_(]))";

	private static final String _REGEX_EXISTS_OPERATOR = "\\?\\?";

	private static final String _REGEX_FILE_ENTRY_ID_ATTRIBUTE =
		"\\.getAttribute\\(\\s*[\"']fileEntryId[\"']\\s*\\)";

	private static final String _REGEX_FRIENDLY_URL =
		"\\.(?:getFriendlyUrl|getUrl)\\(\\)";

	private static final String _REGEX_SIBLINGS =
		"\\.(?:getSiblings\\(\\)|siblings(?![\\p{L}\\p{N}_(]))";

	private static final Set<String> _changedBusinessTypes = Set.of(
		ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
		ObjectFieldConstants.BUSINESS_TYPE_DATE,
		ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME,
		ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST);
	private static final Pattern _tokenPattern = Pattern.compile(
		"(?<!@)@([a-z_]+)@(?!@)");
	private static final Pattern _variableNamePattern = Pattern.compile(
		"[\\p{L}_][\\p{L}\\p{N}_]*");

	private final Set<String> _changedReservedVariableNames;
	private final String _getLayoutFriendlyURLFunction;
	private final JournalArticleTagRewriter _journalArticleTagRewriter =
		new JournalArticleTagRewriter();
	private final JSONObject _reservedVariablesJSONObject;
	private final ServiceCallRewriter _serviceCallRewriter;
	private final JSONObject _tokensJSONObject;
	private final Set<String> _unsupportedReferences;

	private static class RepeatableGroupNode {

		public int collectNestedFields(Set<String> nestedFields) {
			int depth = 0;

			for (RepeatableGroupNode repeatableGroupNode :
					_nestedRepeatableGroupNodes.values()) {

				nestedFields.add(
					repeatableGroupNode._repeatableGroup.
						getObjectRelationshipName());

				depth = Math.max(
					depth,
					repeatableGroupNode.collectNestedFields(nestedFields) + 1);
			}

			return depth;
		}

		private RepeatableGroupNode(
			DDMFormField ddmFormField, RepeatableGroup repeatableGroup) {

			_ddmFormField = ddmFormField;
			_repeatableGroup = repeatableGroup;
		}

		private final DDMFormField _ddmFormField;
		private final Set<String> _fieldSetNames = new LinkedHashSet<>();
		private final Map<String, DDMFormField> _itemDDMFormFields =
			new LinkedHashMap<>();
		private final Map<String, RepeatableGroupNode>
			_nestedRepeatableGroupNodes = new LinkedHashMap<>();
		private final RepeatableGroup _repeatableGroup;

	}

}