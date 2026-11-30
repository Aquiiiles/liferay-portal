/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.entry;

import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyGroupRel;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyGroupRelLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.util.SiteConnectedGroupGroupProviderUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.util.ArrayUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Aquiles Duarte
 */
public class AssetCategoryFilter {

	public AssetCategoryFilter(
		AssetCategoryLocalService assetCategoryLocalService,
		AssetVocabularyGroupRelLocalService assetVocabularyGroupRelLocalService,
		AssetVocabularyLocalService assetVocabularyLocalService) {

		_assetCategoryLocalService = assetCategoryLocalService;
		_assetVocabularyGroupRelLocalService =
			assetVocabularyGroupRelLocalService;
		_assetVocabularyLocalService = assetVocabularyLocalService;
	}

	public void exclude(long assetVocabularyId) {
		_keptAssetVocabularies.put(assetVocabularyId, false);
	}

	public long[] filter(
		long[] assetCategoryIds, CMSMigrationContext cmsMigrationContext) {

		return ArrayUtil.filter(
			assetCategoryIds,
			assetCategoryId -> {
				AssetCategory assetCategory =
					_assetCategoryLocalService.fetchAssetCategory(
						assetCategoryId);

				if (assetCategory == null) {
					return false;
				}

				return _keptAssetVocabularies.computeIfAbsent(
					assetCategory.getVocabularyId(),
					assetVocabularyId -> _isKept(
						assetVocabularyId, cmsMigrationContext));
			});
	}

	public boolean isAvailable(
		AssetVocabulary assetVocabulary,
		CMSMigrationContext cmsMigrationContext) {

		return _assetVocabularyAvailabilities.computeIfAbsent(
			assetVocabulary.getVocabularyId(),
			assetVocabularyId -> _isAvailable(
				assetVocabulary, cmsMigrationContext));
	}

	private boolean _isAvailable(
		AssetVocabulary assetVocabulary,
		CMSMigrationContext cmsMigrationContext) {

		try {
			DepotEntry depotEntry = cmsMigrationContext.getDepotEntry();

			List<AssetVocabularyGroupRel> assetVocabularyGroupRels =
				_assetVocabularyGroupRelLocalService.
					getAssetVocabularyGroupRelsByVocabularyIdAndDepotEntryType(
						assetVocabulary.getVocabularyId(),
						depotEntry.getType());

			for (AssetVocabularyGroupRel assetVocabularyGroupRel :
					assetVocabularyGroupRels) {

				if ((assetVocabularyGroupRel.getGroupId() ==
						GroupConstants.ANY_PARENT_GROUP_ID) ||
					(assetVocabularyGroupRel.getGroupId() ==
						depotEntry.getGroupId())) {

					return true;
				}
			}

			if (!assetVocabularyGroupRels.isEmpty()) {
				return false;
			}

			return ArrayUtil.contains(
				SiteConnectedGroupGroupProviderUtil.
					getCurrentAndAncestorSiteAndDepotGroupIds(
						depotEntry.getGroupId()),
				assetVocabulary.getGroupId());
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

	private boolean _isKept(
		long assetVocabularyId, CMSMigrationContext cmsMigrationContext) {

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.fetchAssetVocabulary(
				assetVocabularyId);

		if (assetVocabulary == null) {
			return false;
		}

		if (!assetVocabulary.isSystem()) {
			return true;
		}

		return isAvailable(assetVocabulary, cmsMigrationContext);
	}

	private final AssetCategoryLocalService _assetCategoryLocalService;
	private final Map<Long, Boolean> _assetVocabularyAvailabilities =
		new HashMap<>();
	private final AssetVocabularyGroupRelLocalService
		_assetVocabularyGroupRelLocalService;
	private final AssetVocabularyLocalService _assetVocabularyLocalService;
	private final Map<Long, Boolean> _keptAssetVocabularies = new HashMap<>();

}