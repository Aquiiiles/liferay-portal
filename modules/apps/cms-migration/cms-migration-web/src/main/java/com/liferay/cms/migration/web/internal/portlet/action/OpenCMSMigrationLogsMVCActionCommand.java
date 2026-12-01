/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.portlet.action;

import com.liferay.cms.migration.web.internal.background.task.CMSMigrationBackgroundTaskExecutor;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationPortletKeys;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.util.CMSMigrationUtil;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.field.attachment.AttachmentManager;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.CSVUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UniqueUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.io.Serializable;

import java.nio.charset.StandardCharsets;

import java.text.Format;
import java.text.Normalizer;

import java.util.Locale;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Samuel Lopes
 */
@Component(
	property = {
		"jakarta.portlet.name=" + CMSMigrationPortletKeys.CMS_MIGRATION,
		"mvc.command.name=/cms_migration/open_cms_migration_logs"
	},
	service = MVCActionCommand.class
)
public class OpenCMSMigrationLogsMVCActionCommand extends BaseMVCActionCommand {

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		hideDefaultSuccessMessage(actionRequest);

		ThemeDisplay themeDisplay = (ThemeDisplay)actionRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		try {
			PermissionChecker permissionChecker =
				themeDisplay.getPermissionChecker();

			if (!permissionChecker.isCompanyAdmin()) {
				throw new PrincipalException.MustBeCompanyAdmin(
					permissionChecker.getUserId());
			}

			BackgroundTask backgroundTask =
				_backgroundTaskManager.fetchBackgroundTask(
					ParamUtil.getLong(actionRequest, "backgroundTaskId"));

			if (backgroundTask == null) {
				_writeErrorJSON(
					actionRequest, actionResponse,
					"cms-migration-logs-not-available", themeDisplay);

				return;
			}

			if (!Objects.equals(
					backgroundTask.getTaskExecutorClassName(),
					CMSMigrationBackgroundTaskExecutor.class.getName()) ||
				(backgroundTask.getCompanyId() !=
					themeDisplay.getCompanyId())) {

				throw new PrincipalException();
			}

			CMSMigrationReport cmsMigrationReport = CMSMigrationReport.of(
				backgroundTask);
			DepotEntry depotEntry = CMSMigrationUtil.fetchDepotEntry(
				backgroundTask, _depotEntryLocalService);

			if (!backgroundTask.isCompleted() || (depotEntry == null) ||
				(!cmsMigrationReport.hasErrors() &&
				 !cmsMigrationReport.hasWarnings())) {

				_writeErrorJSON(
					actionRequest, actionResponse,
					"cms-migration-logs-not-available", themeDisplay);

				return;
			}

			Locale locale = _portal.getSiteDefaultLocale(
				depotEntry.getGroupId());

			ServiceContext serviceContext = ServiceContextFactory.getInstance(
				ObjectEntry.class.getName(), actionRequest);

			serviceContext.setScopeGroupId(depotEntry.getGroupId());
			serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);

			ObjectEntryFolder objectEntryFolder = _getOrAddObjectEntryFolder(
				locale, serviceContext);

			ObjectEntry objectEntry = _getOrAddObjectEntry(
				backgroundTask, cmsMigrationReport, locale, objectEntryFolder,
				serviceContext, themeDisplay);

			JSONPortletResponseUtil.writeJSON(
				actionRequest, actionResponse,
				JSONUtil.put(
					"folderURL",
					StringBundler.concat(
						themeDisplay.getPathFriendlyURLPublic(),
						GroupConstants.CMS_FRIENDLY_URL, "/e/view-folder/",
						_portal.getClassNameId(ObjectEntryFolder.class),
						StringPool.SLASH,
						objectEntry.getObjectEntryFolderId())));
		}
		catch (PrincipalException principalException) {
			if (_log.isDebugEnabled()) {
				_log.debug(principalException);
			}

			_writeErrorJSON(
				actionRequest, actionResponse,
				"you-do-not-have-permission-to-access-the-requested-resource",
				themeDisplay);
		}
		catch (Exception exception) {
			_log.error(exception);

			_writeErrorJSON(
				actionRequest, actionResponse, "an-unexpected-error-occurred",
				themeDisplay);
		}
	}

	private void _appendRow(StringBundler sb, String... values) {
		for (int i = 0; i < values.length; i++) {
			if (i > 0) {
				sb.append(StringPool.COMMA);
			}

			String value = values[i];

			if (!value.isEmpty() &&
				("\t\r+-=@".indexOf(value.charAt(0)) >= 0)) {

				value = StringPool.APOSTROPHE + value;
			}

			sb.append(CSVUtil.encode(value));
		}

		sb.append(StringPool.RETURN_NEW_LINE);
	}

	private byte[] _getCSVBytes(
		CMSMigrationReport cmsMigrationReport, Locale locale) {

		StringBundler sb = new StringBundler();

		sb.append("\uFEFF");

		_appendRow(
			sb, _language.get(locale, "type"),
			_language.get(locale, "message"));

		String error = _language.get(locale, "error");

		for (String message : cmsMigrationReport.getErrors()) {
			_appendRow(sb, error, message);
		}

		String warning = _language.get(locale, "warning");

		for (String message : cmsMigrationReport.getWarnings()) {
			_appendRow(sb, warning, message);
		}

		String csv = sb.toString();

		return csv.getBytes(StandardCharsets.UTF_8);
	}

	private String _getFileName(
		BackgroundTask backgroundTask, ThemeDisplay themeDisplay) {

		StringBundler sb = new StringBundler(5);

		sb.append("cms-migration-");

		String name = Normalizer.normalize(
			StringUtil.toLowerCase(backgroundTask.getName()),
			Normalizer.Form.NFC);

		name = name.replaceAll("[^\\p{L}\\p{M}\\p{N}]+", StringPool.DASH);
		name = name.replaceAll("^-|-$", StringPool.BLANK);

		if (Validator.isNotNull(name)) {
			sb.append(name);
			sb.append(StringPool.DASH);
		}

		Format format = FastDateFormatFactoryUtil.getSimpleDateFormat(
			"yyyy-MM-dd-HHmm", LocaleUtil.ROOT, themeDisplay.getTimeZone());

		sb.append(format.format(backgroundTask.getCreateDate()));

		sb.append(".csv");

		return sb.toString();
	}

	private ObjectEntry _getOrAddObjectEntry(
			BackgroundTask backgroundTask,
			CMSMigrationReport cmsMigrationReport, Locale locale,
			ObjectEntryFolder objectEntryFolder, ServiceContext serviceContext,
			ThemeDisplay themeDisplay)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_DOCUMENT", serviceContext.getCompanyId());

		String externalReferenceCode =
			CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX_LOG +
				backgroundTask.getBackgroundTaskId();

		ObjectEntry objectEntry = _objectEntryLocalService.fetchObjectEntry(
			externalReferenceCode, serviceContext.getScopeGroupId(),
			objectDefinition.getObjectDefinitionId());

		if (objectEntry != null) {
			if (objectEntry.isInTrash()) {
				try {
					_objectEntryLocalService.restoreObjectEntryFromTrash(
						serviceContext.getUserId(), objectEntry,
						serviceContext);

					objectEntry = _objectEntryLocalService.getObjectEntry(
						objectEntry.getObjectEntryId());
				}
				catch (PortalException portalException) {
					if (_log.isWarnEnabled()) {
						_log.warn(
							"Unable to restore the logs " +
								externalReferenceCode + " from the recycle bin",
							portalException);
					}
				}
			}

			return objectEntry;
		}

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectDefinition.getObjectDefinitionId(),
			CMSMigrationConstants.OBJECT_FIELD_NAME_FILE);

		FileEntry fileEntry = null;

		// Skip the file extension and MIME type validations because the server,
		// not the user, writes this CSV

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.
					setInitializingPortalInstanceWithSafeCloseable(true)) {

			fileEntry = _attachmentManager.getOrAddFileEntry(
				serviceContext.getCompanyId(), externalReferenceCode,
				_getCSVBytes(cmsMigrationReport, locale),
				_getFileName(backgroundTask, themeDisplay),
				serviceContext.getScopeGroupId(),
				objectField.getObjectFieldId(), serviceContext);
		}

		try {
			String languageId = LocaleUtil.toLanguageId(locale);

			return _objectEntryLocalService.addObjectEntry(
				serviceContext.getScopeGroupId(), serviceContext.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				objectEntryFolder.getObjectEntryFolderId(), languageId,
				HashMapBuilder.<String, Serializable>put(
					CMSMigrationConstants.OBJECT_FIELD_NAME_FILE,
					fileEntry.getFileEntryId()
				).put(
					CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE + "_i18n",
					HashMapBuilder.put(
						languageId, fileEntry.getFileName()
					).build()
				).put(
					"externalReferenceCode", externalReferenceCode
				).build(),
				serviceContext);
		}
		catch (Exception exception) {
			objectEntry = _objectEntryLocalService.fetchObjectEntry(
				externalReferenceCode, serviceContext.getScopeGroupId(),
				objectDefinition.getObjectDefinitionId());

			if (objectEntry != null) {
				return objectEntry;
			}

			_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());

			throw exception;
		}
	}

	private ObjectEntryFolder _getOrAddObjectEntryFolder(
			Locale locale, ServiceContext serviceContext)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				fetchObjectEntryFolderByExternalReferenceCode(
					CMSMigrationConstants.
						OBJECT_ENTRY_FOLDER_EXTERNAL_REFERENCE_CODE_LOGS,
					serviceContext.getScopeGroupId(),
					serviceContext.getCompanyId());

		if (objectEntryFolder == null) {
			ObjectEntryFolder filesObjectEntryFolder =
				_objectEntryFolderLocalService.
					getObjectEntryFolderByExternalReferenceCode(
						ObjectEntryFolderConstants.
							EXTERNAL_REFERENCE_CODE_FILES,
						serviceContext.getScopeGroupId(),
						serviceContext.getCompanyId());

			String name = _language.get(locale, "cms-migration-logs");

			if (!_isUniqueName(
					name, filesObjectEntryFolder.getObjectEntryFolderId(),
					serviceContext)) {

				name = UniqueUtil.getUniqueValue(
					"copy",
					uniqueName -> _isUniqueName(
						uniqueName,
						filesObjectEntryFolder.getObjectEntryFolderId(),
						serviceContext),
					name);
			}

			try {
				return _objectEntryFolderLocalService.addObjectEntryFolder(
					CMSMigrationConstants.
						OBJECT_ENTRY_FOLDER_EXTERNAL_REFERENCE_CODE_LOGS,
					serviceContext.getScopeGroupId(),
					serviceContext.getUserId(),
					filesObjectEntryFolder.getObjectEntryFolderId(),
					StringPool.BLANK,
					HashMapBuilder.put(
						locale, name
					).build(),
					name, serviceContext);
			}
			catch (Exception exception) {
				objectEntryFolder =
					_objectEntryFolderLocalService.
						fetchObjectEntryFolderByExternalReferenceCode(
							CMSMigrationConstants.
								OBJECT_ENTRY_FOLDER_EXTERNAL_REFERENCE_CODE_LOGS,
							serviceContext.getScopeGroupId(),
							serviceContext.getCompanyId());

				if (objectEntryFolder != null) {
					return objectEntryFolder;
				}

				throw exception;
			}
		}

		if (objectEntryFolder.getStatus() ==
				WorkflowConstants.STATUS_IN_TRASH) {

			return _objectEntryFolderLocalService.
				restoreObjectEntryFolderFromTrash(
					serviceContext.getUserId(), objectEntryFolder,
					serviceContext);
		}

		return objectEntryFolder;
	}

	private boolean _isUniqueName(
		String name, long parentObjectEntryFolderId,
		ServiceContext serviceContext) {

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.fetchObjectEntryFolder(
				serviceContext.getScopeGroupId(), serviceContext.getCompanyId(),
				parentObjectEntryFolderId, name);

		if ((objectEntryFolder == null) ||
			(objectEntryFolder.getStatus() ==
				WorkflowConstants.STATUS_IN_TRASH)) {

			return true;
		}

		return false;
	}

	private void _writeErrorJSON(
			ActionRequest actionRequest, ActionResponse actionResponse,
			String key, ThemeDisplay themeDisplay)
		throws Exception {

		JSONPortletResponseUtil.writeJSON(
			actionRequest, actionResponse,
			JSONUtil.put(
				"error", _language.get(themeDisplay.getLocale(), key)));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		OpenCMSMigrationLogsMVCActionCommand.class);

	@Reference
	private AttachmentManager _attachmentManager;

	@Reference
	private BackgroundTaskManager _backgroundTaskManager;

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	@Reference
	private DLAppLocalService _dlAppLocalService;

	@Reference
	private Language _language;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private Portal _portal;

}