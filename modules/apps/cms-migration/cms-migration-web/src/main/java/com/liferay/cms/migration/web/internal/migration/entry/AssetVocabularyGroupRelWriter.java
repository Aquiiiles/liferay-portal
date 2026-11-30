/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.entry;

import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyGroupRelLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.depot.model.DepotEntry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Aquiles Duarte
 */
public class AssetVocabularyGroupRelWriter {

	public AssetVocabularyGroupRelWriter(
		AssetCategoryFilter assetCategoryFilter,
		AssetCategoryLocalService assetCategoryLocalService,
		AssetVocabularyGroupRelLocalService assetVocabularyGroupRelLocalService,
		AssetVocabularyLocalService assetVocabularyLocalService) {

		_assetCategoryFilter = assetCategoryFilter;
		_assetCategoryLocalService = assetCategoryLocalService;
		_assetVocabularyGroupRelLocalService =
			assetVocabularyGroupRelLocalService;
		_assetVocabularyLocalService = assetVocabularyLocalService;
	}

	public void write(
		long[] assetCategoryIds, CMSMigrationContext cmsMigrationContext,
		String externalReferenceCode) {

		for (long assetCategoryId : assetCategoryIds) {
			AssetCategory assetCategory =
				_assetCategoryLocalService.fetchAssetCategory(assetCategoryId);

			if ((assetCategory == null) ||
				_assetVocabularyAvailabilities.computeIfAbsent(
					assetCategory.getVocabularyId(),
					assetVocabularyId -> _isAvailable(
						assetVocabularyId, cmsMigrationContext))) {

				continue;
			}

			AssetVocabulary assetVocabulary =
				_assetVocabularyLocalService.fetchAssetVocabulary(
					assetCategory.getVocabularyId());

			if ((assetVocabulary == null) || assetVocabulary.isSystem()) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Skipped the category ", assetCategory.getName(),
						" of the entry ", externalReferenceCode,
						" because its vocabulary is not available in the ",
						"space")
				);

				continue;
			}

			DepotEntry depotEntry = cmsMigrationContext.getDepotEntry();

			try {
				_assetVocabularyGroupRelLocalService.addAssetVocabularyGroupRel(
					depotEntry.getGroupId(), assetVocabulary.getVocabularyId(),
					depotEntry.getType());

				_assetVocabularyAvailabilities.put(
					assetVocabulary.getVocabularyId(), true);
			}
			catch (PortalException portalException) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Unable to make the vocabulary ",
						assetVocabulary.getName(), " available in the space: ",
						portalException.getMessage())
				);
			}
		}
	}

	private boolean _isAvailable(
		long assetVocabularyId, CMSMigrationContext cmsMigrationContext) {

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.fetchAssetVocabulary(
				assetVocabularyId);

		if (assetVocabulary == null) {
			return false;
		}

		try {
			return _assetCategoryFilter.isAvailable(
				assetVocabulary, cmsMigrationContext.getDepotEntry());
		}
		catch (PortalException portalException) {
			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					"Unable to check whether the vocabulary ",
					assetVocabulary.getName(), " is available in the space: ",
					portalException.getMessage())
			);

			return false;
		}
	}

	private final AssetCategoryFilter _assetCategoryFilter;
	private final AssetCategoryLocalService _assetCategoryLocalService;
	private final Map<Long, Boolean> _assetVocabularyAvailabilities =
		new HashMap<>();
	private final AssetVocabularyGroupRelLocalService
		_assetVocabularyGroupRelLocalService;
	private final AssetVocabularyLocalService _assetVocabularyLocalService;

}