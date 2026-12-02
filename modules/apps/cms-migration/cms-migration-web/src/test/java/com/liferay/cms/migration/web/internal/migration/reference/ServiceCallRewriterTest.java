/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Albert Gomes Cabral
 */
public class ServiceCallRewriterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testRewrite() throws Exception {
		ServiceCallRewriter serviceCallRewriter = new ServiceCallRewriter(
			new JSONFactoryImpl());

		String originalScript = StringBundler.concat(
			"<#assign assetEntryLocalService = serviceLocator.findService(",
			"\"com.liferay.asset.kernel.service.AssetEntryLocalService\")\n",
			"fooService = serviceLocator.findService(\"com.acme.FooService\")",
			"\njournalArticleLocalService = serviceLocator.findService(",
			"\"com.liferay.journal.service.JournalArticleLocalService\")\n",
			"journalArticleResourceLocalService = serviceLocator.findService(",
			"\"com.liferay.journal.service.",
			"JournalArticleResourceLocalService\")\nresourcePrimKey = ",
			"journalArticleResourceLocalService.getArticleResourcePrimKey(",
			"themeDisplay.getScopeGroupId(),\n\tarticleId)\nassetEntry = ",
			"assetEntryLocalService.getEntry('com.liferay.journal.model.",
			"JournalArticle', resourcePrimKey) />${fooService.getFoo()}",
			"${journalArticleLocalService.getArticle(1)}");

		String script = serviceCallRewriter.removeUnusedServiceVariables(
			originalScript,
			serviceCallRewriter.rewrite(
				"com.liferay.object.model.ObjectDefinition#C_Test",
				originalScript));

		Assert.assertEquals(
			StringBundler.concat(
				"<#assign assetEntryLocalService = serviceLocator.findService(",
				"\"com.liferay.asset.kernel.service.AssetEntryLocalService\")",
				"\nfooService = serviceLocator.findService(\"com.acme.",
				"FooService\")\njournalArticleLocalService = serviceLocator.",
				"findService(\"com.liferay.journal.service.",
				"JournalArticleLocalService\")\nresourcePrimKey = getterUtil.",
				"getLong(articleId)\nassetEntry = assetEntryLocalService.",
				"getEntry(\"com.liferay.object.model.ObjectDefinition#C_Test\"",
				", resourcePrimKey) />${fooService.getFoo()}",
				"${journalArticleLocalService.getArticle(1)}"),
			script);
		Assert.assertEquals(
			SetUtil.fromArray("com.acme.FooService"),
			serviceCallRewriter.getCustomServiceClassNames(script));
		Assert.assertEquals(
			SetUtil.fromArray("JournalArticleLocalService.getArticle"),
			serviceCallRewriter.getUnsupportedServiceCalls(script));
	}

}