/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class JournalArticleTagRewriter {

	public static final String KEY_PREFIX_OBJECT_DEFINITION =
		"objectDefinition_";

	public static final String KEY_PREFIX_TEMPLATE_NAME = "templateName_";

	public Set<String> getTemplateNames(String script) {
		Set<String> templateNames = new LinkedHashSet<>();

		Matcher matcher = _templateNameKeyPattern.matcher(script);

		while (matcher.find()) {
			templateNames.add(matcher.group(1));
		}

		return templateNames;
	}

	public Result rewrite(boolean keepJournalArticles, String script) {
		Result result = new Result();

		StringBuilder sb = new StringBuilder();

		String originalScript = script;

		if (!keepJournalArticles) {
			script = _rewriteTemplateKeyLookups(script);
		}

		Matcher matcher = _tagPattern.matcher(script);

		while (matcher.find()) {
			Map<String, String> attributes = new HashMap<>();

			Matcher attributeMatcher = _attributePattern.matcher(
				matcher.group(1));

			while (attributeMatcher.find()) {
				attributes.put(
					attributeMatcher.group(1), attributeMatcher.group(2));
			}

			Matcher articleIdMatcher = _articleIdPattern.matcher(
				attributes.getOrDefault("articleId", StringPool.BLANK));
			String ddmTemplateKey = attributes.get("ddmTemplateKey");

			if (!articleIdMatcher.matches() || (ddmTemplateKey == null)) {
				continue;
			}

			String entry = articleIdMatcher.group(1);

			Matcher ddmTemplateKeyMatcher = _ddmTemplateKeyPattern.matcher(
				ddmTemplateKey);

			if (ddmTemplateKeyMatcher.matches()) {
				ddmTemplateKey = StringBundler.concat(
					StringPool.QUOTE, KEY_PREFIX_OBJECT_DEFINITION, "\" + ",
					entry, ".getObjectDefinitionId()?c");

				result._defaultTemplate = true;
			}

			String templateEntryId = StringBundler.concat(
				_VARIABLE_NAME, StringPool.OPEN_BRACKET, ddmTemplateKey,
				StringPool.CLOSE_BRACKET);

			StringBundler tagSB = new StringBundler(15);

			if (keepJournalArticles) {
				tagSB.append("<#if (");
				tagSB.append(entry);
				tagSB.append(".getArticleId)??>");
				tagSB.append(matcher.group());
				tagSB.append("<#elseif (");
			}
			else {
				tagSB.append("<#if (");
			}

			tagSB.append(templateEntryId);
			tagSB.append(")??><@liferay_info[\"info-list-basic-list\"] ");
			tagSB.append("infoListObjects=[");
			tagSB.append(entry);
			tagSB.append("] itemRendererKey=\"com.liferay.template.internal.");
			tagSB.append("info.item.renderer.");
			tagSB.append("TemplateInfoItemTemplatedRenderer\" listStyleKey=");
			tagSB.append("\"unstyled\" templateKey=");
			tagSB.append(templateEntryId);
			tagSB.append(" /></#if>");

			matcher.appendReplacement(
				sb, Matcher.quoteReplacement(tagSB.toString()));

			result._rewritten = true;
		}

		if (!result._rewritten) {
			result._script = originalScript;

			return result;
		}

		matcher.appendTail(sb);

		result._script = StringBundler.concat(
			"<#assign ", _VARIABLE_NAME, " = ", _TOKEN, " />\n", sb);

		return result;
	}

	public String setTemplateEntryIds(
		Map<Long, Long> defaultTemplateEntryIds, String script,
		Map<String, Long> templateEntryIds) {

		Matcher matcher = _assignmentPattern.matcher(script);

		if (!matcher.find()) {
			return script;
		}

		Map<String, Long> sortedTemplateEntryIds = new TreeMap<>(
			templateEntryIds);

		for (Map.Entry<Long, Long> entry : defaultTemplateEntryIds.entrySet()) {
			sortedTemplateEntryIds.put(
				KEY_PREFIX_OBJECT_DEFINITION + entry.getKey(),
				entry.getValue());
		}

		StringBundler sb = new StringBundler();

		sb.append(StringPool.OPEN_CURLY_BRACE);

		for (Map.Entry<String, Long> entry :
				sortedTemplateEntryIds.entrySet()) {

			String key = entry.getKey();

			if (key.startsWith(KEY_PREFIX_TEMPLATE_NAME) &&
				!script.contains(StringPool.QUOTE + key + StringPool.QUOTE)) {

				continue;
			}

			if (sb.index() > 1) {
				sb.append(StringPool.COMMA_AND_SPACE);
			}

			sb.append(StringPool.QUOTE);
			sb.append(entry.getKey());
			sb.append("\": \"");
			sb.append(entry.getValue());
			sb.append(StringPool.QUOTE);
		}

		sb.append(StringPool.CLOSE_CURLY_BRACE);

		return StringBundler.concat(
			script.substring(0, matcher.start(1)), sb,
			script.substring(matcher.end(1)));
	}

	public static class Result {

		public String getScript() {
			return _script;
		}

		public boolean isDefaultTemplate() {
			return _defaultTemplate;
		}

		public boolean isRewritten() {
			return _rewritten;
		}

		private boolean _defaultTemplate;
		private boolean _rewritten;
		private String _script;

	}

	private void _addVariableNames(String s, Set<String> variableNames) {
		Matcher matcher = _variableNamePattern.matcher(s);

		while (matcher.find()) {
			variableNames.add(matcher.group());
		}
	}

	private List<int[]> _getAssignmentRanges(
		String script, String variableName) {

		List<int[]> ranges = new ArrayList<>();

		Matcher matcher = _assignTagPattern.matcher(script);

		while (matcher.find()) {
			String content = matcher.group(1);

			List<Integer> starts = _getAssignmentStarts(content);

			for (int i = 0; i < starts.size(); i++) {
				int start = starts.get(i);

				Matcher assignmentMatcher = _assignmentStartPattern.matcher(
					content);

				assignmentMatcher.region(start, content.length());

				if (!assignmentMatcher.lookingAt() ||
					!variableName.equals(assignmentMatcher.group(1))) {

					continue;
				}

				int end = content.length();

				if ((i + 1) < starts.size()) {
					end = starts.get(i + 1);
				}

				ranges.add(
					new int[] {
						matcher.start(1) + start, matcher.start(1) + end
					});
			}
		}

		return ranges;
	}

	private List<Integer> _getAssignmentStarts(String content) {
		List<Integer> starts = new ArrayList<>();

		int depth = 0;
		char quote = 0;

		Matcher matcher = _assignmentStartPattern.matcher(content);

		for (int i = 0; i < content.length(); i++) {
			char c = content.charAt(i);

			if (quote != 0) {
				if (c == '\\') {
					i++;
				}
				else if (c == quote) {
					quote = 0;
				}

				continue;
			}

			if ((c == '"') || (c == '\'')) {
				quote = c;
			}
			else if ((c == '(') || (c == '[') || (c == '{')) {
				depth++;
			}
			else if ((c == ')') || (c == ']') || (c == '}')) {
				depth--;
			}
			else if ((depth == 0) &&
					 ((i == 0) ||
					  Character.isWhitespace(content.charAt(i - 1)))) {

				matcher.region(i, content.length());

				if (matcher.lookingAt()) {
					starts.add(i);
				}
			}
		}

		return starts;
	}

	private String _removeUnusedAssignment(
		String script, String variableName, Set<String> variableNames) {

		List<int[]> ranges = _getAssignmentRanges(script, variableName);

		if (ranges.isEmpty()) {
			return script;
		}

		int count = 0;

		Pattern pattern = Pattern.compile(
			"(?<![\\w.])" + Pattern.quote(variableName) + "(?!\\w)");

		Matcher matcher = pattern.matcher(script);

		while (matcher.find()) {
			count++;
		}

		if (count != ranges.size()) {
			return script;
		}

		StringBuilder sb = new StringBuilder(script);

		for (int i = ranges.size() - 1; i >= 0; i--) {
			int[] range = ranges.get(i);

			_addVariableNames(
				script.substring(range[0], range[1]), variableNames);

			sb.delete(range[0], range[1]);
		}

		matcher = _emptyAssignTagPattern.matcher(sb);

		return matcher.replaceAll(StringPool.BLANK);
	}

	private String _removeUnusedAssignments(
		String script, Set<String> variableNames) {

		boolean changed = true;

		while (changed) {
			changed = false;

			for (String variableName : new ArrayList<>(variableNames)) {
				String newScript = _removeUnusedAssignment(
					script, variableName, variableNames);

				if (!newScript.equals(script)) {
					changed = true;
					script = newScript;
				}
			}
		}

		return script;
	}

	private String _rewriteTemplateKeyLookups(String script) {
		StringBuilder sb = new StringBuilder();
		Set<String> variableNames = new LinkedHashSet<>();

		Matcher matcher = _listPattern.matcher(script);

		while (matcher.find()) {
			String body = matcher.group(3);

			if (body.contains("${") || body.contains("<@")) {
				continue;
			}

			String alias = Pattern.quote(matcher.group(2));

			Pattern namePattern = Pattern.compile(
				alias + "\\.(?:getName\\(|name\\b)");

			Matcher nameMatcher = namePattern.matcher(body);

			Pattern keyPattern = Pattern.compile(
				StringBundler.concat(
					"<#assign\\s+(\\w+)\\s*=\\s*", alias,
					"\\.(?:getTemplateKey\\(\\)|templateKey)\\s*/?>"));

			Matcher keyMatcher = keyPattern.matcher(body);

			Matcher literalMatcher = _literalPattern.matcher(body);

			if (!nameMatcher.find() || !keyMatcher.find() ||
				!literalMatcher.find()) {

				continue;
			}

			String templateName = literalMatcher.group(1);

			if (templateName == null) {
				templateName = literalMatcher.group(2);
			}

			if (literalMatcher.find() || templateName.contains("\"") ||
				templateName.contains("\\")) {

				continue;
			}

			matcher.appendReplacement(
				sb,
				Matcher.quoteReplacement(
					StringBundler.concat(
						"<#assign ", keyMatcher.group(1), " = \"",
						KEY_PREFIX_TEMPLATE_NAME, templateName, "\" />")));

			_addVariableNames(matcher.group(1), variableNames);
			_addVariableNames(body, variableNames);
		}

		if (variableNames.isEmpty()) {
			return script;
		}

		matcher.appendTail(sb);

		return _removeUnusedAssignments(sb.toString(), variableNames);
	}

	private static final String _TOKEN = "[$CMS_MIGRATION_TEMPLATE_ENTRY_IDS$]";

	private static final String _VARIABLE_NAME = "cmsMigrationTemplateEntryIds";

	private static final Pattern _articleIdPattern = Pattern.compile(
		"(.+)\\.(?:articleId|getArticleId\\(\\))");
	private static final Pattern _assignTagPattern = Pattern.compile(
		"<#assign\\s+((?:[^>\"']|\"[^\"]*\"|'[^']*')*?)\\s*/?>");
	private static final Pattern _assignmentPattern = Pattern.compile(
		StringBundler.concat(
			"<#assign ", _VARIABLE_NAME, " = (", Pattern.quote(_TOKEN),
			"|\\{[^}]*\\}) />"));
	private static final Pattern _assignmentStartPattern = Pattern.compile(
		"(\\w+)\\s*=(?!=)");
	private static final Pattern _attributePattern = Pattern.compile(
		"(\\w+)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s\"']+)");
	private static final Pattern _ddmTemplateKeyPattern = Pattern.compile(
		".+\\.(?:DDMTemplateKey|ddmTemplateKey|getDDMTemplateKey\\(\\))");
	private static final Pattern _emptyAssignTagPattern = Pattern.compile(
		"(?m)^[ \\t]*<#assign\\s*/?>[ \\t]*\\r?\\n|<#assign\\s*/?>");
	private static final Pattern _listPattern = Pattern.compile(
		"<#list\\s+([\\w.()]+)\\s+as\\s+(\\w+)\\s*>" +
			"((?:(?!<#list\\b|</#list>).)*)</#list>",
		Pattern.DOTALL);
	private static final Pattern _literalPattern = Pattern.compile(
		"==\\s*(?:\"([^\"]*)\"|'([^']*)')");
	private static final Pattern _tagPattern = Pattern.compile(
		"<@liferay_journal\\s*\\[\\s*[\"']journal-article[\"']\\s*\\]\\s+" +
			"((?:[^>\"']|\"[^\"]*\"|'[^']*')*?)/>");
	private static final Pattern _templateNameKeyPattern = Pattern.compile(
		"\"" + KEY_PREFIX_TEMPLATE_NAME + "([^\"]*)\"");
	private static final Pattern _variableNamePattern = Pattern.compile(
		"(?<![\\w.])[A-Za-z_]\\w*");

}