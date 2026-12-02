/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class JournalArticleTagRewriter {

	public static final String KEY_PREFIX_OBJECT_DEFINITION =
		"objectDefinition_";

	public Result rewrite(boolean keepJournalArticles, String script) {
		Result result = new Result();

		StringBuilder sb = new StringBuilder();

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
			result._script = script;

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

	private static final String _TOKEN = "[$CMS_MIGRATION_TEMPLATE_ENTRY_IDS$]";

	private static final String _VARIABLE_NAME = "cmsMigrationTemplateEntryIds";

	private static final Pattern _articleIdPattern = Pattern.compile(
		"(.+)\\.(?:articleId|getArticleId\\(\\))");
	private static final Pattern _assignmentPattern = Pattern.compile(
		StringBundler.concat(
			"<#assign ", _VARIABLE_NAME, " = (", Pattern.quote(_TOKEN),
			"|\\{[^}]*\\}) />"));
	private static final Pattern _attributePattern = Pattern.compile(
		"(\\w+)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s\"']+)");
	private static final Pattern _ddmTemplateKeyPattern = Pattern.compile(
		".+\\.(?:DDMTemplateKey|ddmTemplateKey|getDDMTemplateKey\\(\\))");
	private static final Pattern _tagPattern = Pattern.compile(
		"<@liferay_journal\\s*\\[\\s*[\"']journal-article[\"']\\s*\\]\\s+" +
			"((?:[^>\"']|\"[^\"]*\"|'[^']*')*?)/>");

}