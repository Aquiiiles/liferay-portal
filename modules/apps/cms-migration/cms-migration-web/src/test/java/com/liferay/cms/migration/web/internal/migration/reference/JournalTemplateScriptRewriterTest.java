/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.dynamic.data.mapping.form.field.type.constants.DDMFormFieldTypeConstants;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Albert Gomes Cabral
 */
public class JournalTemplateScriptRewriterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testRewrite() throws Exception {
		JournalTemplateScriptRewriter journalTemplateScriptRewriter =
			new JournalTemplateScriptRewriter(new JSONFactoryImpl());

		DDMForm ddmForm = new DDMForm();

		ddmForm.addDDMFormField(
			_createDDMFormField("Body", DDMFormFieldTypeConstants.RICH_TEXT));
		ddmForm.addDDMFormField(
			_createDDMFormField("Day", DDMFormFieldTypeConstants.DATE));

		DDMFormField fieldSetDDMFormField = _createDDMFormField(
			"Group", DDMFormFieldTypeConstants.FIELDSET);

		fieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("Inner", DDMFormFieldTypeConstants.RICH_TEXT));

		ddmForm.addDDMFormField(fieldSetDDMFormField);

		DDMFormField repeatableDDMFormField = _createDDMFormField(
			"Items", DDMFormFieldTypeConstants.RICH_TEXT);

		repeatableDDMFormField.setRepeatable(true);

		ddmForm.addDDMFormField(repeatableDDMFormField);

		ddmForm.addDDMFormField(
			_createDDMFormField("Title", DDMFormFieldTypeConstants.TEXT));

		String templatesPath = RandomTestUtil.randomString();

		JournalTemplateScriptRewriter.Result result =
			journalTemplateScriptRewriter.rewrite(
				ddmForm,
				HashMapBuilder.put(
					"article_group_id", "123"
				).put(
					"ddm_template_key", "KEY"
				).build(),
				StringBundler.concat(
					"<h1 id=\"${randomNamespace}\">${Title.getData()}</h1>",
					"${Body.data}${Day.getData()}${Group.Inner.getData()}",
					"${.vars[\"reserved-article-title\"].data}",
					"${.vars['reserved-article-create-date'].getData()}",
					"@ddm_template_key@ @portal_url@ @@unknown@@"),
				templatesPath);

		Assert.assertEquals(
			StringBundler.concat(
				"<#assign randomNamespace = stringUtil.randomId() + \"_\" />\n",
				"<h1 id=\"${randomNamespace}\">",
				"${htmlUtil.escape(.vars[\"ObjectField_fieldTitle\"].",
				"getData())}</h1>${.vars[\"ObjectField_body\"].getData()}",
				"${.vars[\"ObjectField_day\"].getData()}",
				"${.vars[\"ObjectField_inner\"].getData()}",
				"${.vars[\"ObjectField_title\"].getData()}",
				"${.vars[\"ObjectEntry_createDate\"].getData()}",
				"KEY ${themeDisplay.getURLPortal()} @@unknown@@"),
			result.getScript());
		Assert.assertEquals(
			SetUtil.fromArray("Day", "reserved-article-create-date"),
			result.getChangedVariableNames());
		Assert.assertEquals(
			Collections.emptySet(), result.getUnsupportedReferences());

		result = journalTemplateScriptRewriter.rewrite(
			ddmForm,
			HashMapBuilder.put(
				"article_group_id", "123"
			).build(),
			StringBundler.concat(
				"<#list Items.getSiblings() as cur>${cur.getData()}</#list>",
				"${journalContent.getContent(groupId, \"1\", \"\", \"\")}",
				"${.vars[\"reserved-article-version\"].data}"),
			templatesPath);

		Assert.assertEquals(
			StringBundler.concat(
				"<#assign groupId = 123 />\n",
				"<#list Items.getSiblings() as cur>${cur.getData()}</#list>",
				"${journalContent.getContent(groupId, \"1\", \"\", \"\")}",
				"${.vars[\"reserved-article-version\"].data}"),
			result.getScript());
		Assert.assertEquals(
			SetUtil.fromArray(
				"Items", "journalContent", "reserved-article-version"),
			result.getUnsupportedReferences());
	}

	private DDMFormField _createDDMFormField(String name, String type) {
		DDMFormField ddmFormField = new DDMFormField(name, type);

		ddmFormField.setDataType("string");
		ddmFormField.setFieldReference(name);

		return ddmFormField;
	}

}