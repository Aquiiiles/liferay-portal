/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.template;

import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.dynamic.data.mapping.constants.DDMTemplateConstants;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.template.TemplateConstants;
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
		ObjectFieldLocalService objectFieldLocalService, Portal portal,
		TemplateEntryLocalService templateEntryLocalService) {

		_ddmTemplateLocalService = ddmTemplateLocalService;
		_objectFieldLocalService = objectFieldLocalService;
		_portal = portal;
		_templateEntryLocalService = templateEntryLocalService;
	}

	public long getBlogsTemplateEntryId(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		return getTemplateEntryId(
			cmsMigrationContext, objectDefinition, "blogs_entry");
	}

	public long getTemplateEntryId(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition, String style)
		throws PortalException {

		String externalReferenceCode = StringBundler.concat(
			CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX,
			"INFORMATION_TEMPLATE_", StringUtil.toUpperCase(style),
			StringPool.UNDERLINE, objectDefinition.getObjectDefinitionId());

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
				LocaleUtil.getSiteDefault(),
				StringBundler.concat(
					objectDefinition.getShortName(), StringPool.SPACE,
					StringUtil.replace(
						style, CharPool.UNDERLINE, CharPool.SPACE),
					" (CMS Migration)")
			).build(),
			null, DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
			TemplateConstants.LANG_TYPE_FTL,
			StringUtil.replace(
				StringUtil.read(
					InformationTemplateGenerator.class,
					"dependencies/" + style + ".ftl"),
				new String[] {
					"[$COVER_IMAGE_FIELD_ID$]", "[$FILE_FIELD_ID$]",
					"[$SMALL_IMAGE_FIELD_ID$]"
				},
				new String[] {
					_getFieldId(
						objectDefinition,
						CMSMigrationConstants.OBJECT_FIELD_NAME_COVER_IMAGE),
					_getFieldId(
						objectDefinition,
						CMSMigrationConstants.OBJECT_FIELD_NAME_FILE),
					_getFieldId(
						objectDefinition,
						CMSMigrationConstants.OBJECT_FIELD_NAME_SMALL_IMAGE)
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
		ObjectDefinition objectDefinition, String objectFieldName) {

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getObjectDefinitionId(), objectFieldName);

		if (objectField == null) {
			return StringPool.BLANK;
		}

		return StringBundler.concat(
			"ObjectField_", objectField.getObjectFieldId(), "#fileURL");
	}

	private final DDMTemplateLocalService _ddmTemplateLocalService;
	private final ObjectFieldLocalService _objectFieldLocalService;
	private final Portal _portal;
	private final TemplateEntryLocalService _templateEntryLocalService;

}