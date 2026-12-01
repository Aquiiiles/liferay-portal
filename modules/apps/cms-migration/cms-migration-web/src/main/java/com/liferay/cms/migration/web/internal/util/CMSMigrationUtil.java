/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.util;

import com.liferay.cms.migration.web.internal.background.task.CMSMigrationBackgroundTaskExecutor;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskStatus;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskStatusRegistryUtil;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.portlet.url.builder.ResourceURLBuilder;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.Serializable;

import java.text.Format;

import java.util.Map;
import java.util.Objects;

/**
 * @author Albert Gomes Cabral
 */
public class CMSMigrationUtil {

	public static DepotEntry fetchDepotEntry(
		BackgroundTask backgroundTask,
		DepotEntryLocalService depotEntryLocalService) {

		Map<String, Serializable> taskContextMap =
			backgroundTask.getTaskContextMap();

		if (taskContextMap == null) {
			return null;
		}

		return depotEntryLocalService.fetchDepotEntry(
			MapUtil.getLong(taskContextMap, "depotEntryId"));
	}

	/**
	 * Returns the background task of a CMS migration in the company of the
	 * user, who must be a company administrator.
	 */
	public static BackgroundTask getBackgroundTask(
			BackgroundTaskManager backgroundTaskManager, long backgroundTaskId,
			ThemeDisplay themeDisplay)
		throws PortalException {

		PermissionChecker permissionChecker =
			themeDisplay.getPermissionChecker();

		if (!permissionChecker.isCompanyAdmin()) {
			throw new PrincipalException.MustBeCompanyAdmin(
				permissionChecker.getUserId());
		}

		BackgroundTask backgroundTask = backgroundTaskManager.getBackgroundTask(
			backgroundTaskId);

		if (!Objects.equals(
				backgroundTask.getTaskExecutorClassName(),
				CMSMigrationBackgroundTaskExecutor.class.getName()) ||
			(backgroundTask.getCompanyId() != themeDisplay.getCompanyId())) {

			throw new PrincipalException();
		}

		return backgroundTask;
	}

	public static JSONArray getMigrationsJSONArray(
			BackgroundTaskManager backgroundTaskManager,
			DepotEntryLocalService depotEntryLocalService,
			LiferayPortletResponse liferayPortletResponse, String redirect,
			ThemeDisplay themeDisplay)
		throws Exception {

		return JSONUtil.toJSONArray(
			ListUtil.sort(
				backgroundTaskManager.getBackgroundTasks(
					themeDisplay.getCompanyGroupId(),
					CMSMigrationBackgroundTaskExecutor.class.getName()),
				(backgroundTask1, backgroundTask2) -> Long.compare(
					backgroundTask2.getBackgroundTaskId(),
					backgroundTask1.getBackgroundTaskId())),
			backgroundTask -> _toJSONObject(
				backgroundTask, depotEntryLocalService, liferayPortletResponse,
				redirect, themeDisplay));
	}

	private static int _getProgress(BackgroundTask backgroundTask) {
		BackgroundTaskStatus backgroundTaskStatus =
			BackgroundTaskStatusRegistryUtil.getBackgroundTaskStatus(
				backgroundTask.getBackgroundTaskId());

		if (backgroundTaskStatus == null) {
			return 0;
		}

		long total = GetterUtil.getLong(
			backgroundTaskStatus.getAttribute("total"));

		if (total == 0) {
			return 0;
		}

		long counter = GetterUtil.getLong(
			backgroundTaskStatus.getAttribute("counter"));

		return (int)Math.min(100, Math.round((double)counter / total * 100));
	}

	private static String _getStatusDisplayType(int status) {
		if (status == BackgroundTaskConstants.STATUS_CANCELLED) {
			return "secondary";
		}
		else if (status ==
					BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS) {

			return "warning";
		}
		else if (status == BackgroundTaskConstants.STATUS_FAILED) {
			return "danger";
		}
		else if ((status == BackgroundTaskConstants.STATUS_IN_PROGRESS) ||
				 (status == BackgroundTaskConstants.STATUS_NEW) ||
				 (status == BackgroundTaskConstants.STATUS_QUEUED)) {

			return "info";
		}
		else if (status == BackgroundTaskConstants.STATUS_SUCCESSFUL) {
			return "success";
		}

		return "secondary";
	}

	private static JSONObject _getStatusJSONObject(
			BackgroundTask backgroundTask)
		throws Exception {

		BackgroundTaskStatus backgroundTaskStatus =
			BackgroundTaskStatusRegistryUtil.getBackgroundTaskStatus(
				backgroundTask.getBackgroundTaskId());

		if (backgroundTaskStatus == null) {
			return JSONFactoryUtil.createJSONObject();
		}

		return JSONFactoryUtil.createJSONObject(
			backgroundTaskStatus.getAttributes());
	}

	private static String _getTargetSpaceName(
			DepotEntry depotEntry, ThemeDisplay themeDisplay)
		throws Exception {

		if (depotEntry == null) {
			return null;
		}

		Group group = depotEntry.getGroup();

		return group.getDescriptiveName(themeDisplay.getLocale());
	}

	private static JSONObject _toJSONObject(
			BackgroundTask backgroundTask,
			DepotEntryLocalService depotEntryLocalService,
			LiferayPortletResponse liferayPortletResponse, String redirect,
			ThemeDisplay themeDisplay)
		throws Exception {

		CMSMigrationReport cmsMigrationReport = CMSMigrationReport.of(
			backgroundTask);

		Map<String, Long> counts = cmsMigrationReport.getCounts();

		Format dateTimeFormat = FastDateFormatFactoryUtil.getDateTime(
			themeDisplay.getLocale(), themeDisplay.getTimeZone());

		DepotEntry depotEntry = fetchDepotEntry(
			backgroundTask, depotEntryLocalService);

		JSONObject jsonObject = JSONUtil.put(
			"backgroundTaskId", backgroundTask.getBackgroundTaskId()
		).put(
			"completed", backgroundTask.isCompleted()
		).put(
			"counts",
			JSONUtil.toJSONArray(
				counts.entrySet(),
				entry -> JSONUtil.put(
					"label",
					LanguageUtil.get(
						themeDisplay.getLocale(),
						"cms-migration-" + entry.getKey())
				).put(
					"value", entry.getValue()
				))
		).put(
			"createDate", dateTimeFormat.format(backgroundTask.getCreateDate())
		).put(
			"errors",
			JSONFactoryUtil.createJSONArray(cmsMigrationReport.getErrors())
		).put(
			"inProgress", backgroundTask.isInProgress()
		).put(
			"name", backgroundTask.getName()
		).put(
			"progress", _getProgress(backgroundTask)
		).put(
			"statusDisplayType",
			_getStatusDisplayType(backgroundTask.getStatus())
		).put(
			"statusLabel",
			LanguageUtil.get(
				themeDisplay.getLocale(), backgroundTask.getStatusLabel())
		).put(
			"successful",
			backgroundTask.getStatus() ==
				BackgroundTaskConstants.STATUS_SUCCESSFUL
		).put(
			"targetSpaceName", _getTargetSpaceName(depotEntry, themeDisplay)
		).put(
			"warnings",
			JSONFactoryUtil.createJSONArray(cmsMigrationReport.getWarnings())
		);

		if (backgroundTask.isCompleted()) {
			jsonObject.put(
				"deleteURL",
				PortletURLBuilder.createActionURL(
					liferayPortletResponse
				).setActionName(
					"/cms_migration/delete_cms_migration"
				).setRedirect(
					redirect
				).setParameter(
					"backgroundTaskId", backgroundTask.getBackgroundTaskId()
				).buildString());

			if ((depotEntry != null) &&
				(cmsMigrationReport.hasErrors() ||
				 cmsMigrationReport.hasWarnings())) {

				jsonObject.put(
					"openLogsURL",
					PortletURLBuilder.createActionURL(
						liferayPortletResponse
					).setActionName(
						"/cms_migration/open_cms_migration_logs"
					).setParameter(
						"backgroundTaskId", backgroundTask.getBackgroundTaskId()
					).buildString());
			}
		}

		if (cmsMigrationReport.getURLMappingsCount() > 0) {
			jsonObject.put(
				"urlMappings",
				JSONUtil.put(
					"actionRequiredCount",
					cmsMigrationReport.getURLMappingsActionRequiredCount()
				).put(
					"count", cmsMigrationReport.getURLMappingsCount()
				).put(
					"exportURL",
					ResourceURLBuilder.createResourceURL(
						liferayPortletResponse
					).setParameter(
						"backgroundTaskId", backgroundTask.getBackgroundTaskId()
					).setResourceID(
						"/cms_migration/export_url_mappings"
					).buildString()
				).put(
					"itemsURL",
					ResourceURLBuilder.createResourceURL(
						liferayPortletResponse
					).setParameter(
						"backgroundTaskId", backgroundTask.getBackgroundTaskId()
					).setResourceID(
						"/cms_migration/get_url_mappings"
					).buildString()
				));
		}

		if (backgroundTask.isInProgress()) {
			JSONObject statusJSONObject = _getStatusJSONObject(backgroundTask);

			jsonObject.put(
				"itemTitle", statusJSONObject.getString("itemTitle"));

			String phase = statusJSONObject.getString("phase");

			if (Validator.isNotNull(phase)) {
				jsonObject.put(
					"phaseLabel",
					LanguageUtil.get(
						themeDisplay.getLocale(), "cms-migration-" + phase));
			}
		}

		return jsonObject;
	}

}