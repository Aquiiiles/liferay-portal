/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.structure;

import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.field.builder.LongIntegerObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionSetting;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFieldSettingLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.io.Serializable;

import java.util.Map;

/**
 * @author Albert Gomes Cabral
 */
public class ObjectDefinitionScopeConverter {

	public ObjectDefinitionScopeConverter(
		ObjectDefinitionLocalService objectDefinitionLocalService,
		ObjectDefinitionMigrator objectDefinitionMigrator,
		ObjectDefinitionSettingLocalService objectDefinitionSettingLocalService,
		ObjectEntryLocalService objectEntryLocalService,
		ObjectFieldLocalService objectFieldLocalService,
		ObjectFieldSettingLocalService objectFieldSettingLocalService,
		ObjectFolderLocalService objectFolderLocalService,
		ObjectRelationshipLocalService objectRelationshipLocalService) {

		_objectDefinitionLocalService = objectDefinitionLocalService;
		_objectDefinitionMigrator = objectDefinitionMigrator;
		_objectDefinitionSettingLocalService =
			objectDefinitionSettingLocalService;
		_objectEntryLocalService = objectEntryLocalService;
		_objectFieldLocalService = objectFieldLocalService;
		_objectFieldSettingLocalService = objectFieldSettingLocalService;
		_objectFolderLocalService = objectFolderLocalService;
		_objectRelationshipLocalService = objectRelationshipLocalService;
	}

	public ObjectDefinition convert(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		_replaceObjectRelationships(cmsMigrationContext, objectDefinition);

		_addTitleObjectField(cmsMigrationContext, objectDefinition);

		_objectDefinitionMigrator.addContentObjectField(
			cmsMigrationContext, objectDefinition);

		_updateAttachmentObjectFields(objectDefinition);

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectDefinition.getObjectDefinitionId(),
			CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE);

		objectDefinition =
			_objectDefinitionLocalService.updateTitleObjectFieldId(
				objectDefinition.getObjectDefinitionId(),
				objectField.getObjectFieldId());

		_addAcceptedGroupId(cmsMigrationContext, objectDefinition);

		if (objectDefinition.isEnableIndexSearch() &&
			objectDefinition.isEnableObjectEntryDraft() &&
			objectDefinition.isEnableObjectEntryHistory() &&
			objectDefinition.isEnableObjectEntryVersioning() &&
			(objectDefinition.getPanelCategoryKey() == null) &&
			StringUtil.equals(
				objectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_DEPOT)) {

			return objectDefinition;
		}

		objectDefinition.setEnableIndexSearch(true);
		objectDefinition.setEnableObjectEntryDraft(true);
		objectDefinition.setEnableObjectEntryHistory(true);
		objectDefinition.setEnableObjectEntryVersioning(true);
		objectDefinition.setPanelCategoryKey(null);
		objectDefinition.setScope(ObjectDefinitionConstants.SCOPE_DEPOT);

		objectDefinition = _objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		ObjectFolder objectFolder =
			_objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				cmsMigrationContext.getCompanyId());

		objectDefinition = _objectDefinitionLocalService.updateObjectFolderId(
			objectDefinition.getObjectDefinitionId(),
			objectFolder.getObjectFolderId());

		_objectDefinitionLocalService.deployObjectDefinition(objectDefinition);

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"object-definitions"
		);

		return objectDefinition;
	}

	public boolean isReplaceableObjectRelationship(
		long objectDefinitionId, ObjectRelationship objectRelationship) {

		if ((objectRelationship.getObjectDefinitionId1() ==
				objectDefinitionId) ||
			(objectRelationship.getObjectDefinitionId2() !=
				objectDefinitionId) ||
			objectRelationship.isEdge() || objectRelationship.isReverse() ||
			objectRelationship.isSystem() ||
			StringUtil.equals(
				objectRelationship.getType(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY)) {

			return false;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				objectRelationship.getObjectDefinitionId1());

		if ((objectDefinition == null) ||
			StringUtil.equals(
				objectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_DEPOT) ||
			StringUtil.equals(
				objectDefinition.getScope(),
				ObjectDefinitionConstants.SCOPE_SITE)) {

			return false;
		}

		return true;
	}

	private void _addAcceptedGroupId(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.fetchObjectDefinitionSetting(
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS);

		String depotGroupIdString = String.valueOf(
			cmsMigrationContext.getDepotGroupId());

		if (objectDefinitionSetting == null) {
			_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
				cmsMigrationContext.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
				depotGroupIdString);

			return;
		}

		String[] acceptedGroupIds = StringUtil.split(
			objectDefinitionSetting.getValue());

		if (ArrayUtil.contains(acceptedGroupIds, depotGroupIdString)) {
			return;
		}

		objectDefinitionSetting.setValue(
			StringUtil.merge(
				ArrayUtil.append(acceptedGroupIds, depotGroupIdString)));

		_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
			objectDefinitionSetting);
	}

	private void _addTitleObjectField(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getObjectDefinitionId(),
			CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE);

		if ((objectField != null) &&
			objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT) &&
			objectField.isLocalized()) {

			return;
		}

		if (objectField != null) {
			_replaceTitleObjectField(
				cmsMigrationContext, objectDefinition, objectField);
		}

		_objectDefinitionMigrator.addTitleObjectField(
			cmsMigrationContext, objectDefinition);
	}

	private void _copyValue(
			CMSMigrationContext cmsMigrationContext, ObjectEntry objectEntry,
			String sourceObjectFieldName, String targetObjectFieldName)
		throws PortalException {

		Map<String, Serializable> values = objectEntry.getValues();

		Serializable value = values.get(sourceObjectFieldName);

		if (Validator.isNull(value) ||
			Validator.isNotNull(values.get(targetObjectFieldName))) {

			return;
		}

		ServiceContext serviceContext =
			(ServiceContext)cmsMigrationContext.getServiceContext(
			).clone();

		if (objectEntry.isApproved()) {
			serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);
		}
		else {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);
		}

		_objectEntryLocalService.updateObjectEntry(
			cmsMigrationContext.getUserId(), objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>putAll(
				values
			).put(
				targetObjectFieldName, value
			).build(),
			serviceContext);
	}

	private void _replaceObjectRelationships(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.
					getObjectRelationshipsByObjectDefinitionId2(
						objectDefinition.getObjectDefinitionId())) {

			if (!isReplaceableObjectRelationship(
					objectDefinition.getObjectDefinitionId(),
					objectRelationship)) {

				continue;
			}

			String objectFieldName = StringUtil.shorten(
				objectRelationship.getName(), 39, StringPool.BLANK);

			objectFieldName += "Id";

			ObjectField objectField = _objectFieldLocalService.fetchObjectField(
				objectDefinition.getObjectDefinitionId(), objectFieldName);

			if ((objectField != null) &&
				!objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER)) {

				throw new PortalException(
					StringBundler.concat(
						"The relationship ", objectRelationship.getName(),
						" cannot be replaced by the field ", objectFieldName,
						" because it already exists"));
			}

			_objectDefinitionMigrator.addObjectField(
				cmsMigrationContext, objectDefinition,
				new LongIntegerObjectFieldBuilder(
				).externalReferenceCode(
					objectFieldName
				).indexed(
					true
				).labelMap(
					objectRelationship.getLabelMap()
				).name(
					objectFieldName
				).build());

			ObjectField relationshipObjectField =
				_objectFieldLocalService.getObjectField(
					objectRelationship.getObjectFieldId2());

			for (long groupId :
					new long[] {
						cmsMigrationContext.getDepotGroupId(),
						cmsMigrationContext.getSourceGroupId()
					}) {

				for (ObjectEntry objectEntry :
						_objectEntryLocalService.getObjectEntries(
							groupId, objectDefinition.getObjectDefinitionId(),
							QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

					_copyValue(
						cmsMigrationContext, objectEntry,
						relationshipObjectField.getName(), objectFieldName);
				}
			}

			_objectRelationshipLocalService.deleteObjectRelationship(
				objectRelationship);

			ObjectDefinition relatedObjectDefinition =
				_objectDefinitionLocalService.getObjectDefinition(
					objectRelationship.getObjectDefinitionId1());

			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					"Replaced the relationship ", objectRelationship.getName(),
					" of the object definition ", objectDefinition.getName(),
					" with the field ", objectFieldName,
					" because the object definition ",
					relatedObjectDefinition.getName(),
					" cannot be moved to the space")
			);
		}
	}

	private void _replaceTitleObjectField(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition, ObjectField objectField)
		throws PortalException {

		if (objectField.isLocalized() ||
			objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT) ||
			Validator.isNotNull(objectField.getRelationshipType())) {

			throw new PortalException(
				StringBundler.concat(
					"The field ", CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE,
					" cannot be replaced by a localized text field"));
		}

		ObjectField legacyTitleObjectField = (ObjectField)objectField.clone();

		legacyTitleObjectField.setExternalReferenceCode(
			CMSMigrationConstants.OBJECT_FIELD_NAME_LEGACY_TITLE);
		legacyTitleObjectField.setName(
			CMSMigrationConstants.OBJECT_FIELD_NAME_LEGACY_TITLE);
		legacyTitleObjectField.setRequired(false);

		_objectDefinitionMigrator.addObjectField(
			cmsMigrationContext, objectDefinition, legacyTitleObjectField);

		for (long groupId :
				new long[] {
					cmsMigrationContext.getDepotGroupId(),
					cmsMigrationContext.getSourceGroupId()
				}) {

			for (ObjectEntry objectEntry :
					_objectEntryLocalService.getObjectEntries(
						groupId, objectDefinition.getObjectDefinitionId(),
						QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

				_copyValue(
					cmsMigrationContext, objectEntry,
					CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE,
					CMSMigrationConstants.OBJECT_FIELD_NAME_LEGACY_TITLE);
			}
		}

		_objectFieldLocalService.deleteObjectField(objectField);
	}

	private void _updateAttachmentObjectFields(
			ObjectDefinition objectDefinition)
		throws PortalException {

		for (ObjectField objectField :
				_objectFieldLocalService.getObjectFields(
					objectDefinition.getObjectDefinitionId())) {

			if (!objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

				continue;
			}

			ObjectFieldSetting objectFieldSetting =
				_objectFieldSettingLocalService.fetchObjectFieldSetting(
					objectField.getObjectFieldId(),
					ObjectFieldSettingConstants.NAME_FILE_SOURCE);

			if ((objectFieldSetting != null) &&
				StringUtil.equals(
					objectFieldSetting.getValue(),
					ObjectFieldSettingConstants.VALUE_DOCS_AND_MEDIA)) {

				_objectFieldSettingLocalService.updateObjectFieldSetting(
					objectFieldSetting.getObjectFieldSettingId(),
					ObjectFieldSettingConstants.VALUE_CMS_BASIC_DOCUMENT);
			}
		}
	}

	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
	private final ObjectDefinitionMigrator _objectDefinitionMigrator;
	private final ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;
	private final ObjectEntryLocalService _objectEntryLocalService;
	private final ObjectFieldLocalService _objectFieldLocalService;
	private final ObjectFieldSettingLocalService
		_objectFieldSettingLocalService;
	private final ObjectFolderLocalService _objectFolderLocalService;
	private final ObjectRelationshipLocalService
		_objectRelationshipLocalService;

}