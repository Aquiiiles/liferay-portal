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
import com.liferay.portal.kernel.util.StringUtil;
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
				"com.liferay.object.model.ObjectDefinition#C_Test", 1,
				(ddmFormField, objectDefinitionId) -> null,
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
			"com.liferay.object.model.ObjectDefinition#C_Test", 1,
			(ddmFormField, objectDefinitionId) -> null,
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

	@Test
	public void testRewriteNestedFields() throws Exception {
		JournalTemplateScriptRewriter journalTemplateScriptRewriter =
			new JournalTemplateScriptRewriter(new JSONFactoryImpl());

		DDMForm ddmForm = new DDMForm();

		DDMFormField headingFieldSetDDMFormField = _createDDMFormField(
			"HeadingFieldSet", DDMFormFieldTypeConstants.FIELDSET);

		headingFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("Heading", DDMFormFieldTypeConstants.TEXT));

		DDMFormField subheadingFieldSetDDMFormField = _createDDMFormField(
			"SubheadingFieldSet", DDMFormFieldTypeConstants.FIELDSET);

		subheadingFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField(
				"Subheading", DDMFormFieldTypeConstants.RICH_TEXT));
		subheadingFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("Url", DDMFormFieldTypeConstants.RICH_TEXT));

		headingFieldSetDDMFormField.addNestedDDMFormField(
			subheadingFieldSetDDMFormField);

		ddmForm.addDDMFormField(headingFieldSetDDMFormField);

		DDMFormField linkFieldSetDDMFormField = _createDDMFormField(
			"LinkFieldSet", DDMFormFieldTypeConstants.FIELDSET);

		linkFieldSetDDMFormField.setRepeatable(true);

		linkFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("Link", DDMFormFieldTypeConstants.RICH_TEXT));
		linkFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("Target", DDMFormFieldTypeConstants.RICH_TEXT));

		ddmForm.addDDMFormField(linkFieldSetDDMFormField);

		ddmForm.addDDMFormField(
			_createDDMFormField(
				"tamañoTitular", DDMFormFieldTypeConstants.RICH_TEXT));
		ddmForm.addDDMFormField(
			_createDDMFormField(
				"Titular", DDMFormFieldTypeConstants.RICH_TEXT));

		JournalTemplateScriptRewriter.Result result =
			journalTemplateScriptRewriter.rewrite(
				ddmForm, Collections.emptyMap(), null, 1,
				(ddmFormField, objectDefinitionId) -> new RepeatableGroup(
					2, "structureLinks", "/c/structures"),
				StringBundler.concat(
					"<#if Heading?? && Heading.getData()?has_content>",
					"${Heading.getData()}</#if><#if Heading.Subheading??>",
					"${Heading.Subheading.getData()}",
					"${Heading.Subheading.Url.getData()}</#if>",
					"<#list Link.getSiblings() as cur_Link>",
					"<#if cur_Link.Target??>${cur_Link.Target.getData()}",
					"</#if>${cur_Link.getData()}</#list>",
					"<#assign size = tamañoTitular.getData()>",
					"${Titular.getData()}"),
				RandomTestUtil.randomString());

		Assert.assertEquals(
			StringBundler.concat(
				"<#assign LinkFieldSetRepeatableGroupItems = ((restClient.",
				"get(\"/c/structures/\" + .vars[\"ObjectEntry_objectEntryId\"",
				"].getData() + \"/structureLinks?pageSize=-1\").items)![])",
				"?sort_by(\"id\") />\n",
				"<#if .vars[\"ObjectField_heading\"]?? && htmlUtil.escape(.",
				"vars[\"ObjectField_heading\"].getData())?has_content>",
				"${htmlUtil.escape(.vars[\"ObjectField_heading\"].getData())}",
				"</#if><#if .vars[\"ObjectField_subheading\"]??>",
				"${.vars[\"ObjectField_subheading\"].getData()}",
				"${.vars[\"ObjectField_url\"].getData()}</#if>",
				"<#list LinkFieldSetRepeatableGroupItems as cur_Link>",
				"<#if (cur_Link.target)??>${((cur_Link.target)!\"\")}</#if>",
				"${((cur_Link.link)!\"\")}</#list>",
				"<#assign size = .vars[\"ObjectField_tamaoTitular\"].getData()",
				">${.vars[\"ObjectField_titular\"].getData()}"),
			result.getScript());
		Assert.assertEquals(
			Collections.emptySet(), result.getUnsupportedReferences());
	}

	@Test
	public void testRewriteRepeatableGroups() throws Exception {
		JournalTemplateScriptRewriter journalTemplateScriptRewriter =
			new JournalTemplateScriptRewriter(new JSONFactoryImpl());

		DDMForm ddmForm = new DDMForm();

		DDMFormField cardsDDMFormField = _createDDMFormField(
			"cards", DDMFormFieldTypeConstants.FIELDSET);

		cardsDDMFormField.setRepeatable(true);

		DDMFormField bulletDDMFormField = _createDDMFormField(
			"bullet", DDMFormFieldTypeConstants.TEXT);

		bulletDDMFormField.setRepeatable(true);

		cardsDDMFormField.addNestedDDMFormField(bulletDDMFormField);

		cardsDDMFormField.addNestedDDMFormField(
			_createDDMFormField("body", DDMFormFieldTypeConstants.RICH_TEXT));
		cardsDDMFormField.addNestedDDMFormField(
			_createDDMFormField("button", DDMFormFieldTypeConstants.CHECKBOX));
		cardsDDMFormField.addNestedDDMFormField(
			_createDDMFormField("image", DDMFormFieldTypeConstants.IMAGE));
		cardsDDMFormField.addNestedDDMFormField(
			_createDDMFormField(
				"link", DDMFormFieldTypeConstants.LINK_TO_LAYOUT));

		ddmForm.addDDMFormField(cardsDDMFormField);

		DDMFormField headerFieldSetDDMFormField = _createDDMFormField(
			"headerFieldSet", DDMFormFieldTypeConstants.FIELDSET);

		headerFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("header", DDMFormFieldTypeConstants.TEXT));

		DDMFormField titleFieldSetDDMFormField = _createDDMFormField(
			"titleFieldSet", DDMFormFieldTypeConstants.FIELDSET);

		titleFieldSetDDMFormField.setRepeatable(true);

		titleFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("title", DDMFormFieldTypeConstants.TEXT));
		titleFieldSetDDMFormField.addNestedDDMFormField(
			_createDDMFormField("url", DDMFormFieldTypeConstants.TEXT));

		headerFieldSetDDMFormField.addNestedDDMFormField(
			titleFieldSetDDMFormField);

		ddmForm.addDDMFormField(headerFieldSetDDMFormField);

		DDMFormField notesDDMFormField = _createDDMFormField(
			"notes", DDMFormFieldTypeConstants.TEXT);

		notesDDMFormField.setRepeatable(true);

		ddmForm.addDDMFormField(notesDDMFormField);

		JournalTemplateScriptRewriter.Result result =
			journalTemplateScriptRewriter.rewrite(
				ddmForm, Collections.emptyMap(), null, 1,
				(ddmFormField, objectDefinitionId) -> {
					String fieldReference = ddmFormField.getFieldReference();

					if (fieldReference.equals("bullet") &&
						(objectDefinitionId == 2)) {

						return new RepeatableGroup(
							3, "cardsBullet", "/c/cardgroups");
					}

					if (fieldReference.equals("cards") &&
						(objectDefinitionId == 1)) {

						return new RepeatableGroup(
							2, "structureCards", "/c/structures");
					}

					if (fieldReference.equals("titleFieldSet") &&
						(objectDefinitionId == 1)) {

						return new RepeatableGroup(
							4, "structureTitle", "/c/structures");
					}

					return null;
				},
				StringBundler.concat(
					"<#if cards.getSiblings()?has_content>",
					"<#list cards.getSiblings() as cur_cards>",
					"${cur_cards.body.getData()}",
					"${cur_cards.button.getData()}",
					"<img alt=\"${cur_cards.image.getAttribute(\"alt\")}\" ",
					"src=\"${cur_cards.image.getData()}\" />",
					"<#list cur_cards.bullet.getSiblings() as cur_bullet>",
					"${cur_bullet.getData()}</#list>",
					"${cur_cards.link.getFriendlyUrl()}</#list></#if>",
					"<#list notes.getSiblings() as cur_notes>",
					"${cur_notes.getData()}</#list><#if header.title?? && ",
					"header.title.getData()?has_content>",
					"${header.title.getData()}${header.title.url.getData()}",
					"</#if>"),
				RandomTestUtil.randomString());

		Assert.assertEquals(
			StringBundler.concat(
				StringUtil.read(
					JournalTemplateScriptRewriter.class.getClassLoader(),
					"com/liferay/cms/migration/web/internal/migration" +
						"/template/dependencies/get_layout_friendly_url.ftl"),
				"\n<#assign cardsRepeatableGroupItems = ((restClient.get(",
				"\"/c/structures/\" + .vars[\"ObjectEntry_objectEntryId\"].",
				"getData() + \"/structureCards?nestedFields=cardsBullet&",
				"nestedFieldsDepth=1&pageSize=-1\").items)![])?sort_by(",
				"\"id\") />\n<#assign titleFieldSetRepeatableGroupItems = ",
				"((restClient.get(\"/c/structures/\" + ",
				".vars[\"ObjectEntry_objectEntryId\"].getData() + ",
				"\"/structureTitle?pageSize=-1\").items)![])?sort_by(\"id\") ",
				"/>\n<#assign titleFieldSetRepeatableGroupItem = ",
				"(titleFieldSetRepeatableGroupItems?first)!{} />\n",
				"<#if cardsRepeatableGroupItems?has_content>",
				"<#list cardsRepeatableGroupItems as cur_cards>",
				"${((cur_cards.body)!\"\")}${((cur_cards.button)!false)?c}",
				"<img alt=\"${((cur_cards.imageAlt)!\"\")}\" ",
				"src=\"${((cur_cards.image.fileURL)!\"\")}\" />",
				"<#list ((cur_cards.cardsBullet)![])?sort_by(\"id\") as ",
				"cur_bullet>${htmlUtil.escape(((cur_bullet.bullet)!\"\"))}",
				"</#list>${getLayoutFriendlyURL(((cur_cards.link)!\"\"))}",
				"</#list></#if><#list notes.getSiblings() as cur_notes>",
				"${cur_notes.getData()}</#list>",
				"<#if titleFieldSetRepeatableGroupItem?? && htmlUtil.escape(((",
				"titleFieldSetRepeatableGroupItem.fieldTitle)!\"\"))",
				"?has_content>${htmlUtil.escape(((",
				"titleFieldSetRepeatableGroupItem.fieldTitle)!\"\"))}",
				"${htmlUtil.escape(((titleFieldSetRepeatableGroupItem.url)",
				"!\"\"))}</#if>"),
			result.getScript());
		Assert.assertEquals(
			SetUtil.fromArray("notes"), result.getUnsupportedReferences());
	}

	private DDMFormField _createDDMFormField(String name, String type) {
		DDMFormField ddmFormField = new DDMFormField(name, type);

		ddmFormField.setDataType("string");
		ddmFormField.setFieldReference(name);

		return ddmFormField;
	}

}