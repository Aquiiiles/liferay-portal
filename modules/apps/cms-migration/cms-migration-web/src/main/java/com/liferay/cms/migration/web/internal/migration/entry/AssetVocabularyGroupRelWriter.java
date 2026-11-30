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

import java.util.HashSet;
import java.util.Set;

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

			if (assetCategory == null) {
				continue;
			}

			AssetVocabulary assetVocabulary =
				_assetVocabularyLocalService.fetchAssetVocabulary(
					assetCategory.getVocabularyId());

			if ((assetVocabulary == null) ||
				_availableAssetVocabularyIds.contains(
					assetVocabulary.getVocabularyId()) ||
				_assetCategoryFilter.isAvailable(
					assetVocabulary, cmsMigrationContext)) {

				continue;
			}

			if (assetVocabulary.isSystem()) {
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

			try {
				DepotEntry depotEntry = cmsMigrationContext.getDepotEntry();

				_assetVocabularyGroupRelLocalService.addAssetVocabularyGroupRel(
					depotEntry.getGroupId(), assetVocabulary.getVocabularyId(),
					depotEntry.getType());

				_availableAssetVocabularyIds.add(
					assetVocabulary.getVocabularyId());
			}
			catch (PortalException portalException) {
				_assetCategoryFilter.exclude(assetVocabulary.getVocabularyId());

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

	private final AssetCategoryFilter _assetCategoryFilter;
	private final AssetCategoryLocalService _assetCategoryLocalService;
	private final AssetVocabularyGroupRelLocalService
		_assetVocabularyGroupRelLocalService;
	private final AssetVocabularyLocalService _assetVocabularyLocalService;
	private final Set<Long> _availableAssetVocabularyIds = new HashSet<>();

}