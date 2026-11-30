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
import com.liferay.depot.constants.DepotConstants;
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
public class AssetCategoryMigrator {

	public AssetCategoryMigrator(
		AssetCategoryLocalService assetCategoryLocalService,
		AssetVocabularyGroupRelLocalService assetVocabularyGroupRelLocalService,
		AssetVocabularyLocalService assetVocabularyLocalService) {

		_assetCategoryLocalService = assetCategoryLocalService;
		_assetVocabularyGroupRelLocalService =
			assetVocabularyGroupRelLocalService;
		_assetVocabularyLocalService = assetVocabularyLocalService;
	}

	public long[] migrate(
		long[] assetCategoryIds, CMSMigrationContext cmsMigrationContext,
		String externalReferenceCode) {

		return ArrayUtil.filter(
			assetCategoryIds,
			assetCategoryId -> {
				AssetCategory assetCategory =
					_assetCategoryLocalService.fetchAssetCategory(
						assetCategoryId);

				if (assetCategory == null) {
					return false;
				}

				if (_assetVocabularyAvailabilities.computeIfAbsent(
						assetCategory.getVocabularyId(),
						assetVocabularyId -> _makeAssetVocabularyAvailable(
							assetVocabularyId, cmsMigrationContext))) {

					return true;
				}

				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Skipped the category ", assetCategory.getName(),
						" of the entry ", externalReferenceCode,
						" because its vocabulary is not available in the ",
						"space")
				);

				return false;
			});
	}

	private boolean _isAvailable(
			AssetVocabulary assetVocabulary, long depotGroupId)
		throws PortalException {

		List<AssetVocabularyGroupRel> assetVocabularyGroupRels =
			_assetVocabularyGroupRelLocalService.
				getAssetVocabularyGroupRelsByVocabularyIdAndDepotEntryType(
					assetVocabulary.getVocabularyId(),
					DepotConstants.TYPE_SPACE);

		for (AssetVocabularyGroupRel assetVocabularyGroupRel :
				assetVocabularyGroupRels) {

			if ((assetVocabularyGroupRel.getGroupId() ==
					GroupConstants.ANY_PARENT_GROUP_ID) ||
				(assetVocabularyGroupRel.getGroupId() == depotGroupId)) {

				return true;
			}
		}

		if (!assetVocabularyGroupRels.isEmpty()) {
			return false;
		}

		return ArrayUtil.contains(
			SiteConnectedGroupGroupProviderUtil.
				getCurrentAndAncestorSiteAndDepotGroupIds(depotGroupId),
			assetVocabulary.getGroupId());
	}

	private boolean _makeAssetVocabularyAvailable(
		long assetVocabularyId, CMSMigrationContext cmsMigrationContext) {

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.fetchAssetVocabulary(
				assetVocabularyId);

		if (assetVocabulary == null) {
			return false;
		}

		try {
			long depotGroupId = cmsMigrationContext.getDepotGroupId();

			if (_isAvailable(assetVocabulary, depotGroupId)) {
				return true;
			}

			if (assetVocabulary.isSystem()) {
				return false;
			}

			_assetVocabularyGroupRelLocalService.addAssetVocabularyGroupRel(
				depotGroupId, assetVocabularyId, DepotConstants.TYPE_SPACE);

			return true;
		}
		catch (PortalException portalException) {
			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					"Unable to make the vocabulary ", assetVocabulary.getName(),
					" available in the space: ", portalException.getMessage())
			);

			return false;
		}
	}

	private final AssetCategoryLocalService _assetCategoryLocalService;
	private final Map<Long, Boolean> _assetVocabularyAvailabilities =
		new HashMap<>();
	private final AssetVocabularyGroupRelLocalService
		_assetVocabularyGroupRelLocalService;
	private final AssetVocabularyLocalService _assetVocabularyLocalService;

}