/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.portlet.action;

import com.liferay.cms.migration.web.internal.background.task.CMSMigrationBackgroundTaskExecutor;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationPortletKeys;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationURLMapping;
import com.liferay.petra.string.CharPool;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.servlet.ContentDispositionUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.CSVUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;

import java.nio.charset.StandardCharsets;

import java.util.Locale;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * Exports, as a CSV file, the map from the URL of every classic content item
 * that a migration replaced to the URL of its migrated entry.
 *
 * @author Lino Alves
 */
@Component(
	property = {
		"jakarta.portlet.name=" + CMSMigrationPortletKeys.CMS_MIGRATION,
		"mvc.command.name=/cms_migration/export_url_mappings"
	},
	service = MVCResourceCommand.class
)
public class ExportURLMappingsMVCResourceCommand
	extends BaseMVCResourceCommand {

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)resourceRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		PermissionChecker permissionChecker =
			themeDisplay.getPermissionChecker();

		if (!permissionChecker.isCompanyAdmin()) {
			throw new PrincipalException.MustBeCompanyAdmin(
				permissionChecker.getUserId());
		}

		BackgroundTask backgroundTask =
			_backgroundTaskManager.getBackgroundTask(
				ParamUtil.getLong(resourceRequest, "backgroundTaskId"));

		if (!Objects.equals(
				backgroundTask.getTaskExecutorClassName(),
				CMSMigrationBackgroundTaskExecutor.class.getName()) ||
			(backgroundTask.getCompanyId() != themeDisplay.getCompanyId())) {

			throw new PrincipalException();
		}

		Locale locale = themeDisplay.getLocale();

		CMSMigrationReport cmsMigrationReport = CMSMigrationReport.of(
			backgroundTask);

		resourceResponse.setContentType(ContentTypes.TEXT_CSV_UTF8);
		resourceResponse.setProperty(
			HttpHeaders.CACHE_CONTROL, HttpHeaders.CACHE_CONTROL_PRIVATE_VALUE);
		resourceResponse.setProperty(
			HttpHeaders.CONTENT_DISPOSITION,
			ContentDispositionUtil.getContentDispositionHeaderValue(
				HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT,
				"url-mappings-" + backgroundTask.getBackgroundTaskId() +
					".csv"));

		try (Writer writer = new BufferedWriter(
				new OutputStreamWriter(
					resourceResponse.getPortletOutputStream(),
					StandardCharsets.UTF_8))) {

			_writeRow(
				writer, _language.get(locale, "type"),
				_language.get(locale, "cms-migration-old-url"),
				_language.get(locale, "cms-migration-new-url"),
				_language.get(locale, "status"));

			for (CMSMigrationURLMapping cmsMigrationURLMapping :
					cmsMigrationReport.getCMSMigrationURLMappings()) {

				_writeRow(
					writer,
					_language.get(
						locale,
						"cms-migration-" + cmsMigrationURLMapping.getType()),
					cmsMigrationURLMapping.getOldURL(),
					cmsMigrationURLMapping.getNewURL(),
					_language.get(
						locale,
						"cms-migration-url-mapping-status-" +
							cmsMigrationURLMapping.getStatus()));
			}
		}
	}

	private void _writeRow(Writer writer, String... values) throws IOException {
		for (int i = 0; i < values.length; i++) {
			if (i > 0) {
				writer.write(CharPool.COMMA);
			}

			writer.write(CSVUtil.encode(values[i]));
		}

		writer.write(CharPool.NEW_LINE);
	}

	@Reference
	private BackgroundTaskManager _backgroundTaskManager;

	@Reference
	private Language _language;

}