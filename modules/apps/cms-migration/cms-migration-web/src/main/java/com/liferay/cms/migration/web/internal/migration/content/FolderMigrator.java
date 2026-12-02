/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.content;

import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.service.JournalFolderLocalService;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;

/**
 * Recreates the Web Content and Documents and Media folder trees as object
 * entry folders under the space's Contents and Files root folders.
 *
 * @author Lino Alves
 */
public class FolderMigrator {

	public FolderMigrator(
		DLFolderLocalService dlFolderLocalService,
		JournalFolderLocalService journalFolderLocalService,
		ObjectEntryFolderLocalService objectEntryFolderLocalService) {

		_dlFolderLocalService = dlFolderLocalService;
		_journalFolderLocalService = journalFolderLocalService;
		_objectEntryFolderLocalService = objectEntryFolderLocalService;
	}

	public void migrateDLFolders(CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder = _getRootObjectEntryFolder(
			cmsMigrationContext,
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES);

		cmsMigrationContext.addFolderId(
			DLFolder.class.getName(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			objectEntryFolder.getObjectEntryFolderId());

		_forEachDLFolder(
			cmsMigrationContext, DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			dlFolder -> {
				ObjectEntryFolder dlObjectEntryFolder =
					_getOrAddObjectEntryFolder(
						cmsMigrationContext, dlFolder.getDescription(),
						_getExternalReferenceCode(dlFolder),
						dlFolder.getFolderId(), dlFolder.getName(),
						cmsMigrationContext.getObjectEntryFolderId(
							DLFolder.class.getName(),
							dlFolder.getParentFolderId()));

				cmsMigrationContext.addFolderId(
					DLFolder.class.getName(), dlFolder.getFolderId(),
					dlObjectEntryFolder.getObjectEntryFolderId());
			});
	}

	public void migrateJournalFolders(CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder = _getRootObjectEntryFolder(
			cmsMigrationContext,
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS);

		cmsMigrationContext.addFolderId(
			JournalFolder.class.getName(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			objectEntryFolder.getObjectEntryFolderId());

		_forEachJournalFolder(
			cmsMigrationContext,
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			journalFolder -> {
				ObjectEntryFolder journalObjectEntryFolder =
					_getOrAddObjectEntryFolder(
						cmsMigrationContext, journalFolder.getDescription(),
						_getExternalReferenceCode(journalFolder),
						journalFolder.getFolderId(), journalFolder.getName(),
						cmsMigrationContext.getObjectEntryFolderId(
							JournalFolder.class.getName(),
							journalFolder.getParentFolderId()));

				cmsMigrationContext.addFolderId(
					JournalFolder.class.getName(), journalFolder.getFolderId(),
					journalObjectEntryFolder.getObjectEntryFolderId());
			});
	}

	public void planDLFolders(CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		_forEachDLFolder(
			cmsMigrationContext, DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			dlFolder -> _planObjectEntryFolder(
				cmsMigrationContext, _getExternalReferenceCode(dlFolder),
				dlFolder.getFolderId(), dlFolder.getName()));
	}

	public void planJournalFolders(CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		_forEachJournalFolder(
			cmsMigrationContext,
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			journalFolder -> _planObjectEntryFolder(
				cmsMigrationContext, _getExternalReferenceCode(journalFolder),
				journalFolder.getFolderId(), journalFolder.getName()));
	}

	public void registerDLRootFolder(CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder = _getRootObjectEntryFolder(
			cmsMigrationContext,
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES);

		cmsMigrationContext.addFolderId(
			DLFolder.class.getName(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			objectEntryFolder.getObjectEntryFolderId());
	}

	private void _forEachDLFolder(
			CMSMigrationContext cmsMigrationContext, long parentFolderId,
			UnsafeConsumer<DLFolder, PortalException> unsafeConsumer)
		throws PortalException {

		for (DLFolder dlFolder :
				_dlFolderLocalService.getFolders(
					cmsMigrationContext.getSourceGroupId(), parentFolderId,
					false)) {

			if (dlFolder.isHidden()) {
				continue;
			}

			unsafeConsumer.accept(dlFolder);

			_forEachDLFolder(
				cmsMigrationContext, dlFolder.getFolderId(), unsafeConsumer);
		}
	}

	private void _forEachJournalFolder(
			CMSMigrationContext cmsMigrationContext, long parentFolderId,
			UnsafeConsumer<JournalFolder, PortalException> unsafeConsumer)
		throws PortalException {

		for (JournalFolder journalFolder :
				_journalFolderLocalService.getFolders(
					cmsMigrationContext.getSourceGroupId(), parentFolderId)) {

			unsafeConsumer.accept(journalFolder);

			_forEachJournalFolder(
				cmsMigrationContext, journalFolder.getFolderId(),
				unsafeConsumer);
		}
	}

	private String _getExternalReferenceCode(DLFolder dlFolder) {
		return CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX_DL_FOLDER +
			dlFolder.getFolderId();
	}

	private String _getExternalReferenceCode(JournalFolder journalFolder) {
		return CMSMigrationConstants.
			EXTERNAL_REFERENCE_CODE_PREFIX_JOURNAL_FOLDER +
				journalFolder.getFolderId();
	}

	private ObjectEntryFolder _getOrAddObjectEntryFolder(
			CMSMigrationContext cmsMigrationContext, String description,
			String externalReferenceCode, long folderId, String name,
			long parentObjectEntryFolderId)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				fetchObjectEntryFolderByExternalReferenceCode(
					externalReferenceCode,
					cmsMigrationContext.getDepotGroupId(),
					cmsMigrationContext.getCompanyId());

		if (objectEntryFolder != null) {
			return objectEntryFolder;
		}

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			CMSMigrationConstants.PHASE_FOLDERS
		);

		return _objectEntryFolderLocalService.addObjectEntryFolder(
			externalReferenceCode, cmsMigrationContext.getDepotGroupId(),
			cmsMigrationContext.getUserId(), parentObjectEntryFolderId,
			description,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), name
			).build(),
			_truncateName(cmsMigrationContext, folderId, name),
			cmsMigrationContext.getServiceContext());
	}

	private ObjectEntryFolder _getRootObjectEntryFolder(
			CMSMigrationContext cmsMigrationContext,
			String externalReferenceCode)
		throws PortalException {

		return _objectEntryFolderLocalService.
			getObjectEntryFolderByExternalReferenceCode(
				externalReferenceCode, cmsMigrationContext.getDepotGroupId(),
				cmsMigrationContext.getCompanyId());
	}

	private void _planObjectEntryFolder(
		CMSMigrationContext cmsMigrationContext, String externalReferenceCode,
		long folderId, String name) {

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				fetchObjectEntryFolderByExternalReferenceCode(
					externalReferenceCode,
					cmsMigrationContext.getDepotGroupId(),
					cmsMigrationContext.getCompanyId());

		if (objectEntryFolder == null) {
			_truncateName(cmsMigrationContext, folderId, name);
		}
	}

	private String _truncateName(
		CMSMigrationContext cmsMigrationContext, long folderId, String name) {

		int maxLength = ModelHintsUtil.getMaxLength(
			ObjectEntryFolder.class.getName(), "name");

		if (name.length() <= maxLength) {
			return name;
		}

		cmsMigrationContext.getCMSMigrationReport(
		).addWarning(
			"Truncated the name of the folder " + name
		);

		String suffix = StringPool.DASH + folderId;

		return name.substring(0, maxLength - suffix.length()) + suffix;
	}

	private final DLFolderLocalService _dlFolderLocalService;
	private final JournalFolderLocalService _journalFolderLocalService;
	private final ObjectEntryFolderLocalService _objectEntryFolderLocalService;

}