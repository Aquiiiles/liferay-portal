/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.cms.migration.web.internal.migration.structure.CMSMigrationDDMFormFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.lang.reflect.Method;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class WidgetTemplateScriptRewriter {

	public WidgetTemplateScriptRewriter(JSONFactory jsonFactory)
		throws Exception {

		JSONObject jsonObject = jsonFactory.createJSONObject(
			StringUtil.read(
				WidgetTemplateScriptRewriter.class,
				"dependencies/template_script_rewriter.json"));

		_getObjectEntryFieldValueFunction = StringUtil.read(
			WidgetTemplateScriptRewriter.class.getClassLoader(),
			"com/liferay/cms/migration/web/internal/migration/template" +
				"/dependencies/get_object_entry_field_value.ftl");
		_getObjectEntryFileEntryJSONFunction = StringUtil.read(
			WidgetTemplateScriptRewriter.class.getClassLoader(),
			"com/liferay/cms/migration/web/internal/migration/template" +
				"/dependencies/get_object_entry_file_entry_json.ftl");
		_getObjectEntryFileEntryURLFunction = StringUtil.read(
			WidgetTemplateScriptRewriter.class.getClassLoader(),
			"com/liferay/cms/migration/web/internal/migration/template" +
				"/dependencies/get_object_entry_file_entry_url.ftl");
		_modelsJSONObject = jsonObject.getJSONObject("models");

		_serviceCallRewriter = new ServiceCallRewriter(jsonFactory);

		for (Method method : ObjectDefinition.class.getMethods()) {
			_objectDefinitionMethodNames.add(method.getName());
		}

		for (Method method : ObjectEntry.class.getMethods()) {
			_objectEntryMethodNames.add(method.getName());
		}
	}

	public Result rewrite(
		Set<String> attachmentObjectFieldNames, String className,
		String script) {

		Result result = new Result();

		JSONObject jsonObject = _modelsJSONObject.getJSONObject(className);

		if (jsonObject == null) {
			result._script = script;

			return result;
		}

		String originalScript = script;

		script = _serviceCallRewriter.rewrite(null, script);

		JSONArray replacementsJSONArray = jsonObject.getJSONArray(
			"replacements");

		for (int i = 0; i < replacementsJSONArray.length(); i++) {
			JSONObject replacementJSONObject =
				replacementsJSONArray.getJSONObject(i);

			String from = replacementJSONObject.getString("from");

			if (from.contains(_PLACEHOLDER_ENTRY)) {
				continue;
			}

			script = StringUtil.replace(
				script, from, replacementJSONObject.getString("to"));
		}

		script = _renameVariables(script);

		JournalArticleTagRewriter.Result journalArticleTagRewriterResult =
			_journalArticleTagRewriter.rewrite(script);

		script = journalArticleTagRewriterResult.getScript();

		if (journalArticleTagRewriterResult.isDefaultTemplate()) {
			result._changedMethodNames.add("getDDMTemplateKey");
		}

		Set<String> expressions = _getExpressions(script);

		JSONObject relatedModelsJSONObject = jsonObject.getJSONObject(
			"relatedModels");

		if (relatedModelsJSONObject != null) {
			for (String methodCall : relatedModelsJSONObject.keySet()) {
				script = _replaceRelatedModelCalls(
					relatedModelsJSONObject.getString(methodCall), expressions,
					methodCall, result, script);
			}
		}

		script = _replaceModelCalls(expressions, replacementsJSONArray, script);

		Set<String> valuesVariableNames = new LinkedHashSet<>();

		script = _replaceContentCalls(expressions, script, valuesVariableNames);

		if (!valuesVariableNames.isEmpty()) {
			result._changedMethodNames.add("getContent");

			script = _replaceDynamicElementCalls(
				attachmentObjectFieldNames, result, script,
				valuesVariableNames);

			if (script.contains("getObjectEntryFileEntryURL(")) {
				script = StringBundler.concat(
					_getObjectEntryFileEntryURLFunction, StringPool.NEW_LINE,
					script);
			}

			if (script.contains("getObjectEntryFileEntryJSON(")) {
				script = StringBundler.concat(
					_getObjectEntryFileEntryJSONFunction, StringPool.NEW_LINE,
					_replaceFileEntryCalls(script));
			}

			script = StringBundler.concat(
				_getObjectEntryFieldValueFunction, StringPool.NEW_LINE, script);
		}

		Set<String> changedMethodNames = JSONUtil.toStringSet(
			jsonObject.getJSONArray("changedMethodNames"));

		for (String expression : expressions) {
			Pattern pattern = Pattern.compile(
				_REGEX_BOUNDARY + Pattern.quote(expression) + "\\.(\\w+)\\(");

			Matcher matcher = pattern.matcher(script);

			while (matcher.find()) {
				String methodName = matcher.group(1);

				if (changedMethodNames.contains(methodName)) {
					result._changedMethodNames.add(methodName);
				}
				else if (!_objectEntryMethodNames.contains(methodName)) {
					result._unsupportedMethodNames.add(methodName);
				}
			}
		}

		script = _serviceCallRewriter.removeUnusedServiceVariables(
			originalScript, script);

		result._customServiceClassNames.addAll(
			_serviceCallRewriter.getCustomServiceClassNames(script));
		result._unsupportedServiceCalls.addAll(
			_serviceCallRewriter.getUnsupportedServiceCalls(script));

		for (String unsupportedReference :
				JSONUtil.toStringList(
					jsonObject.getJSONArray("unsupportedReferences"))) {

			if (script.contains(unsupportedReference)) {
				result._unsupportedReferences.add(unsupportedReference);
			}
		}

		result._script = script;

		return result;
	}

	public static class Result {

		public Set<String> getChangedMethodNames() {
			return _changedMethodNames;
		}

		public Set<String> getCustomServiceClassNames() {
			return _customServiceClassNames;
		}

		public String getScript() {
			return _script;
		}

		public Set<String> getUnsupportedMethodNames() {
			return _unsupportedMethodNames;
		}

		public Set<String> getUnsupportedReferences() {
			return _unsupportedReferences;
		}

		public Set<String> getUnsupportedServiceCalls() {
			return _unsupportedServiceCalls;
		}

		private final Set<String> _changedMethodNames = new LinkedHashSet<>();
		private final Set<String> _customServiceClassNames =
			new LinkedHashSet<>();
		private String _script;
		private final Set<String> _unsupportedMethodNames =
			new LinkedHashSet<>();
		private final Set<String> _unsupportedReferences =
			new LinkedHashSet<>();
		private final Set<String> _unsupportedServiceCalls =
			new LinkedHashSet<>();

	}

	private int _getExpressionEnd(char closeChar, String script, int start) {
		int depth = 0;

		for (int i = start; i < script.length(); i++) {
			char c = script.charAt(i);

			if ((c == CharPool.APOSTROPHE) || (c == CharPool.QUOTE)) {
				i = _getStringEnd(script, i) - 1;
			}
			else if ((c == closeChar) && (depth == 0)) {
				return i + 1;
			}
			else if ((c == CharPool.OPEN_BRACKET) ||
					 (c == CharPool.OPEN_CURLY_BRACE) ||
					 (c == CharPool.OPEN_PARENTHESIS)) {

				depth++;
			}
			else if ((c == CharPool.CLOSE_BRACKET) ||
					 (c == CharPool.CLOSE_CURLY_BRACE) ||
					 (c == CharPool.CLOSE_PARENTHESIS)) {

				depth--;
			}
		}

		return script.length();
	}

	private Set<String> _getExpressions(String script) {
		Set<String> expressions = _getVariableNames(script);

		Matcher matcher = _assetObjectPattern.matcher(script);

		while (matcher.find()) {
			expressions.add(matcher.group());
		}

		return expressions;
	}

	private String _getPropertyName(String expression, String from) {
		String prefix = expression + ".get";

		if (!from.startsWith(prefix) ||
			!from.endsWith(
				StringPool.OPEN_PARENTHESIS + StringPool.CLOSE_PARENTHESIS)) {

			return null;
		}

		String name = from.substring(prefix.length(), from.length() - 2);

		return StringBundler.concat(
			expression, StringPool.PERIOD,
			StringUtil.toLowerCase(name.substring(0, 1)), name.substring(1));
	}

	private int _getStringEnd(String script, int start) {
		char quoteChar = script.charAt(start);

		for (int i = start + 1; i < script.length(); i++) {
			char c = script.charAt(i);

			if (c == CharPool.BACK_SLASH) {
				i++;
			}
			else if (c == quoteChar) {
				return i + 1;
			}
		}

		return script.length();
	}

	private Set<String> _getVariableNames(String script) {
		Set<String> variableNames = new LinkedHashSet<>();

		Matcher matcher = _variablePattern.matcher(script);

		while (matcher.find()) {
			variableNames.add(matcher.group(1));
		}

		return variableNames;
	}

	private boolean _hasVariable(String script, String variableName) {
		Pattern pattern = Pattern.compile(
			_REGEX_BOUNDARY_VARIABLE + Pattern.quote(variableName) + "(?!\\w)");

		Matcher matcher = pattern.matcher(script);

		return matcher.find();
	}

	private boolean _isFileEntryJSON(int end, String script, int start) {
		String followingScript = script.substring(end);

		if (followingScript.matches("(?s)\\s*\\?eval.*")) {
			return true;
		}

		String precedingScript = script.substring(0, start);

		if (precedingScript.matches(
				"(?s).*(?:createJSONObject|looseDeserialize)\\(\\s*")) {

			return true;
		}

		Matcher matcher = _assignmentPattern.matcher(precedingScript);

		if (!matcher.find()) {
			return false;
		}

		Pattern pattern = Pattern.compile(
			StringBundler.concat(
				_REGEX_BOUNDARY_VARIABLE, Pattern.quote(matcher.group(1)),
				"\\s*\\?eval|(?:createJSONObject|looseDeserialize)\\(\\s*",
				Pattern.quote(matcher.group(1)), "\\s*\\)"));

		matcher = pattern.matcher(script);

		return matcher.find();
	}

	private String _renameExpressionVariable(
		String expression, String newVariableName, String variableName) {

		StringBundler sb = new StringBundler();

		Pattern pattern = Pattern.compile(
			_REGEX_BOUNDARY_VARIABLE + Pattern.quote(variableName) + "(?!\\w)");

		int start = 0;

		for (int i = 0; i < expression.length(); i++) {
			char c = expression.charAt(i);

			if ((c != CharPool.APOSTROPHE) && (c != CharPool.QUOTE)) {
				continue;
			}

			Matcher matcher = pattern.matcher(expression.substring(start, i));

			sb.append(matcher.replaceAll(newVariableName));

			int end = _getStringEnd(expression, i);

			sb.append(
				_renameVariable(
					newVariableName, expression.substring(i, end),
					variableName));

			start = end;

			i = end - 1;
		}

		Matcher matcher = pattern.matcher(expression.substring(start));

		sb.append(matcher.replaceAll(newVariableName));

		return sb.toString();
	}

	private String _renameVariable(
		String newVariableName, String script, String variableName) {

		StringBundler sb = new StringBundler();

		int i = 0;

		while (i < script.length()) {
			int end = -1;

			if (script.startsWith("<#--", i)) {
				end = script.indexOf("-->", i);

				if (end == -1) {
					end = script.length();
				}

				sb.append(script.substring(i, end));

				i = end;

				continue;
			}

			if (script.startsWith("${", i) || script.startsWith("#{", i)) {
				end = _getExpressionEnd(
					CharPool.CLOSE_CURLY_BRACE, script, i + 2);
			}
			else if (script.startsWith("<#", i) ||
					 script.startsWith("</#", i) ||
					 script.startsWith("<@", i) ||
					 script.startsWith("</@", i)) {

				end = _getExpressionEnd(CharPool.GREATER_THAN, script, i + 2);
			}

			if (end == -1) {
				sb.append(script.charAt(i));

				i++;

				continue;
			}

			sb.append(script.substring(i, i + 2));
			sb.append(
				_renameExpressionVariable(
					script.substring(i + 2, end), newVariableName,
					variableName));

			i = end;
		}

		return sb.toString();
	}

	private String _renameVariables(String script) {
		int count = 0;

		for (String variableName : _getVariableNames(script)) {
			count++;

			String newVariableName = "objectEntry";

			if (count > 1) {
				newVariableName += count;
			}

			if (variableName.equals(newVariableName) ||
				_hasVariable(script, newVariableName)) {

				continue;
			}

			script = _renameVariable(newVariableName, script, variableName);
		}

		return script;
	}

	private String _replaceContentCalls(
		Set<String> expressions, String script,
		Set<String> valuesVariableNames) {

		for (String expression : expressions) {
			String valuesExpression = expression + ".getValues()";

			String newScript = script.replaceAll(
				StringBundler.concat(
					"saxReaderUtil\\.read\\(\\s*", Pattern.quote(expression),
					"\\.getContent(?:ByLocale)?\\([^()]*\\)\\s*\\)"),
				Matcher.quoteReplacement(valuesExpression));

			if (newScript.equals(script)) {
				continue;
			}

			script = newScript;

			Pattern pattern = Pattern.compile(
				"(\\w+)\\s*=\\s*" + Pattern.quote(valuesExpression));

			Matcher matcher = pattern.matcher(script);

			while (matcher.find()) {
				valuesVariableNames.add(matcher.group(1));
			}
		}

		return script;
	}

	private String _replaceDynamicElementCalls(
		Set<String> attachmentObjectFieldNames, Result result, String script,
		Set<String> valuesVariableNames) {

		for (String valuesVariableName : valuesVariableNames) {
			Pattern pattern = Pattern.compile(
				StringBundler.concat(
					_REGEX_BOUNDARY, Pattern.quote(valuesVariableName),
					"\\.(?:valueOf\\(\\s*", _REGEX_DYNAMIC_ELEMENT,
					"\\s*\\)|selectSingleNode\\(\\s*", _REGEX_DYNAMIC_ELEMENT,
					"\\s*\\)\\.(?:getStringValue|getText)\\(\\))"));

			Matcher matcher = pattern.matcher(script);

			StringBuilder sb = new StringBuilder();

			while (matcher.find()) {
				String name = matcher.group(1);

				if (name == null) {
					name = matcher.group(2);
				}

				String functionName = "getObjectEntryFieldValue";
				String objectFieldName =
					CMSMigrationDDMFormFieldUtil.getObjectFieldName(name);

				if (attachmentObjectFieldNames.contains(objectFieldName)) {
					functionName = "getObjectEntryFileEntryURL";

					if (_isFileEntryJSON(
							matcher.end(), script, matcher.start())) {

						functionName = "getObjectEntryFileEntryJSON";
					}
				}

				matcher.appendReplacement(
					sb,
					Matcher.quoteReplacement(
						StringBundler.concat(
							functionName, "(", valuesVariableName, ", \"",
							objectFieldName, "\")")));
			}

			matcher.appendTail(sb);

			script = sb.toString();

			pattern = Pattern.compile(
				_REGEX_BOUNDARY + Pattern.quote(valuesVariableName) +
					"\\.(\\w+)\\(");

			matcher = pattern.matcher(script);

			while (matcher.find()) {
				result._unsupportedMethodNames.add(matcher.group(1));
			}
		}

		return script;
	}

	private String _replaceFileEntryCalls(String script) {
		script = _replaceFirstArgumentCalls(
			"(?:fetchDLFileEntry|fetchFileEntry|getDLFileEntry|getFileEntry)",
			"restClient.get(\"/headless-delivery/v1.0/documents/\" + " +
				"getterUtil.getLong(",
			script, true, ")?c)");
		script = _replaceFirstArgumentCalls(
			"getFileEntryByUuidAndGroupId",
			"restClient.get(\"/headless-delivery/v1.0/documents/\" + ", script,
			false, ")");

		return _replaceFirstArgumentCalls(
			"getPreviewURL", "((", script, false, ".contentUrl)!\"\")");
	}

	private String _replaceFirstArgumentCalls(
		String methodNameRegex, String prefix, String script,
		boolean singleArgument, String suffix) {

		Pattern pattern = Pattern.compile(
			StringBundler.concat(
				_REGEX_BOUNDARY, "[A-Za-z_]\\w*\\.", methodNameRegex, "\\("));

		Matcher matcher = pattern.matcher(script);

		StringBundler sb = new StringBundler();

		int start = 0;

		while (matcher.find(start)) {
			int end = _getExpressionEnd(
				CharPool.CLOSE_PARENTHESIS, script, matcher.end());

			int argumentEnd =
				_getExpressionEnd(CharPool.COMMA, script, matcher.end()) - 1;

			if (argumentEnd >= end) {
				argumentEnd = end - 1;
			}

			String argument = StringUtil.trim(
				script.substring(matcher.end(), argumentEnd));

			if (singleArgument &&
				(argument.isEmpty() || (argumentEnd < (end - 1)))) {

				sb.append(script.substring(start, end));
			}
			else {
				sb.append(script.substring(start, matcher.start()));
				sb.append(prefix);
				sb.append(argument);
				sb.append(suffix);
			}

			start = end;
		}

		sb.append(script.substring(start));

		return sb.toString();
	}

	private String _replaceModelCalls(
		Set<String> expressions, JSONArray replacementsJSONArray,
		String script) {

		for (String expression : expressions) {
			for (int i = 0; i < replacementsJSONArray.length(); i++) {
				JSONObject replacementJSONObject =
					replacementsJSONArray.getJSONObject(i);

				String from = replacementJSONObject.getString("from");

				if (!from.contains(_PLACEHOLDER_ENTRY)) {
					continue;
				}

				from = StringUtil.replace(from, _PLACEHOLDER_ENTRY, expression);

				String to = Matcher.quoteReplacement(
					StringUtil.replace(
						replacementJSONObject.getString("to"),
						_PLACEHOLDER_ENTRY, expression));

				script = script.replaceAll(
					_REGEX_BOUNDARY + Pattern.quote(from), to);

				String propertyName = _getPropertyName(expression, from);

				if (propertyName != null) {
					script = script.replaceAll(
						_REGEX_BOUNDARY + Pattern.quote(propertyName) +
							"(?![\\w(])",
						to);
				}
			}
		}

		return script;
	}

	private String _replaceRelatedModelCalls(
		String className, Set<String> expressions, String methodCall,
		Result result, String script) {

		Set<String> relatedExpressions = new LinkedHashSet<>();

		for (String expression : expressions) {
			String relatedExpression =
				expression + StringPool.PERIOD + methodCall;

			relatedExpressions.add(relatedExpression);

			Pattern pattern = Pattern.compile(
				StringBundler.concat(
					"(\\w+)\\s*=\\s*", Pattern.quote(relatedExpression),
					"(?![\\w.(])"));

			Matcher matcher = pattern.matcher(script);

			while (matcher.find()) {
				relatedExpressions.add(matcher.group(1));
			}
		}

		JSONObject jsonObject = _modelsJSONObject.getJSONObject(className);

		script = _replaceModelCalls(
			relatedExpressions, jsonObject.getJSONArray("replacements"),
			script);

		for (String relatedExpression : relatedExpressions) {
			Pattern pattern = Pattern.compile(
				_REGEX_BOUNDARY + Pattern.quote(relatedExpression) +
					"\\.(\\w+)\\(");

			Matcher matcher = pattern.matcher(script);

			while (matcher.find()) {
				String methodName = matcher.group(1);

				if (!_objectDefinitionMethodNames.contains(methodName)) {
					result._unsupportedMethodNames.add(methodName);
				}
			}
		}

		return script;
	}

	private static final String _PLACEHOLDER_ENTRY = "[$ENTRY$]";

	private static final String _REGEX_BOUNDARY = "(?<![\\w.])";

	private static final String _REGEX_BOUNDARY_VARIABLE = "(?<![\\w.?])";

	private static final String _REGEX_DYNAMIC_ELEMENT =
		"[\"']//dynamic-element\\[\\s*@name\\s*=\\s*\\\\?[\"']([^\"'\\\\]+)" +
			"\\\\?[\"']\\s*\\]/dynamic-content(?:\\[[^\\]]*\\])?" +
				"(?:/text\\(\\))?[\"']";

	private static final Pattern _assetObjectPattern = Pattern.compile(
		"[A-Za-z_]\\w*(?:\\.[A-Za-z_]\\w*(?:\\(\\))?)*\\.getAssetObject\\(\\)");
	private static final Pattern _assignmentPattern = Pattern.compile(
		"(\\w+)\\s*=\\s*$");
	private static final Pattern _variablePattern = Pattern.compile(
		"(\\w+)\\s*=\\s*[A-Za-z_]\\w*(?:\\.[A-Za-z_]\\w*(?:\\(\\))?)*" +
			"\\.getAssetObject\\(\\)");

	private final String _getObjectEntryFieldValueFunction;
	private final String _getObjectEntryFileEntryJSONFunction;
	private final String _getObjectEntryFileEntryURLFunction;
	private final JournalArticleTagRewriter _journalArticleTagRewriter =
		new JournalArticleTagRewriter();
	private final JSONObject _modelsJSONObject;
	private final Set<String> _objectDefinitionMethodNames =
		new LinkedHashSet<>();
	private final Set<String> _objectEntryMethodNames = new LinkedHashSet<>();
	private final ServiceCallRewriter _serviceCallRewriter;

}