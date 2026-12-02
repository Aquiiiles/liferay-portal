/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class ServiceCallRewriter {

	public ServiceCallRewriter(JSONFactory jsonFactory) throws Exception {
		JSONObject jsonObject = jsonFactory.createJSONObject(
			StringUtil.read(
				ServiceCallRewriter.class,
				"dependencies/template_script_rewriter.json"));

		_servicesJSONObject = jsonObject.getJSONObject("services");
	}

	public Set<String> getCustomServiceClassNames(String script) {
		Set<String> customServiceClassNames = new LinkedHashSet<>();

		Map<String, Set<String>> serviceVariableNames =
			_getServiceVariableNames(script);

		for (String className : serviceVariableNames.keySet()) {
			if (!className.startsWith("com.liferay.")) {
				customServiceClassNames.add(className);
			}
		}

		return customServiceClassNames;
	}

	public Set<String> getUnsupportedServiceCalls(String script) {
		Set<String> unsupportedServiceCalls = new LinkedHashSet<>();

		Map<String, Set<String>> serviceVariableNames =
			_getServiceVariableNames(script);

		for (Map.Entry<String, Set<String>> entry :
				serviceVariableNames.entrySet()) {

			String className = entry.getKey();

			if (!_isClassicServiceClassName(className)) {
				continue;
			}

			Pattern pattern = Pattern.compile(
				_getServiceRegex(className, entry.getValue()) + "(\\w+)\\(");

			Matcher matcher = pattern.matcher(script);

			while (matcher.find()) {
				unsupportedServiceCalls.add(
					StringBundler.concat(
						StringUtil.extractLast(className, CharPool.PERIOD),
						StringPool.PERIOD, matcher.group(2)));
			}
		}

		return unsupportedServiceCalls;
	}

	public String removeUnusedServiceVariables(
		String originalScript, String script) {

		Set<String> serviceVariableNames = new LinkedHashSet<>();

		Matcher matcher = _serviceVariablePattern.matcher(originalScript);

		while (matcher.find()) {
			if (matcher.group(1) != null) {
				serviceVariableNames.add(matcher.group(1));
			}
		}

		for (String serviceVariableName : serviceVariableNames) {
			Pattern pattern = Pattern.compile(
				StringBundler.concat(
					_BOUNDARY, Pattern.quote(serviceVariableName),
					"\\s*=\\s*(?:serviceLocator\\.findService\\(\\s*(?:",
					"\"[^\"]*\"|'[^']*')\\s*\\)|staticUtil\\[\\s*(?:",
					"\"[^\"]*\"|'[^']*')\\s*\\])\\s*"));

			matcher = pattern.matcher(originalScript);

			if (!_hasVariable(matcher.replaceAll(""), serviceVariableName)) {
				continue;
			}

			matcher = pattern.matcher(script);

			String newScript = matcher.replaceAll("");

			if (_hasVariable(newScript, serviceVariableName)) {
				continue;
			}

			script = newScript;
		}

		matcher = _emptyAssignmentPattern.matcher(script);

		return matcher.replaceAll("");
	}

	public String rewrite(String objectDefinitionClassName, String script) {
		Map<String, Set<String>> serviceVariableNames =
			_getServiceVariableNames(script);

		for (Map.Entry<String, Set<String>> entry :
				serviceVariableNames.entrySet()) {

			String className = entry.getKey();

			JSONObject jsonObject = _servicesJSONObject.getJSONObject(
				className);

			if (jsonObject == null) {
				continue;
			}

			String serviceRegex = _getServiceRegex(className, entry.getValue());

			JSONArray replacementsJSONArray = jsonObject.getJSONArray(
				"replacements");

			for (int i = 0; i < replacementsJSONArray.length(); i++) {
				JSONObject replacementJSONObject =
					replacementsJSONArray.getJSONObject(i);

				String to = replacementJSONObject.getString("to");

				if (to.contains(_PLACEHOLDER_OBJECT_DEFINITION_CLASS_NAME) &&
					(objectDefinitionClassName == null)) {

					continue;
				}

				String replacement = Matcher.quoteReplacement(to);

				replacement = StringUtil.replace(
					replacement,
					new String[] {
						Matcher.quoteReplacement(_PLACEHOLDER_ARGUMENT),
						Matcher.quoteReplacement(_PLACEHOLDER_ASSET_ENTRY),
						Matcher.quoteReplacement(
							_PLACEHOLDER_OBJECT_DEFINITION_CLASS_NAME),
						Matcher.quoteReplacement(_PLACEHOLDER_SERVICE)
					},
					new String[] {
						"$2", "$2",
						Matcher.quoteReplacement(
							StringBundler.concat(
								StringPool.QUOTE, objectDefinitionClassName,
								StringPool.QUOTE)),
						"$1"
					});

				script = script.replaceAll(
					serviceRegex +
						_getRegex(replacementJSONObject.getString("from")),
					replacement);
			}
		}

		return script;
	}

	private String _getRegex(String from) {
		StringBundler sb = new StringBundler();

		int i = 0;

		while (i < from.length()) {
			if (from.startsWith(_PLACEHOLDER_ANY, i)) {
				sb.append("(?:");
				sb.append(_REGEX_ARGUMENT);
				sb.append(")");

				i += _PLACEHOLDER_ANY.length();

				continue;
			}

			if (from.startsWith(_PLACEHOLDER_ARGUMENT, i)) {
				sb.append("(");
				sb.append(_REGEX_ARGUMENT);
				sb.append(")");

				i += _PLACEHOLDER_ARGUMENT.length();

				continue;
			}

			if (from.startsWith(_PLACEHOLDER_ASSET_ENTRY, i)) {
				sb.append("(\\w+)");

				i += _PLACEHOLDER_ASSET_ENTRY.length();

				continue;
			}

			char c = from.charAt(i);

			i++;

			if (c == CharPool.CLOSE_PARENTHESIS) {
				sb.append("\\s*\\)");
			}
			else if (c == CharPool.COMMA) {
				sb.append("\\s*,\\s*");

				while ((i < from.length()) &&
					   (from.charAt(i) == CharPool.SPACE)) {

					i++;
				}
			}
			else if (c == CharPool.OPEN_PARENTHESIS) {
				sb.append("\\(\\s*");
			}
			else if (c == CharPool.QUOTE) {
				sb.append("[\"']");
			}
			else {
				sb.append(Pattern.quote(String.valueOf(c)));
			}
		}

		return sb.toString();
	}

	private String _getServiceRegex(
		String className, Set<String> variableNames) {

		StringBundler sb = new StringBundler();

		sb.append(_BOUNDARY);
		sb.append("((?:");

		for (String variableName : variableNames) {
			sb.append(Pattern.quote(variableName));
			sb.append(StringPool.PIPE);
		}

		sb.append("serviceLocator\\.findService\\(\\s*[\"']");
		sb.append(Pattern.quote(className));
		sb.append("[\"']\\s*\\)|staticUtil\\[\\s*[\"']");
		sb.append(Pattern.quote(className + "Util"));
		sb.append("[\"']\\s*\\]))\\.");

		return sb.toString();
	}

	private Map<String, Set<String>> _getServiceVariableNames(String script) {
		Map<String, Set<String>> serviceVariableNames = new LinkedHashMap<>();

		Matcher matcher = _serviceVariablePattern.matcher(script);

		while (matcher.find()) {
			String className = matcher.group(2);

			if (className == null) {
				className = matcher.group(3);
			}

			serviceVariableNames.computeIfAbsent(
				className, key -> new LinkedHashSet<>());

			if (matcher.group(1) != null) {
				Set<String> variableNames = serviceVariableNames.get(className);

				variableNames.add(matcher.group(1));
			}
		}

		return serviceVariableNames;
	}

	private boolean _hasVariable(String script, String variableName) {
		Pattern pattern = Pattern.compile(
			"(?<![\\w.?])" + Pattern.quote(variableName) + "(?!\\w)");

		Matcher matcher = pattern.matcher(script);

		return matcher.find();
	}

	private boolean _isClassicServiceClassName(String className) {
		for (String classicPackageName : _CLASSIC_PACKAGE_NAMES) {
			if (className.startsWith(classicPackageName)) {
				return true;
			}
		}

		return false;
	}

	private static final String _BOUNDARY = "(?<![\\w.])";

	private static final String[] _CLASSIC_PACKAGE_NAMES = {
		"com.liferay.blogs.", "com.liferay.dynamic.data.mapping.",
		"com.liferay.journal."
	};

	private static final String _PLACEHOLDER_ANY = "[$ANY$]";

	private static final String _PLACEHOLDER_ARGUMENT = "[$ARGUMENT$]";

	private static final String _PLACEHOLDER_ASSET_ENTRY = "[$ASSET_ENTRY$]";

	private static final String _PLACEHOLDER_OBJECT_DEFINITION_CLASS_NAME =
		"[$OBJECT_DEFINITION_CLASS_NAME$]";

	private static final String _PLACEHOLDER_SERVICE = "[$SERVICE$]";

	private static final String _REGEX_ARGUMENT =
		"(?:[^,()\"']|\"[^\"]*\"|'[^']*'|\\([^()]*\\))+?";

	private static final Pattern _emptyAssignmentPattern = Pattern.compile(
		"(?m)^[ \\t]*<#(?:assign|global|local)\\s*/?>[ \\t]*\\r?\\n|" +
			"<#(?:assign|global|local)\\s*/?>");
	private static final Pattern _serviceVariablePattern = Pattern.compile(
		StringBundler.concat(
			_BOUNDARY,
			"(?:(\\w+)\\s*=\\s*)?(?:serviceLocator\\.findService\\(\\s*[\"']",
			"([^\"']*)[\"']\\s*\\)|staticUtil\\[\\s*[\"']([^\"']*)Util",
			"[\"']\\s*\\])"));

	private final JSONObject _servicesJSONObject;

}