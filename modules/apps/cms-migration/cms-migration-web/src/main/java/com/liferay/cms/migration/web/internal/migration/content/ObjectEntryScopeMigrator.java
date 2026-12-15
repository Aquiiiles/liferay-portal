/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.content;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.entry.AssetCategoryFilter;
import com.liferay.cms.migration.web.internal.migration.entry.AssetVocabularyGroupRelWriter;
import com.liferay.cms.migration.web.internal.migration.entry.AttachmentCopier;
import com.liferay.cms.migration.web.internal.migration.entry.LocalizedValuesUtil;
import com.liferay.cms.migration.web.internal.migration.structure.ObjectDefinitionScopeConverter;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.ObjectValidationRuleEngineException;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectEntryVersion;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.validation.rule.ObjectValidationRuleResult;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Albert Gomes Cabral
 */
public class ObjectEntryScopeMigrator {

	public static void populateServiceContext(
		AssetEntryLocalService assetEntryLocalService,
		ObjectDefinition objectDefinition, ObjectEntry objectEntry,
		ServiceContext serviceContext) {

		AssetEntry assetEntry = assetEntryLocalService.fetchEntry(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		if (assetEntry != null) {
			serviceContext.setAssetCategoryIds(assetEntry.getCategoryIds());
			serviceContext.setAssetPriority(assetEntry.getPriority());
			serviceContext.setAssetTagNames(assetEntry.getTagNames());
		}

		if (objectEntry.isApproved()) {
			serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);
		}
		else {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}
	}

	public ObjectEntryScopeMigrator(
		AssetCategoryFilter assetCategoryFilter,
		AssetEntryLocalService assetEntryLocalService,
		AssetVocabularyGroupRelWriter assetVocabularyGroupRelWriter,
		AttachmentCopier attachmentCopier, DLAppLocalService dlAppLocalService,
		ObjectDefinitionLocalService objectDefinitionLocalService,
		ObjectDefinitionScopeConverter objectDefinitionScopeConverter,
		ObjectEntryFolderLocalService objectEntryFolderLocalService,
		ObjectEntryLocalService objectEntryLocalService,
		ObjectEntryVersionLocalService objectEntryVersionLocalService,
		ObjectFieldLocalService objectFieldLocalService,
		ObjectRelationshipLocalService objectRelationshipLocalService) {

		_assetCategoryFilter = assetCategoryFilter;
		_assetEntryLocalService = assetEntryLocalService;
		_assetVocabularyGroupRelWriter = assetVocabularyGroupRelWriter;
		_attachmentCopier = attachmentCopier;
		_dlAppLocalService = dlAppLocalService;
		_objectDefinitionLocalService = objectDefinitionLocalService;
		_objectDefinitionScopeConverter = objectDefinitionScopeConverter;
		_objectEntryFolderLocalService = objectEntryFolderLocalService;
		_objectEntryLocalService = objectEntryLocalService;
		_objectEntryVersionLocalService = objectEntryVersionLocalService;
		_objectFieldLocalService = objectFieldLocalService;
		_objectRelationshipLocalService = objectRelationshipLocalService;
	}

	public long getCount(CMSMigrationContext cmsMigrationContext) {
		long count = 0;

		for (ObjectDefinition objectDefinition :
				_getObjectDefinitions(cmsMigrationContext, false)) {

			count += _objectEntryLocalService.getObjectEntriesCount(
				cmsMigrationContext.getSourceGroupId(),
				objectDefinition.getObjectDefinitionId());
		}

		return count;
	}

	public void migrateAll(CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
					cmsMigrationContext.getDepotGroupId(),
					cmsMigrationContext.getCompanyId());

		for (ObjectDefinition objectDefinition :
				_getObjectDefinitions(cmsMigrationContext, true)) {

			List<String> titleObjectFieldNames = _getTitleObjectFieldNames(
				cmsMigrationContext, objectDefinition);

			try {
				objectDefinition = _objectDefinitionScopeConverter.convert(
					cmsMigrationContext, objectDefinition);
			}
			catch (Exception exception) {
				cmsMigrationContext.getCMSMigrationReport(
				).addError(
					StringBundler.concat(
						"Unable to convert the object definition ",
						objectDefinition.getName(), ": ",
						exception.getMessage())
				);

				continue;
			}

			List<ObjectField> objectFields =
				_objectFieldLocalService.getObjectFields(
					objectDefinition.getObjectDefinitionId());

			for (ObjectEntry objectEntry :
					_objectEntryLocalService.getObjectEntries(
						cmsMigrationContext.getSourceGroupId(),
						objectDefinition.getObjectDefinitionId(),
						QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

				cmsMigrationContext.sendStatus(
					objectEntry.getExternalReferenceCode());

				try {
					_migrate(
						cmsMigrationContext, objectDefinition, objectEntry,
						objectEntryFolder.getObjectEntryFolderId(),
						objectFields, titleObjectFieldNames);
				}
				catch (Exception exception) {
					cmsMigrationContext.getCMSMigrationReport(
					).addError(
						StringBundler.concat(
							"Unable to move the object entry ",
							objectEntry.getExternalReferenceCode(), ": ",
							exception.getMessage())
					);
				}
			}
		}
	}

	private ObjectRelationship _fetchUnmigratedObjectRelationship(
		long objectDefinitionId, Set<Long> objectDefinitionIds) {

		List<ObjectRelationship> objectRelationships = new ArrayList<>(
			_objectRelationshipLocalService.getObjectRelationships(
				objectDefinitionId));

		objectRelationships.addAll(
			_objectRelationshipLocalService.
				getObjectRelationshipsByObjectDefinitionId2(
					objectDefinitionId));

		for (ObjectRelationship objectRelationship : objectRelationships) {
			if (_objectDefinitionScopeConverter.isReplaceableObjectRelationship(
					objectDefinitionId, objectRelationship)) {

				continue;
			}

			if (!objectDefinitionIds.contains(
					objectRelationship.getObjectDefinitionId1()) ||
				!objectDefinitionIds.contains(
					objectRelationship.getObjectDefinitionId2())) {

				return objectRelationship;
			}
		}

		return null;
	}

	private Map<String, String> _getErrorMessages(Throwable throwable) {
		while (throwable != null) {
			if (throwable instanceof
					ObjectValidationRuleEngineException
						objectValidationRuleEngineException) {

				List<ObjectValidationRuleResult> objectValidationRuleResults =
					objectValidationRuleEngineException.
						getObjectValidationRuleResults();

				if (ListUtil.isEmpty(objectValidationRuleResults)) {
					return Collections.emptyMap();
				}

				Map<String, String> errorMessages = new LinkedHashMap<>();

				for (ObjectValidationRuleResult objectValidationRuleResult :
						objectValidationRuleResults) {

					if (Validator.isNull(
							objectValidationRuleResult.getObjectFieldName())) {

						return Collections.emptyMap();
					}

					errorMessages.put(
						objectValidationRuleResult.getObjectFieldName(),
						objectValidationRuleResult.getErrorMessage());
				}

				return errorMessages;
			}

			throwable = throwable.getCause();
		}

		return Collections.emptyMap();
	}

	private long _getMigratedFileEntryId(
		CMSMigrationContext cmsMigrationContext, long fileEntryId,
		ObjectField objectField) {

		if (!StringUtil.equals(
				ObjectFieldSettingUtil.getValue(
					ObjectFieldSettingConstants.NAME_FILE_SOURCE,
					objectField.getObjectFieldSettings()),
				ObjectFieldSettingConstants.VALUE_CMS_BASIC_DOCUMENT)) {

			return 0;
		}

		ObjectEntry objectEntry = cmsMigrationContext.getObjectEntry(
			DLFileEntry.class.getName(), fileEntryId);

		if (objectEntry == null) {
			return 0;
		}

		Map<String, Serializable> values = objectEntry.getValues();

		return GetterUtil.getLong(
			values.get(CMSMigrationConstants.OBJECT_FIELD_NAME_FILE));
	}

	private List<ObjectDefinition> _getObjectDefinitions(
		CMSMigrationContext cmsMigrationContext, boolean warn) {

		List<ObjectDefinition> objectDefinitions = new ArrayList<>();
		Set<Long> objectDefinitionIds = new HashSet<>();
		List<ObjectDefinition> relatedObjectDefinitions = new ArrayList<>();

		for (ObjectDefinition objectDefinition :
				_objectDefinitionLocalService.getObjectDefinitions(
					cmsMigrationContext.getCompanyId(), true, false,
					WorkflowConstants.STATUS_APPROVED)) {

			if (!StringUtil.equals(
					objectDefinition.getScope(),
					ObjectDefinitionConstants.SCOPE_DEPOT) &&
				!StringUtil.equals(
					objectDefinition.getScope(),
					ObjectDefinitionConstants.SCOPE_SITE)) {

				continue;
			}

			int depotObjectEntriesCount =
				_objectEntryLocalService.getObjectEntriesCount(
					cmsMigrationContext.getDepotGroupId(),
					objectDefinition.getObjectDefinitionId());
			int sourceObjectEntriesCount =
				_objectEntryLocalService.getObjectEntriesCount(
					cmsMigrationContext.getSourceGroupId(),
					objectDefinition.getObjectDefinitionId());

			boolean migratable = false;

			if ((depotObjectEntriesCount + sourceObjectEntriesCount) ==
					_objectEntryLocalService.getObjectEntriesCount(
						objectDefinition.getObjectDefinitionId())) {

				migratable = true;
			}

			if (sourceObjectEntriesCount == 0) {
				if (migratable) {
					relatedObjectDefinitions.add(objectDefinition);
				}

				continue;
			}

			if (migratable) {
				objectDefinitions.add(objectDefinition);
				objectDefinitionIds.add(
					objectDefinition.getObjectDefinitionId());
			}
			else if (warn) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Skipped the object definition ",
						objectDefinition.getName(),
						" because other sites have entries of it")
				);
			}
		}

		boolean added = true;

		while (added) {
			added = false;

			for (ObjectDefinition relatedObjectDefinition :
					new ArrayList<>(relatedObjectDefinitions)) {

				if (!_hasObjectRelationship(
						relatedObjectDefinition.getObjectDefinitionId(),
						objectDefinitionIds)) {

					continue;
				}

				objectDefinitions.add(relatedObjectDefinition);

				objectDefinitionIds.add(
					relatedObjectDefinition.getObjectDefinitionId());

				relatedObjectDefinitions.remove(relatedObjectDefinition);

				added = true;
			}
		}

		boolean removed = true;

		Set<Long> skippedObjectDefinitionIds = new HashSet<>();

		while (removed) {
			removed = false;

			for (ObjectDefinition objectDefinition :
					new ArrayList<>(objectDefinitions)) {

				ObjectRelationship objectRelationship =
					_fetchUnmigratedObjectRelationship(
						objectDefinition.getObjectDefinitionId(),
						objectDefinitionIds);

				if (objectRelationship == null) {
					continue;
				}

				long unmigratedObjectDefinitionId =
					objectRelationship.getObjectDefinitionId1();

				if (objectDefinitionIds.contains(
						unmigratedObjectDefinitionId)) {

					unmigratedObjectDefinitionId =
						objectRelationship.getObjectDefinitionId2();
				}

				objectDefinitions.remove(objectDefinition);

				objectDefinitionIds.remove(
					objectDefinition.getObjectDefinitionId());

				removed = true;

				skippedObjectDefinitionIds.add(
					objectDefinition.getObjectDefinitionId());

				if (warn) {
					String status = "is not migrated";

					if (skippedObjectDefinitionIds.contains(
							unmigratedObjectDefinitionId)) {

						status = "was skipped";
					}

					ObjectDefinition unmigratedObjectDefinition =
						_objectDefinitionLocalService.fetchObjectDefinition(
							unmigratedObjectDefinitionId);

					cmsMigrationContext.getCMSMigrationReport(
					).addWarning(
						StringBundler.concat(
							"Skipped the object definition ",
							objectDefinition.getName(),
							" because its relationship ",
							objectRelationship.getName(),
							" points to the object definition ",
							unmigratedObjectDefinition.getName(), ", which ",
							status)
					);
				}
			}
		}

		return _sort(objectDefinitions);
	}

	private String _getTitle(
		ObjectEntry objectEntry, List<String> titleObjectFieldNames,
		Map<String, Serializable> values) {

		for (String titleObjectFieldName : titleObjectFieldNames) {
			String title = _getValue(
				values.get(titleObjectFieldName + "_i18n"));

			if (Validator.isNull(title)) {
				title = _getValue(values.get(titleObjectFieldName));
			}

			if (Validator.isNotNull(title)) {
				return title;
			}
		}

		return objectEntry.getExternalReferenceCode();
	}

	private List<String> _getTitleObjectFieldNames(
		CMSMigrationContext cmsMigrationContext,
		ObjectDefinition objectDefinition) {

		List<String> titleObjectFieldNames = ListUtil.fromArray(
			cmsMigrationContext.getTitleObjectFieldNames());

		titleObjectFieldNames.add(
			CMSMigrationConstants.OBJECT_FIELD_NAME_LEGACY_TITLE);

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getTitleObjectFieldId());

		if ((objectField != null) &&
			!StringUtil.equals(
				objectField.getName(),
				CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE)) {

			titleObjectFieldNames.add(objectField.getName());
		}

		return titleObjectFieldNames;
	}

	private String _getValue(Object value) {
		if (value instanceof Map<?, ?> localizedValues) {
			for (Object localizedValue : localizedValues.values()) {
				if (Validator.isNotNull(localizedValue)) {
					return GetterUtil.getString(localizedValue);
				}
			}

			return null;
		}

		if (Validator.isNull(value)) {
			return null;
		}

		return GetterUtil.getString(value);
	}

	private boolean _hasObjectRelationship(
		long objectDefinitionId, Set<Long> objectDefinitionIds) {

		if (ListUtil.exists(
				_objectRelationshipLocalService.getAllObjectRelationships(
					objectDefinitionId),
				objectRelationship ->
					objectDefinitionIds.contains(
						objectRelationship.getObjectDefinitionId1()) ||
					objectDefinitionIds.contains(
						objectRelationship.getObjectDefinitionId2()))) {

			return true;
		}

		return false;
	}

	private boolean _hasParentObjectDefinition(
		long objectDefinitionId, Set<Long> parentObjectDefinitionIds) {

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.
					getObjectRelationshipsByObjectDefinitionId2(
						objectDefinitionId)) {

			if ((objectRelationship.getObjectDefinitionId1() !=
					objectDefinitionId) &&
				!StringUtil.equals(
					objectRelationship.getType(),
					ObjectRelationshipConstants.TYPE_MANY_TO_MANY) &&
				parentObjectDefinitionIds.contains(
					objectRelationship.getObjectDefinitionId1())) {

				return true;
			}
		}

		return false;
	}

	private void _migrate(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			long objectEntryFolderId, List<ObjectField> objectFields,
			List<String> titleObjectFieldNames)
		throws PortalException {

		try {
			_moveObjectEntry(
				cmsMigrationContext, Collections.emptySet(), objectDefinition,
				objectEntry, objectEntryFolderId, objectFields,
				titleObjectFieldNames);
		}
		catch (Exception exception1) {
			Map<String, String> errorMessages = _getErrorMessages(exception1);

			if (errorMessages.isEmpty()) {
				throw exception1;
			}

			Map<String, Serializable> values = objectEntry.getValues();

			try {
				_moveObjectEntry(
					cmsMigrationContext, errorMessages.keySet(),
					objectDefinition, objectEntry, objectEntryFolderId,
					objectFields, titleObjectFieldNames);
			}
			catch (Exception exception2) {
				exception1.addSuppressed(exception2);

				throw exception1;
			}

			for (Map.Entry<String, String> entry : errorMessages.entrySet()) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Cleared the object field ", entry.getKey(),
						" of the object entry ",
						objectEntry.getExternalReferenceCode(),
						" because its value \"",
						StringUtil.shorten(
							GetterUtil.getString(values.get(entry.getKey())),
							255),
						"\" does not meet a validation rule: ",
						entry.getValue())
				);
			}
		}

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"object-entries"
		);
	}

	private void _moveObjectEntry(
			CMSMigrationContext cmsMigrationContext,
			Set<String> invalidObjectFieldNames,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			long objectEntryFolderId, List<ObjectField> objectFields,
			List<String> titleObjectFieldNames)
		throws PortalException {

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionLocalService.fetchLatestObjectEntryVersion(
				objectEntry.getObjectEntryId());

		if (objectEntryVersion == null) {
			objectEntryVersion =
				_objectEntryVersionLocalService.addObjectEntryVersion(
					cmsMigrationContext.getUserId(), objectEntry);

			objectEntry.setVersion(objectEntryVersion.getVersion());

			objectEntry = _objectEntryLocalService.updateObjectEntry(
				objectEntry);
		}

		Map<String, Serializable> values = new HashMap<>(
			objectEntry.getValues());

		for (String invalidObjectFieldName : invalidObjectFieldNames) {
			values.put(invalidObjectFieldName, null);
			values.replace(invalidObjectFieldName + "_i18n", null);
		}

		_putAttachmentValues(
			cmsMigrationContext, objectDefinition, objectEntry, objectFields,
			values);
		_putTitleValue(
			cmsMigrationContext, objectEntry, titleObjectFieldNames, values);

		ServiceContext serviceContext =
			(ServiceContext)cmsMigrationContext.getServiceContext(
			).clone();

		populateServiceContext(
			_assetEntryLocalService, objectDefinition, objectEntry,
			serviceContext);

		long[] assetCategoryIds = serviceContext.getAssetCategoryIds();

		if (ArrayUtil.isNotEmpty(assetCategoryIds)) {
			_assetVocabularyGroupRelWriter.write(
				assetCategoryIds, cmsMigrationContext,
				objectEntry.getExternalReferenceCode());

			serviceContext.setAssetCategoryIds(
				_assetCategoryFilter.filter(
					assetCategoryIds, cmsMigrationContext));
		}

		_objectEntryLocalService.moveObjectEntry(
			cmsMigrationContext.getUserId(), objectEntry.getObjectEntryId(),
			objectEntryFolderId, values, serviceContext);
	}

	private void _putAttachmentValues(
		CMSMigrationContext cmsMigrationContext,
		ObjectDefinition objectDefinition, ObjectEntry objectEntry,
		List<ObjectField> objectFields, Map<String, Serializable> values) {

		for (ObjectField objectField : objectFields) {
			if (!objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

				continue;
			}

			long fileEntryId = GetterUtil.getLong(
				values.get(objectField.getName()));

			if (fileEntryId <= 0) {
				continue;
			}

			try {
				FileEntry fileEntry = _dlAppLocalService.getFileEntry(
					fileEntryId);

				if (fileEntry.getGroupId() ==
						cmsMigrationContext.getDepotGroupId()) {

					continue;
				}
			}
			catch (PortalException portalException) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Unable to find the attachment ", fileEntryId, " of ",
						objectEntry.getExternalReferenceCode(), ": ",
						portalException.getMessage())
				);

				continue;
			}

			long migratedFileEntryId = _getMigratedFileEntryId(
				cmsMigrationContext, fileEntryId, objectField);

			if (migratedFileEntryId <= 0) {
				migratedFileEntryId = _attachmentCopier.copy(
					cmsMigrationContext, objectDefinition,
					objectField.getName(),
					StringBundler.concat(
						CMSMigrationConstants.
							EXTERNAL_REFERENCE_CODE_PREFIX_OBJECT_ENTRY,
						objectEntry.getObjectEntryId(), StringPool.UNDERLINE,
						objectField.getObjectFieldId()),
					fileEntryId);
			}

			if (migratedFileEntryId > 0) {
				values.put(objectField.getName(), migratedFileEntryId);
			}
		}
	}

	private void _putTitleValue(
		CMSMigrationContext cmsMigrationContext, ObjectEntry objectEntry,
		List<String> titleObjectFieldNames, Map<String, Serializable> values) {

		String i18nObjectFieldName =
			CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE + "_i18n";

		if (Validator.isNotNull(_getValue(values.get(i18nObjectFieldName)))) {
			return;
		}

		String languageId = objectEntry.getDefaultLanguageId();

		if (Validator.isNull(languageId)) {
			ServiceContext serviceContext =
				cmsMigrationContext.getServiceContext();

			languageId = serviceContext.getLanguageId();
		}

		values.put(
			i18nObjectFieldName,
			HashMapBuilder.put(
				languageId,
				LocalizedValuesUtil.truncate(
					_getTitle(objectEntry, titleObjectFieldNames, values), 280)
			).build());
	}

	private List<ObjectDefinition> _sort(
		List<ObjectDefinition> objectDefinitions) {

		List<ObjectDefinition> sortedObjectDefinitions = new ArrayList<>();

		Set<Long> objectDefinitionIds = new HashSet<>();

		for (ObjectDefinition objectDefinition : objectDefinitions) {
			objectDefinitionIds.add(objectDefinition.getObjectDefinitionId());
		}

		while (sortedObjectDefinitions.size() < objectDefinitions.size()) {
			int size = sortedObjectDefinitions.size();

			for (ObjectDefinition objectDefinition : objectDefinitions) {
				if (!objectDefinitionIds.contains(
						objectDefinition.getObjectDefinitionId()) ||
					_hasParentObjectDefinition(
						objectDefinition.getObjectDefinitionId(),
						objectDefinitionIds)) {

					continue;
				}

				sortedObjectDefinitions.add(objectDefinition);

				objectDefinitionIds.remove(
					objectDefinition.getObjectDefinitionId());
			}

			if (size < sortedObjectDefinitions.size()) {
				continue;
			}

			for (ObjectDefinition objectDefinition : objectDefinitions) {
				if (objectDefinitionIds.contains(
						objectDefinition.getObjectDefinitionId())) {

					sortedObjectDefinitions.add(objectDefinition);
				}
			}
		}

		return sortedObjectDefinitions;
	}

	private final AssetCategoryFilter _assetCategoryFilter;
	private final AssetEntryLocalService _assetEntryLocalService;
	private final AssetVocabularyGroupRelWriter _assetVocabularyGroupRelWriter;
	private final AttachmentCopier _attachmentCopier;
	private final DLAppLocalService _dlAppLocalService;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
	private final ObjectDefinitionScopeConverter
		_objectDefinitionScopeConverter;
	private final ObjectEntryFolderLocalService _objectEntryFolderLocalService;
	private final ObjectEntryLocalService _objectEntryLocalService;
	private final ObjectEntryVersionLocalService
		_objectEntryVersionLocalService;
	private final ObjectFieldLocalService _objectFieldLocalService;
	private final ObjectRelationshipLocalService
		_objectRelationshipLocalService;

}