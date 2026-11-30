/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.template;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.reference.InfoItemReferenceMapper;
import com.liferay.dynamic.data.mapping.constants.DDMTemplateConstants;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.template.TemplateConstants;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.template.model.TemplateEntry;
import com.liferay.template.service.TemplateEntryLocalService;

/**
 * @author Albert Gomes Cabral
 */
public class InformationTemplateGenerator {

	public InformationTemplateGenerator(
		DDMTemplateLocalService ddmTemplateLocalService,
		InfoItemReferenceMapper infoItemReferenceMapper, Portal portal,
		TemplateEntryLocalService templateEntryLocalService) {

		_ddmTemplateLocalService = ddmTemplateLocalService;
		_infoItemReferenceMapper = infoItemReferenceMapper;
		_portal = portal;
		_templateEntryLocalService = templateEntryLocalService;
	}

	public long getBlogsTemplateEntryId(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws Exception {

		String externalReferenceCode =
			CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX +
				"INFORMATION_TEMPLATE_BLOGS";

		TemplateEntry templateEntry =
			_templateEntryLocalService.
				fetchTemplateEntryByExternalReferenceCode(
					externalReferenceCode,
					cmsMigrationContext.getSourceGroupId());

		if (templateEntry != null) {
			return templateEntry.getTemplateEntryId();
		}

		long classNameId = _portal.getClassNameId(TemplateEntry.class);

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.addTemplate(
			externalReferenceCode, cmsMigrationContext.getUserId(),
			cmsMigrationContext.getSourceGroupId(), classNameId, 0, classNameId,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), "Blogs (CMS Migration)"
			).build(),
			null, DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
			TemplateConstants.LANG_TYPE_FTL,
			StringUtil.replace(
				StringUtil.read(
					InformationTemplateGenerator.class,
					"dependencies/blogs_entry.ftl"),
				new String[] {
					"[$COVER_IMAGE_FIELD_ID$]", "[$SMALL_IMAGE_FIELD_ID$]"
				},
				new String[] {
					_getFieldId(
						cmsMigrationContext, "coverImage", objectDefinition),
					_getFieldId(
						cmsMigrationContext, "smallImage", objectDefinition)
				}),
			cmsMigrationContext.getServiceContext());

		templateEntry = _templateEntryLocalService.addTemplateEntry(
			externalReferenceCode, cmsMigrationContext.getUserId(),
			cmsMigrationContext.getSourceGroupId(), ddmTemplate.getTemplateId(),
			objectDefinition.getClassName(), StringPool.BLANK,
			cmsMigrationContext.getServiceContext());

		return templateEntry.getTemplateEntryId();
	}

	private String _getFieldId(
		CMSMigrationContext cmsMigrationContext, String fieldId,
		ObjectDefinition objectDefinition) {

		return GetterUtil.getString(
			_infoItemReferenceMapper.getFieldId(
				cmsMigrationContext, BlogsEntry.class.getName(), null,
				objectDefinition, fieldId, false));
	}

	private final DDMTemplateLocalService _ddmTemplateLocalService;
	private final InfoItemReferenceMapper _infoItemReferenceMapper;
	private final Portal _portal;
	private final TemplateEntryLocalService _templateEntryLocalService;

}