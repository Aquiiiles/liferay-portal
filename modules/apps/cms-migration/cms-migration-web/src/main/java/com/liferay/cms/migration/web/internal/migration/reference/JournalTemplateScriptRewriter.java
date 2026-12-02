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

		String pathPattern = _getPathPattern(fieldSetNames);

		for (Map.Entry<String, DDMFormField> entry : ddmFormFields.entrySet()) {
			String name = entry.getKey();

			if (unsupportedNames.contains(name)) {
				continue;
			}

			if (CMSMigrationDDMFormFieldUtil.isTypeImage(entry.getValue())) {
				String altObjectFieldName =
					CMSMigrationDDMFormFieldUtil.getAltObjectFieldName(
						entry.getValue());

				script = _replaceAltAttribute(
					_getDataExpression("ObjectField_" + altObjectFieldName),
					name, pathPattern, script);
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

		JournalArticleTagRewriter.Result journalArticleTagRewriterResult =
			_journalArticleTagRewriter.rewrite(
				StringBundler.concat(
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
		String expression, RepeatableGroupNode repeatableGroupNode,
		Queue<Map.Entry<String, RepeatableGroupNode>> queue, String script,
		Set<String> visitedKeys) {

		Pattern pattern = Pattern.compile(
			StringBundler.concat(
				"<#list\\s+", Pattern.quote(expression),
				"\\s+as\\s+([A-Za-z_]\\w*)"));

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

	private String _getPathPattern(Set<String> fieldSetNames) {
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

	private String _replaceAltAttribute(
		String altExpression, String name, String pathPattern, String script) {

		if (_isNotVariableName(name)) {
			return script;
		}

		return script.replaceAll(
			StringBundler.concat(
				"(?<![\\w.\"'])", pathPattern, Pattern.quote(name),
				_ALT_ATTRIBUTE_PATTERN),
			Matcher.quoteReplacement(altExpression));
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

	private String _rewriteRepeatableGroupAlias(
		String alias, Queue<Map.Entry<String, RepeatableGroupNode>> queue,
		RepeatableGroupNode repeatableGroupNode, Result result, String script,
		Set<String> visitedKeys) {

		String aliasPattern = "(?<![\\w.\"'])" + Pattern.quote(alias);

		String prefix = StringBundler.concat(
			aliasPattern, "\\.",
			_getPathPattern(repeatableGroupNode._fieldSetNames));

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
					prefix, Pattern.quote(entry.getKey()), _SIBLINGS_PATTERN),
				Matcher.quoteReplacement(expression));

			_addRepeatableGroupAliases(
				expression, nestedRepeatableGroupNode, queue, script,
				visitedKeys);
		}

		Map<String, DDMFormField> itemDDMFormFields = new LinkedHashMap<>(
			repeatableGroupNode._itemDDMFormFields);

		DDMFormField ddmFormField = repeatableGroupNode._ddmFormField;

		if (!Objects.equals(
				ddmFormField.getType(), DDMFormFieldTypeConstants.FIELDSET)) {

			itemDDMFormFields.put(
				StringPool.BLANK,
				CMSMigrationDDMFormFieldUtil.getNonrepeatableDDMFormField(
					ddmFormField));
		}

		for (Map.Entry<String, DDMFormField> entry :
				itemDDMFormFields.entrySet()) {

			String itemPattern = aliasPattern;
			String name = entry.getKey();

			if (!name.isEmpty()) {
				itemPattern = prefix + Pattern.quote(name);
			}

			DDMFormField itemDDMFormField = entry.getValue();

			String reference = StringBundler.concat(
				alias, StringPool.PERIOD,
				CMSMigrationDDMFormFieldUtil.getObjectFieldName(
					itemDDMFormField));

			script = script.replaceAll(
				itemPattern + _ALT_ATTRIBUTE_PATTERN,
				Matcher.quoteReplacement("((" + reference + "Alt)!\"\")"));
			script = script.replaceAll(
				itemPattern + _FILE_ENTRY_ID_ATTRIBUTE_PATTERN,
				Matcher.quoteReplacement("((" + reference + ".id?c)!\"\")"));

			String newScript = script.replaceAll(
				itemPattern + _DATA_PATTERN,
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
			aliasPattern + "((?:\\.[A-Za-z_]\\w*)+)\\(");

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

			String itemsVariableName = name + "RepeatableGroupItems";

			String newScript = script.replaceAll(
				StringBundler.concat(
					"(?<![\\w.\"'])(?:[A-Za-z_]\\w*\\.)*", Pattern.quote(name),
					_SIBLINGS_PATTERN),
				itemsVariableName);

			if (newScript.equals(script)) {
				continue;
			}

			script = newScript;

			RepeatableGroupNode repeatableGroupNode = entry.getValue();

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
				itemsVariableName, repeatableGroupNode, queue, script,
				visitedKeys);
		}

		Map.Entry<String, RepeatableGroupNode> entry = null;

		while ((entry = queue.poll()) != null) {
			script = _rewriteRepeatableGroupAlias(
				entry.getKey(), queue, entry.getValue(), result, script,
				visitedKeys);
		}

		return script;
	}

	private static final String _ALT_ATTRIBUTE_PATTERN =
		"\\.getAttribute\\(\\s*[\"']alt[\"']\\s*\\)";

	private static final String _DATA_PATTERN =
		"\\.(?:getData\\(\\)|data(?![\\w(]))";

	private static final String _FILE_ENTRY_ID_ATTRIBUTE_PATTERN =
		"\\.getAttribute\\(\\s*[\"']fileEntryId[\"']\\s*\\)";

	private static final String _SIBLINGS_PATTERN =
		"\\.(?:getSiblings\\(\\)|siblings(?![\\w(]))";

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