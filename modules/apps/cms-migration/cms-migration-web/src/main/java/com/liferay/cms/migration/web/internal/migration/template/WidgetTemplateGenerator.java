/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.template;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.dynamic.data.mapping.constants.DDMTemplateConstants;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.template.TemplateConstants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portlet.display.template.PortletDisplayTemplate;

/**
 * @author Albert Gomes Cabral
 */
public class WidgetTemplateGenerator {

	public WidgetTemplateGenerator(
		DDMTemplateLocalService ddmTemplateLocalService, Portal portal) {

		_ddmTemplateLocalService = ddmTemplateLocalService;
		_portal = portal;
	}

	public String getBlogsWidgetTemplateKey(
			CMSMigrationContext cmsMigrationContext)
		throws Exception {

		return _getWidgetTemplateKey(
			cmsMigrationContext, "BLOGS", "Blogs (CMS Migration)",
			"dependencies/blogs_entries.ftl", "CMS-MIGRATION-BLOGS");
	}

	public String getContentDisplayWidgetTemplateKey(
			CMSMigrationContext cmsMigrationContext)
		throws Exception {

		return _getWidgetTemplateKey(
			cmsMigrationContext, "CONTENT_DISPLAY",
			"Content Display (CMS Migration)",
			"dependencies/content_display.ftl",
			"CMS-MIGRATION-CONTENT-DISPLAY");
	}

	private String _getWidgetTemplateKey(
			CMSMigrationContext cmsMigrationContext,
			String externalReferenceCodeSuffix, String name,
			String resourceName, String templateKey)
		throws Exception {

		long classNameId = _portal.getClassNameId(AssetEntry.class);

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.fetchTemplate(
			cmsMigrationContext.getSourceGroupId(), classNameId, templateKey);

		if (ddmTemplate != null) {
			return ddmTemplate.getTemplateKey();
		}

		ddmTemplate = _ddmTemplateLocalService.addTemplate(
			CMSMigrationConstants.
				EXTERNAL_REFERENCE_CODE_PREFIX_WIDGET_TEMPLATE +
					externalReferenceCodeSuffix,
			cmsMigrationContext.getUserId(),
			cmsMigrationContext.getSourceGroupId(), classNameId, 0,
			_portal.getClassNameId(PortletDisplayTemplate.class), templateKey,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), name
			).build(),
			null, DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
			TemplateConstants.LANG_TYPE_FTL,
			StringUtil.read(WidgetTemplateGenerator.class, resourceName), true,
			false, StringPool.BLANK, null,
			cmsMigrationContext.getServiceContext());

		return ddmTemplate.getTemplateKey();
	}

	private final DDMTemplateLocalService _ddmTemplateLocalService;
	private final Portal _portal;

}