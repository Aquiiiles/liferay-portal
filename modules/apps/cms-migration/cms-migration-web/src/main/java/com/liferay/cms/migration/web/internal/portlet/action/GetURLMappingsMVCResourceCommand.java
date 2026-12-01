/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.portlet.action;

import com.liferay.cms.migration.web.internal.constants.CMSMigrationPortletKeys;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationURLMappingsAttachment;
import com.liferay.cms.migration.web.internal.util.CMSMigrationUtil;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * Returns one page of the URL mappings of a migration, so that the migrations
 * list never loads all of them.
 *
 * @author Lino Alves
 */
@Component(
	property = {
		"jakarta.portlet.name=" + CMSMigrationPortletKeys.CMS_MIGRATION,
		"mvc.command.name=/cms_migration/get_url_mappings"
	},
	service = MVCResourceCommand.class
)
public class GetURLMappingsMVCResourceCommand extends BaseMVCResourceCommand {

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)resourceRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		BackgroundTask backgroundTask = CMSMigrationUtil.getBackgroundTask(
			_backgroundTaskManager,
			ParamUtil.getLong(resourceRequest, "backgroundTaskId"),
			themeDisplay);

		int page = Math.max(1, ParamUtil.getInteger(resourceRequest, "page"));
		int pageSize = Math.min(
			Math.max(1, ParamUtil.getInteger(resourceRequest, "pageSize", 20)),
			_PAGE_SIZE_MAX);

		int start = (page - 1) * pageSize;

		CMSMigrationReport cmsMigrationReport = CMSMigrationReport.of(
			backgroundTask);
		Locale locale = themeDisplay.getLocale();

		JSONPortletResponseUtil.writeJSON(
			resourceRequest, resourceResponse,
			JSONUtil.put(
				"items",
				JSONUtil.toJSONArray(
					CMSMigrationURLMappingsAttachment.
						getCMSMigrationURLMappings(
							backgroundTask, start, start + pageSize),
					cmsMigrationURLMapping -> JSONUtil.put(
						"actionRequired",
						cmsMigrationURLMapping.isActionRequired()
					).put(
						"newURL", cmsMigrationURLMapping.getNewURL()
					).put(
						"oldURL", cmsMigrationURLMapping.getOldURL()
					).put(
						"statusLabel",
						_language.get(
							locale,
							"cms-migration-url-mapping-status-" +
								cmsMigrationURLMapping.getStatus())
					).put(
						"type",
						_language.get(
							locale,
							"cms-migration-" + cmsMigrationURLMapping.getType())
					))
			).put(
				"totalCount", cmsMigrationReport.getURLMappingsCount()
			));
	}

	private static final int _PAGE_SIZE_MAX = 100;

	@Reference
	private BackgroundTaskManager _backgroundTaskManager;

	@Reference
	private Language _language;

}