/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Albert Gomes Cabral
 */
public class JournalArticleTagRewriterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testRewrite() {
		JournalArticleTagRewriter.Result result =
			_journalArticleTagRewriter.rewrite(
				false,
				StringBundler.concat(
					"<div><@liferay_journal[\"journal-article\"] ",
					"articleId=objectEntry.getArticleId()\n\tddmTemplateKey=",
					"templateKey groupId=objectEntry.getGroupId() /></div>"));

		Assert.assertFalse(result.isDefaultTemplate());
		Assert.assertTrue(result.isRewritten());

		Assert.assertEquals(
			StringBundler.concat(
				"<#assign cmsMigrationTemplateEntryIds = {\"KEY\": \"2\", ",
				"\"objectDefinition_1\": \"3\"} />\n<div><#if ",
				"(cmsMigrationTemplateEntryIds[templateKey])??>", _TAG,
				"infoListObjects=[objectEntry] ", _ATTRIBUTES,
				"templateKey=cmsMigrationTemplateEntryIds[templateKey] />",
				"</#if></div>"),
			_journalArticleTagRewriter.setTemplateEntryIds(
				HashMapBuilder.put(
					1L, 3L
				).build(),
				result.getScript(),
				HashMapBuilder.put(
					"KEY", 2L
				).build()));
	}

	@Test
	public void testRewriteWhenDDMTemplateKeyIsLookedUpByName() {
		JournalArticleTagRewriter.Result result =
			_journalArticleTagRewriter.rewrite(
				false,
				StringBundler.concat(
					"<#assign ddmTemplateLocalService=serviceLocator.",
					"findService(\"com.liferay.dynamic.data.mapping.service.",
					"DDMTemplateLocalService\") />\n<#assign ",
					"companyLocalService=serviceLocator.findService(\"com.",
					"liferay.portal.kernel.service.CompanyLocalService\")/>\n",
					"<#assign webId = \"liferay.com\"/>\n<#assign company = ",
					"companyLocalService.getCompanyByWebId(webId)\n",
					"globalGroupId = company.getGroup().getGroupId() />\n",
					"<#assign templates=ddmTemplateLocalService.getTemplates(",
					"globalGroupId,1) />\n<#assign rn=randomNamespace>\n",
					"<#list templates as temp>\n\t<#assign templateTitle=temp.",
					"getName(themeDisplay.getLocale()) />\n\t<#if ",
					"templateTitle == \"Card\">\n\t\t<#assign templateKey=",
					"temp.getTemplateKey() />\n\t\t<#break>\n\t</#if>\n",
					"</#list>\n<#list entries as curEntry>",
					"<@liferay_journal[\"journal-article\"] ",
					"articleId=objectEntry.getArticleId() ddmTemplateKey=",
					"templateKey groupId=objectEntry.getGroupId() /></#list>",
					"${rn}"));

		Assert.assertEquals(
			StringBundler.concat(
				"<#assign cmsMigrationTemplateEntryIds = {\"templateName_",
				"Card\": \"2\"} />\n<#assign rn=randomNamespace>\n<#assign ",
				"templateKey = \"templateName_Card\" />\n<#list entries as ",
				"curEntry><#if (cmsMigrationTemplateEntryIds[templateKey])??>",
				_TAG, "infoListObjects=[objectEntry] ", _ATTRIBUTES,
				"templateKey=cmsMigrationTemplateEntryIds[templateKey] />",
				"</#if></#list>${rn}"),
			_journalArticleTagRewriter.setTemplateEntryIds(
				Collections.emptyMap(), result.getScript(),
				HashMapBuilder.put(
					"templateName_Card", 2L
				).put(
					"templateName_Other", 3L
				).build()));
		Assert.assertEquals(
			Collections.singleton("Card"),
			_journalArticleTagRewriter.getTemplateNames(result.getScript()));
	}

	@Test
	public void testRewriteWhenDDMTemplateKeyIsMissing() {
		String script =
			"<@liferay_journal[\"journal-article\"] articleId=\"1\" />";

		JournalArticleTagRewriter.Result result =
			_journalArticleTagRewriter.rewrite(false, script);

		Assert.assertFalse(result.isRewritten());
		Assert.assertEquals(script, result.getScript());
	}

	@Test
	public void testRewriteWhenKeepingJournalArticles() {
		String tag = StringBundler.concat(
			"<@liferay_journal[\"journal-article\"] articleId = ",
			"article.getArticleId() ddmTemplateKey = ",
			"article.getDDMTemplateKey() groupId = article.getGroupId() />");

		JournalArticleTagRewriter.Result result =
			_journalArticleTagRewriter.rewrite(true, tag);

		Assert.assertTrue(result.isDefaultTemplate());

		String templateEntryId =
			"cmsMigrationTemplateEntryIds[\"objectDefinition_\" + " +
				"article.getObjectDefinitionId()?c]";

		Assert.assertEquals(
			StringBundler.concat(
				"<#assign cmsMigrationTemplateEntryIds = {} />\n<#if ",
				"(article.getArticleId)??>", tag, "<#elseif (", templateEntryId,
				")??>", _TAG, "infoListObjects=[article] ", _ATTRIBUTES,
				"templateKey=", templateEntryId, " /></#if>"),
			_journalArticleTagRewriter.setTemplateEntryIds(
				Collections.emptyMap(), result.getScript(),
				Collections.emptyMap()));
	}

	@Test
	public void testSetTemplateEntryIdsWhenTheyAreAlreadySet() {
		Assert.assertEquals(
			"<#assign cmsMigrationTemplateEntryIds = {\"KEY\": \"2\"} />\n",
			_journalArticleTagRewriter.setTemplateEntryIds(
				Collections.emptyMap(),
				"<#assign cmsMigrationTemplateEntryIds = {\"KEY\": \"1\"} />\n",
				HashMapBuilder.put(
					"KEY", 2L
				).build()));
	}

	private static final String _ATTRIBUTES = StringBundler.concat(
		"itemRendererKey=\"com.liferay.template.internal.info.item.renderer.",
		"TemplateInfoItemTemplatedRenderer\" listStyleKey=\"unstyled\" ");

	private static final String _TAG =
		"<@liferay_info[\"info-list-basic-list\"] ";

	private final JournalArticleTagRewriter _journalArticleTagRewriter =
		new JournalArticleTagRewriter();

}