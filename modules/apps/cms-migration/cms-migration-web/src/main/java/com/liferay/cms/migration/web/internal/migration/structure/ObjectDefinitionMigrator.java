/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.structure;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.entry.LocalizedValuesUtil;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMFormFieldOptions;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMStructureVersion;
import com.liferay.dynamic.data.mapping.model.LocalizedValue;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.service.DDMStructureVersionLocalService;
import com.liferay.dynamic.data.mapping.util.comparator.StructureVersionVersionComparator;
import com.liferay.journal.model.JournalArticle;
import com.liferay.list.type.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.field.builder.ObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionSetting;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTable;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTableUtil;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFieldSettingLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.tree.constants.TreeConstants;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.DSLFunctionFactoryUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Expression;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.sql.Clob;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Creates the CMS object definitions that replace Web Content structures,
 * Blogs, and Documents and Media file entry types. Each definition is keyed by
 * an external reference code derived from its source, so running the
 * migration again reuses the definition and only adds missing fields.
 *
 * @author Lino Alves
 */
public class ObjectDefinitionMigrator {

	public ObjectDefinitionMigrator(
		DDMStructureLocalService ddmStructureLocalService,
		DDMStructureVersionLocalService ddmStructureVersionLocalService,
		Language language,
		ListTypeDefinitionLocalService listTypeDefinitionLocalService,
		ListTypeEntryLocalService listTypeEntryLocalService,
		ObjectDefinitionLocalService objectDefinitionLocalService,
		ObjectDefinitionSettingLocalService objectDefinitionSettingLocalService,
		ObjectEntryLocalService objectEntryLocalService,
		ObjectFieldLocalService objectFieldLocalService,
		ObjectFieldSettingLocalService objectFieldSettingLocalService,
		ObjectFolderLocalService objectFolderLocalService,
		ObjectRelationshipLocalService objectRelationshipLocalService) {

		_ddmStructureLocalService = ddmStructureLocalService;
		_ddmStructureVersionLocalService = ddmStructureVersionLocalService;
		_language = language;
		_listTypeDefinitionLocalService = listTypeDefinitionLocalService;
		_listTypeEntryLocalService = listTypeEntryLocalService;
		_objectDefinitionLocalService = objectDefinitionLocalService;
		_objectDefinitionSettingLocalService =
			objectDefinitionSettingLocalService;
		_objectEntryLocalService = objectEntryLocalService;
		_objectFieldLocalService = objectFieldLocalService;
		_objectFieldSettingLocalService = objectFieldSettingLocalService;
		_objectFolderLocalService = objectFolderLocalService;
		_objectRelationshipLocalService = objectRelationshipLocalService;
	}

	public void addContentObjectField(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		_addMissingObjectFields(
			cmsMigrationContext, objectDefinition,
			ListUtil.fromArray(
				_createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
					_getLabelMap("content"), true,
					CMSMigrationConstants.OBJECT_FIELD_NAME_CONTENT, false)));
	}

	public void addObjectField(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition, ObjectField objectField)
		throws PortalException {

		_addMissingObjectFields(
			cmsMigrationContext, objectDefinition,
			ListUtil.fromArray(objectField));
	}

	public void addTitleObjectField(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		_addMissingObjectFields(
			cmsMigrationContext, objectDefinition,
			ListUtil.fromArray(
				_createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					_getLabelMap("title"), true,
					CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE, true)));
	}

	public void deleteUnusedLeftoverJSONObjectFields(
		CMSMigrationContext cmsMigrationContext) {

		Map<ObjectField, String> leftoverJSONObjectFieldDescriptions =
			cmsMigrationContext.getLeftoverJSONObjectFieldDescriptions();

		for (Map.Entry<ObjectField, String> entry :
				leftoverJSONObjectFieldDescriptions.entrySet()) {

			ObjectField objectField = entry.getKey();

			String prefix = StringBundler.concat(
				"Migrated ", entry.getValue(), " as a repeatable group and ");

			try {
				if (_getObjectEntriesWithValueCount(objectField) > 0) {
					cmsMigrationContext.getCMSMigrationReport(
					).addWarning(
						StringBundler.concat(
							prefix, "kept the JSON field ",
							objectField.getName(),
							" that a previous migration added because some ",
							"entries still have a value in it")
					);

					continue;
				}

				_objectFieldLocalService.deleteObjectField(
					objectField.getObjectFieldId());

				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						prefix, "deleted the JSON field ",
						objectField.getName(),
						" that a previous migration added because no entry ",
						"has a value in it anymore")
				);
			}
			catch (Exception exception) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						prefix, "kept the JSON field ", objectField.getName(),
						" that a previous migration added because it could ",
						"not be deleted: ", exception.getMessage())
				);
			}
		}

		cmsMigrationContext.clearLeftoverJSONObjectFieldDescriptions();
	}

	public void deleteUnusedLeftoverRepeatableGroups(
		CMSMigrationContext cmsMigrationContext) {

		Map<ObjectRelationship, String> leftoverRepeatableGroupDescriptions =
			cmsMigrationContext.getLeftoverRepeatableGroupDescriptions();

		for (Map.Entry<ObjectRelationship, String> entry :
				leftoverRepeatableGroupDescriptions.entrySet()) {

			ObjectRelationship objectRelationship = entry.getKey();

			String prefix = StringBundler.concat(
				"Migrated ", entry.getValue(), " as JSON and ");

			try {
				int objectEntriesCount =
					_objectEntryLocalService.getObjectEntriesCount(
						objectRelationship.getObjectDefinitionId2());

				if (objectEntriesCount > 0) {
					cmsMigrationContext.getCMSMigrationReport(
					).addWarning(
						StringBundler.concat(
							prefix, "kept the repeatable group ",
							objectRelationship.getName(),
							" that a previous migration added because some ",
							"entries still have items in it")
					);

					continue;
				}

				_deleteRepeatableGroup(objectRelationship);

				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						prefix, "deleted the repeatable group ",
						objectRelationship.getName(),
						" that a previous migration added because no entry ",
						"has items in it anymore")
				);
			}
			catch (Exception exception) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						prefix, "kept the repeatable group ",
						objectRelationship.getName(),
						" that a previous migration added because it could ",
						"not be deleted: ", exception.getMessage())
				);
			}
		}

		cmsMigrationContext.clearLeftoverRepeatableGroupDescriptions();
	}

	public ObjectDefinition getExternalVideoObjectDefinition(
			CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		return _objectDefinitionLocalService.
			getObjectDefinitionByExternalReferenceCode(
				"L_CMS_EXTERNAL_VIDEO", cmsMigrationContext.getCompanyId());
	}

	public ObjectDefinition getOrAddBlogsEntryObjectDefinition(
			CMSMigrationContext cmsMigrationContext)
		throws PortalException {

		List<ObjectField> objectFields = new ArrayList<>(
			_getSystemObjectFields());

		objectFields.add(
			_createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				_getLabelMap("subtitle"), true,
				CMSMigrationConstants.OBJECT_FIELD_NAME_SUBTITLE, false));
		objectFields.add(
			_createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
				_getLabelMap("content"), true,
				CMSMigrationConstants.OBJECT_FIELD_NAME_CONTENT, false));
		objectFields.add(
			_createAttachmentObjectField(
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT,
				_getLabelMap("cover-image"),
				CMSMigrationConstants.OBJECT_FIELD_NAME_COVER_IMAGE));
		objectFields.add(
			_createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT,
				_getLabelMap("cover-image-caption"), true,
				CMSMigrationConstants.OBJECT_FIELD_NAME_COVER_IMAGE_CAPTION,
				false));

		ObjectDefinition objectDefinition = _getOrAddObjectDefinition(
			cmsMigrationContext,
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
			_getLabelMap("blog"), "CMSMigrationBlogsEntry",
			CMSMigrationConstants.
				OBJECT_DEFINITION_EXTERNAL_REFERENCE_CODE_BLOGS_ENTRY,
			objectFields);

		cmsMigrationContext.addObjectDefinition(
			BlogsEntry.class.getName(), 0, objectDefinition);

		return objectDefinition;
	}

	public ObjectDefinition getOrAddDDMStructureObjectDefinition(
			CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure)
		throws PortalException {

		ObjectDefinition objectDefinition =
			cmsMigrationContext.getObjectDefinition(
				JournalArticle.class.getName(), ddmStructure.getStructureId());

		if (objectDefinition != null) {
			return objectDefinition;
		}

		List<ObjectField> objectFields = new ArrayList<>(
			_getSystemObjectFields());

		List<DDMFormField> repeatableGroupDDMFormFields = new ArrayList<>();

		List<DDMFormField> ddmFormFields = _partitionAndReportDDMFormFields(
			cmsMigrationContext, ddmStructure, repeatableGroupDDMFormFields);

		String listTypeKey = String.valueOf(ddmStructure.getStructureId());

		Map<ObjectField, List<ListTypeEntry>> listTypeEntriesMap =
			new LinkedHashMap<>();

		objectFields.addAll(
			_getDDMFormObjectFields(
				cmsMigrationContext, ddmFormFields,
				Collections.singletonList(ddmStructure), listTypeEntriesMap,
				listTypeKey));

		_addListTypeDefinitions(
			cmsMigrationContext, listTypeEntriesMap, listTypeKey);

		Map<Locale, String> nameMap = ddmStructure.getNameMap();

		LocalizedValuesUtil.putSiteDefaultValue(
			nameMap, ddmStructure.getName(LocaleUtil.getSiteDefault()));

		objectDefinition = _getOrAddObjectDefinition(
			cmsMigrationContext,
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
			nameMap, "CMSMigrationStructure" + ddmStructure.getStructureId(),
			CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX_DDM_STRUCTURE +
				ddmStructure.getStructureId(),
			objectFields);

		_registerLeftoverRepeatableGroups(
			cmsMigrationContext, ddmFormFields, ddmStructure, objectDefinition);

		_addRepeatableGroups(
			cmsMigrationContext, ddmStructure, 0, listTypeKey, objectDefinition,
			repeatableGroupDDMFormFields);

		cmsMigrationContext.addDDMStructure(ddmStructure);
		cmsMigrationContext.addObjectDefinition(
			JournalArticle.class.getName(), ddmStructure.getStructureId(),
			objectDefinition);

		return objectDefinition;
	}

	public ObjectDefinition getOrAddDLFileEntryTypeObjectDefinition(
			CMSMigrationContext cmsMigrationContext,
			DLFileEntryType dlFileEntryType)
		throws PortalException {

		long fileEntryTypeId = 0;
		Map<Locale, String> nameMap = _getLabelMap("basic-document");

		if (dlFileEntryType != null) {
			fileEntryTypeId = dlFileEntryType.getFileEntryTypeId();

			nameMap = dlFileEntryType.getNameMap();

			LocalizedValuesUtil.putSiteDefaultValue(
				nameMap, dlFileEntryType.getName(LocaleUtil.getSiteDefault()));
		}

		ObjectDefinition objectDefinition =
			cmsMigrationContext.getObjectDefinition(
				DLFileEntry.class.getName(), fileEntryTypeId);

		if (objectDefinition != null) {
			return objectDefinition;
		}

		List<ObjectField> objectFields = new ArrayList<>(
			_getSystemObjectFields());

		objectFields.add(
			_createAttachmentObjectField(
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT,
				_getLabelMap("file"),
				CMSMigrationConstants.OBJECT_FIELD_NAME_FILE));

		if (dlFileEntryType != null) {
			List<DDMStructure> ddmStructures = _getDDMStructures(
				dlFileEntryType);
			Map<ObjectField, List<ListTypeEntry>> listTypeEntriesMap =
				new LinkedHashMap<>();
			String listTypeKey = "DLFileEntryType" + fileEntryTypeId;

			objectFields.addAll(
				_getDDMFormObjectFields(
					cmsMigrationContext, _getLeafDDMFormFields(ddmStructures),
					ddmStructures, listTypeEntriesMap, listTypeKey));

			_addListTypeDefinitions(
				cmsMigrationContext, listTypeEntriesMap, listTypeKey);
		}

		objectDefinition = _getOrAddObjectDefinition(
			cmsMigrationContext,
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES, nameMap,
			"CMSMigrationFileEntryType" + fileEntryTypeId,
			CMSMigrationConstants.
				EXTERNAL_REFERENCE_CODE_PREFIX_DL_FILE_ENTRY_TYPE +
					fileEntryTypeId,
			objectFields);

		cmsMigrationContext.addObjectDefinition(
			DLFileEntry.class.getName(), fileEntryTypeId, objectDefinition);

		return objectDefinition;
	}

	public void planDDMStructureObjectDefinition(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure) {

		if (cmsMigrationContext.hasPlannedObjectDefinition(
				JournalArticle.class.getName(),
				ddmStructure.getStructureId())) {

			return;
		}

		String listTypeKey = String.valueOf(ddmStructure.getStructureId());
		List<DDMFormField> repeatableGroupDDMFormFields = new ArrayList<>();

		_getDDMFormObjectFields(
			cmsMigrationContext,
			_partitionAndReportDDMFormFields(
				cmsMigrationContext, ddmStructure,
				repeatableGroupDDMFormFields),
			Collections.singletonList(ddmStructure), new LinkedHashMap<>(),
			listTypeKey);

		_planRepeatableGroups(
			cmsMigrationContext, ddmStructure, 0, listTypeKey,
			repeatableGroupDDMFormFields);

		cmsMigrationContext.addDDMStructure(ddmStructure);
		cmsMigrationContext.addPlannedObjectDefinition(
			JournalArticle.class.getName(), ddmStructure.getStructureId());
	}

	public void planDLFileEntryTypeObjectDefinition(
			CMSMigrationContext cmsMigrationContext,
			DLFileEntryType dlFileEntryType)
		throws PortalException {

		if ((dlFileEntryType == null) ||
			cmsMigrationContext.hasPlannedObjectDefinition(
				DLFileEntry.class.getName(),
				dlFileEntryType.getFileEntryTypeId())) {

			return;
		}

		List<DDMStructure> ddmStructures = _getDDMStructures(dlFileEntryType);

		_getDDMFormObjectFields(
			cmsMigrationContext, _getLeafDDMFormFields(ddmStructures),
			ddmStructures, new LinkedHashMap<>(),
			"DLFileEntryType" + dlFileEntryType.getFileEntryTypeId());

		cmsMigrationContext.addPlannedObjectDefinition(
			DLFileEntry.class.getName(), dlFileEntryType.getFileEntryTypeId());
	}

	private void _addListTypeDefinitions(
			CMSMigrationContext cmsMigrationContext,
			Map<ObjectField, List<ListTypeEntry>> listTypeEntriesMap,
			String listTypeKey)
		throws PortalException {

		for (Map.Entry<ObjectField, List<ListTypeEntry>> entry :
				listTypeEntriesMap.entrySet()) {

			ObjectField objectField = entry.getKey();

			ListTypeDefinition listTypeDefinition = _getOrAddListTypeDefinition(
				cmsMigrationContext,
				_getListTypeDefinitionExternalReferenceCode(
					listTypeKey, objectField.getName()),
				objectField.getLabelMap(), entry.getValue());

			objectField.setListTypeDefinitionId(
				listTypeDefinition.getListTypeDefinitionId());
		}
	}

	private void _addMissingObjectFields(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition, List<ObjectField> objectFields)
		throws PortalException {

		for (ObjectField objectField : objectFields) {
			ObjectField existingObjectField =
				_objectFieldLocalService.fetchObjectField(
					objectDefinition.getObjectDefinitionId(),
					objectField.getName());

			if (existingObjectField != null) {
				continue;
			}

			_objectFieldLocalService.addCustomObjectField(
				objectField.getExternalReferenceCode(),
				cmsMigrationContext.getUserId(),
				objectField.getListTypeDefinitionId(),
				objectDefinition.getObjectDefinitionId(),
				objectField.getBusinessType(), objectField.getDBType(),
				Collections.emptyMap(), objectField.isIndexed(),
				objectField.isIndexedAsKeyword(),
				objectField.getIndexedLanguageId(), objectField.getLabelMap(),
				objectField.isLocalized(), objectField.getName(),
				objectField.getReadOnly(),
				objectField.getReadOnlyConditionExpression(),
				objectField.isRequired(), objectField.isState(),
				objectField.getObjectFieldSettings());
		}
	}

	private void _addRepeatableGroups(
			CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
			int depth, String listTypeKey, ObjectDefinition objectDefinition,
			List<DDMFormField> repeatableGroupDDMFormFields)
		throws PortalException {

		for (DDMFormField ddmFormField : repeatableGroupDDMFormFields) {
			ObjectField objectField = _objectFieldLocalService.fetchObjectField(
				objectDefinition.getObjectDefinitionId(),
				CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField));

			if (objectField != null) {
				cmsMigrationContext.addLeftoverJSONObjectField(
					objectField,
					StringBundler.concat(
						"the repeatable field ",
						ddmFormField.getFieldReference(), " of the structure ",
						ddmStructure.getStructureKey()));
			}

			List<DDMFormField> nestedRepeatableGroupDDMFormFields =
				new ArrayList<>();

			List<DDMFormField> itemDDMFormFields = _getItemDDMFormFields(
				cmsMigrationContext, ddmFormField, ddmStructure, depth,
				nestedRepeatableGroupDDMFormFields);

			ObjectDefinition repeatableGroupObjectDefinition =
				_getOrAddRepeatableGroupObjectDefinition(
					cmsMigrationContext, ddmFormField, ddmStructure,
					itemDDMFormFields, listTypeKey, objectDefinition);

			_disallowStandaloneObjectEntries(
				cmsMigrationContext, repeatableGroupObjectDefinition);

			cmsMigrationContext.addRepeatableGroupObjectRelationship(
				ddmFormField,
				_getOrAddRepeatableGroupObjectRelationship(
					cmsMigrationContext, ddmFormField, objectDefinition,
					repeatableGroupObjectDefinition));

			_addRepeatableGroups(
				cmsMigrationContext, ddmStructure, depth + 1, listTypeKey,
				repeatableGroupObjectDefinition,
				nestedRepeatableGroupDDMFormFields);
		}
	}

	private ObjectField _createAttachmentObjectField(
		String fileSource, Map<Locale, String> labelMap, String name) {

		ObjectField objectField = _createObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT, labelMap, false,
			name, false);

		List<ObjectFieldSetting> objectFieldSettings = new ArrayList<>();

		objectFieldSettings.add(
			_createObjectFieldSetting(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS,
				StringPool.STAR));
		objectFieldSettings.add(
			_createObjectFieldSetting(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE, fileSource));
		objectFieldSettings.add(
			_createObjectFieldSetting(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE, "0"));

		if (fileSource.equals(
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT)) {

			objectFieldSettings.add(
				_createObjectFieldSetting(
					ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY,
					Boolean.FALSE.toString()));
		}

		objectField.setObjectFieldSettings(objectFieldSettings);

		return objectField;
	}

	private ObjectDefinitionSetting _createObjectDefinitionSetting(
		String name, String value) {

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.createObjectDefinitionSetting(
				0L);

		objectDefinitionSetting.setName(name);
		objectDefinitionSetting.setValue(value);

		return objectDefinitionSetting;
	}

	private ObjectField _createObjectField(
		String businessType, Map<Locale, String> labelMap, boolean localized,
		String name, boolean required) {

		String dbType = CMSMigrationDDMFormFieldUtil.getDBType(businessType);

		String indexedLanguageId = null;

		if (dbType.equals(ObjectFieldConstants.DB_TYPE_CLOB) ||
			dbType.equals(ObjectFieldConstants.DB_TYPE_STRING)) {

			indexedLanguageId = LocaleUtil.toLanguageId(
				LocaleUtil.getSiteDefault());
		}

		ObjectFieldBuilder objectFieldBuilder = new ObjectFieldBuilder();

		return objectFieldBuilder.businessType(
			businessType
		).dbType(
			dbType
		).externalReferenceCode(
			name
		).indexed(
			true
		).indexedAsKeyword(
			false
		).indexedLanguageId(
			indexedLanguageId
		).labelMap(
			labelMap
		).localized(
			localized
		).name(
			name
		).required(
			required
		).build();
	}

	private ObjectFieldSetting _createObjectFieldSetting(
		String name, String value) {

		ObjectFieldSetting objectFieldSetting =
			_objectFieldSettingLocalService.createObjectFieldSetting(0L);

		objectFieldSetting.setName(name);
		objectFieldSetting.setValue(value);

		return objectFieldSetting;
	}

	private void _deleteRepeatableGroup(ObjectRelationship objectRelationship)
		throws PortalException {

		long repeatableGroupObjectDefinitionId =
			objectRelationship.getObjectDefinitionId2();

		for (ObjectRelationship nestedObjectRelationship :
				_objectRelationshipLocalService.getObjectRelationships(
					repeatableGroupObjectDefinitionId, true)) {

			_deleteRepeatableGroup(nestedObjectRelationship);
		}

		if (objectRelationship.isEdge()) {
			objectRelationship =
				_objectRelationshipLocalService.updateObjectRelationship(
					objectRelationship.getExternalReferenceCode(),
					objectRelationship.getObjectRelationshipId(),
					objectRelationship.getParameterObjectFieldId(),
					objectRelationship.getDeletionType(),
					objectRelationship.getDescriptionMap(), false,
					objectRelationship.getLabelMap(), null);
		}

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		_objectDefinitionLocalService.deleteObjectDefinition(
			repeatableGroupObjectDefinitionId);
	}

	private void _disallowStandaloneObjectEntries(
			CMSMigrationContext cmsMigrationContext,
			ObjectDefinition objectDefinition)
		throws PortalException {

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.fetchObjectDefinitionSetting(
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.
					NAME_ALLOW_STANDALONE_OBJECT_ENTRY);

		if (objectDefinitionSetting != null) {
			return;
		}

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			cmsMigrationContext.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ALLOW_STANDALONE_OBJECT_ENTRY,
			Boolean.FALSE.toString());
	}

	private Map<Locale, String> _getAltLabelMap(Map<Locale, String> labelMap) {
		Map<Locale, String> altLabelMap = new HashMap<>();

		for (Map.Entry<Locale, String> entry : labelMap.entrySet()) {
			altLabelMap.put(entry.getKey(), entry.getValue() + " (Alt)");
		}

		return altLabelMap;
	}

	private List<ObjectField> _getDDMFormObjectFields(
		CMSMigrationContext cmsMigrationContext,
		List<DDMFormField> ddmFormFields, List<DDMStructure> ddmStructures,
		Map<ObjectField, List<ListTypeEntry>> listTypeEntriesMap,
		String listTypeKey) {

		List<ObjectField> objectFields = new ArrayList<>();

		Set<String> names = new HashSet<>();

		for (DDMFormField ddmFormField : ddmFormFields) {
			String name = CMSMigrationDDMFormFieldUtil.getObjectFieldName(
				ddmFormField);

			if (!names.add(name)) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Skipped duplicate field ", name, " in ", listTypeKey)
				);

				continue;
			}

			Map<Locale, String> labelMap = _getLabelMap(
				ddmFormField.getLabel(), name);

			String businessType = CMSMigrationDDMFormFieldUtil.getBusinessType(
				ddmFormField);

			if (businessType.equals(
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

				objectFields.add(
					_createAttachmentObjectField(
						ObjectFieldSettingConstants.VALUE_CMS_BASIC_DOCUMENT,
						labelMap, name));

				if (CMSMigrationDDMFormFieldUtil.isTypeImage(ddmFormField)) {
					objectFields.add(
						_createObjectField(
							ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT,
							_getAltLabelMap(labelMap), true,
							CMSMigrationDDMFormFieldUtil.getAltObjectFieldName(
								ddmFormField),
							false));
				}

				continue;
			}

			ObjectField objectField = _createObjectField(
				businessType, labelMap,
				CMSMigrationDDMFormFieldUtil.isLocalized(ddmFormField), name,
				false);

			if (CMSMigrationDDMFormFieldUtil.isOptionsField(ddmFormField)) {
				listTypeEntriesMap.put(
					objectField,
					_getListTypeEntries(
						cmsMigrationContext, ddmFormField, ddmStructures,
						_getListTypeDefinitionExternalReferenceCode(
							listTypeKey, name)));
			}

			objectFields.add(objectField);
		}

		return objectFields;
	}

	private List<DDMStructure> _getDDMStructures(
			DLFileEntryType dlFileEntryType)
		throws PortalException {

		List<DDMStructure> ddmStructures = new ArrayList<>();

		for (com.liferay.dynamic.data.mapping.kernel.DDMStructure
				kernelDDMStructure : dlFileEntryType.getDDMStructures()) {

			ddmStructures.add(
				_ddmStructureLocalService.getDDMStructure(
					kernelDDMStructure.getStructureId()));
		}

		return ddmStructures;
	}

	private List<DDMFormField> _getItemDDMFormFields(
		CMSMigrationContext cmsMigrationContext, DDMFormField ddmFormField,
		DDMStructure ddmStructure, int depth,
		List<DDMFormField> nestedRepeatableGroupDDMFormFields) {

		return _partitionAndReportDDMFormFields(
			cmsMigrationContext, ddmStructure, depth + 1,
			CMSMigrationDDMFormFieldUtil.getLeafDDMFormFields(
				ListUtil.fromArray(
					CMSMigrationDDMFormFieldUtil.getNonrepeatableDDMFormField(
						ddmFormField))),
			nestedRepeatableGroupDDMFormFields);
	}

	private Map<Locale, String> _getLabelMap(
		LocalizedValue localizedValue, String defaultLabel) {

		Map<Locale, String> labelMap = new HashMap<>();

		if (localizedValue != null) {
			for (Map.Entry<Locale, String> entry :
					localizedValue.getValues(
					).entrySet()) {

				if (Validator.isNotNull(entry.getValue())) {
					labelMap.put(entry.getKey(), entry.getValue());
				}
			}
		}

		Locale locale = LocaleUtil.getSiteDefault();

		if (labelMap.containsKey(locale)) {
			return labelMap;
		}

		String label = null;

		if (localizedValue != null) {
			label = localizedValue.getString(locale);
		}

		if (Validator.isNull(label)) {
			label = defaultLabel;
		}

		labelMap.put(locale, label);

		return labelMap;
	}

	private Map<Locale, String> _getLabelMap(String key) {
		return HashMapBuilder.put(
			LocaleUtil.getSiteDefault(),
			_language.get(LocaleUtil.getSiteDefault(), key)
		).build();
	}

	private List<DDMFormField> _getLeafDDMFormFields(
		List<DDMStructure> ddmStructures) {

		List<DDMFormField> ddmFormFields = new ArrayList<>();

		for (DDMStructure ddmStructure : ddmStructures) {
			DDMForm ddmForm = ddmStructure.getFullHierarchyDDMForm();

			ddmFormFields.addAll(ddmForm.getDDMFormFields());
		}

		return CMSMigrationDDMFormFieldUtil.getLeafDDMFormFields(ddmFormFields);
	}

	private String _getListTypeDefinitionExternalReferenceCode(
		String listTypeKey, String objectFieldName) {

		return StringBundler.concat(
			CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX_LIST_TYPE,
			listTypeKey, StringPool.UNDERLINE, objectFieldName);
	}

	private List<ListTypeEntry> _getListTypeEntries(
		CMSMigrationContext cmsMigrationContext, DDMFormField ddmFormField,
		List<DDMStructure> ddmStructures, String externalReferenceCode) {

		List<ListTypeEntry> listTypeEntries = new ArrayList<>();

		DDMFormFieldOptions ddmFormFieldOptions =
			ddmFormField.getDDMFormFieldOptions();

		Set<String> keys = new HashSet<>();

		for (String optionValue : ddmFormFieldOptions.getOptionsValues()) {
			String key = CMSMigrationDDMFormFieldUtil.getListTypeEntryKey(
				optionValue);

			if (!keys.add(key)) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Skipped duplicate option ", optionValue, " in ",
						externalReferenceCode)
				);

				continue;
			}

			listTypeEntries.add(
				ListTypeEntryUtil.createListTypeEntry(
					key,
					_getLabelMap(
						ddmFormFieldOptions.getOptionLabels(optionValue),
						optionValue)));
		}

		for (DDMStructure ddmStructure : ddmStructures) {
			List<DDMStructureVersion> ddmStructureVersions = ListUtil.sort(
				_ddmStructureVersionLocalService.getStructureVersions(
					ddmStructure.getStructureId()),
				new StructureVersionVersionComparator());

			for (DDMStructureVersion ddmStructureVersion :
					ddmStructureVersions) {

				DDMForm ddmForm = ddmStructureVersion.getDDMForm();

				Map<String, DDMFormField> ddmFormFieldsMap =
					ddmForm.getDDMFormFieldsMap(true);

				DDMFormField versionDDMFormField = ddmFormFieldsMap.get(
					ddmFormField.getName());

				if (versionDDMFormField == null) {
					continue;
				}

				DDMFormFieldOptions versionDDMFormFieldOptions =
					versionDDMFormField.getDDMFormFieldOptions();

				for (String optionValue :
						versionDDMFormFieldOptions.getOptionsValues()) {

					String key =
						CMSMigrationDDMFormFieldUtil.getListTypeEntryKey(
							optionValue);

					if (!keys.add(key)) {
						continue;
					}

					listTypeEntries.add(
						ListTypeEntryUtil.createListTypeEntry(
							key,
							_getLabelMap(
								versionDDMFormFieldOptions.getOptionLabels(
									optionValue),
								optionValue)));
				}
			}
		}

		return listTypeEntries;
	}

	private List<ObjectDefinitionSetting> _getObjectDefinitionSettings() {
		return ListUtil.fromArray(
			_createObjectDefinitionSetting(
				ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
				Boolean.TRUE.toString()),
			_createObjectDefinitionSetting(
				ObjectDefinitionSettingConstants.NAME_DOMAIN, "space"));
	}

	private long _getObjectEntriesWithValueCount(ObjectField objectField)
		throws PortalException {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectField.getObjectDefinitionId());

		DynamicObjectDefinitionTable dynamicObjectDefinitionTable =
			DynamicObjectDefinitionTableUtil.getDynamicObjectDefinitionTable(
				Objects.equals(
					objectField.getDBTableName(),
					objectDefinition.getExtensionDBTableName()),
				objectDefinition, _objectFieldLocalService);

		Column<DynamicObjectDefinitionTable, ?> column =
			dynamicObjectDefinitionTable.getColumn(
				objectField.getDBColumnName());

		return _objectEntryLocalService.dslQueryCount(
			DSLQueryFactoryUtil.count(
			).from(
				dynamicObjectDefinitionTable
			).where(
				DSLFunctionFactoryUtil.castClobText(
					(Expression<Clob>)column
				).like(
					"_%"
				)
			));
	}

	private ListTypeDefinition _getOrAddListTypeDefinition(
			CMSMigrationContext cmsMigrationContext,
			String externalReferenceCode, Map<Locale, String> labelMap,
			List<ListTypeEntry> listTypeEntries)
		throws PortalException {

		ListTypeDefinition listTypeDefinition =
			_listTypeDefinitionLocalService.
				fetchListTypeDefinitionByExternalReferenceCode(
					externalReferenceCode, cmsMigrationContext.getCompanyId());

		if (listTypeDefinition == null) {
			return _listTypeDefinitionLocalService.addListTypeDefinition(
				externalReferenceCode, cmsMigrationContext.getUserId(),
				labelMap, false, listTypeEntries,
				cmsMigrationContext.getServiceContext());
		}

		for (ListTypeEntry listTypeEntry : listTypeEntries) {
			ListTypeEntry existingListTypeEntry =
				_listTypeEntryLocalService.fetchListTypeEntry(
					listTypeDefinition.getListTypeDefinitionId(),
					listTypeEntry.getKey());

			if (existingListTypeEntry != null) {
				continue;
			}

			_listTypeEntryLocalService.addListTypeEntry(
				null, cmsMigrationContext.getUserId(),
				listTypeDefinition.getListTypeDefinitionId(),
				listTypeEntry.getKey(), listTypeEntry.getNameMap(),
				listTypeDefinition.isSystem());
		}

		return listTypeDefinition;
	}

	private ObjectDefinition _getOrAddObjectDefinition(
			CMSMigrationContext cmsMigrationContext,
			String objectFolderExternalReferenceCode,
			Map<Locale, String> labelMap, String name,
			String externalReferenceCode, List<ObjectField> objectFields)
		throws PortalException {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					externalReferenceCode, cmsMigrationContext.getCompanyId());

		if (objectDefinition != null) {
			_addMissingObjectFields(
				cmsMigrationContext, objectDefinition, objectFields);

			return objectDefinition;
		}

		ObjectFolder objectFolder =
			_objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				objectFolderExternalReferenceCode,
				cmsMigrationContext.getCompanyId());

		objectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				externalReferenceCode, cmsMigrationContext.getUserId(),
				objectFolder.getObjectFolderId(), null, Collections.emptyMap(),
				true, true, false, true, true, true, true, false, true, null,
				labelMap, name, null, null, labelMap, false,
				ObjectDefinitionConstants.SCOPE_DEPOT,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				_getObjectDefinitionSettings(), objectFields,
				Collections.emptyList(),
				cmsMigrationContext.getServiceContext());

		ObjectField titleObjectField =
			_objectFieldLocalService.fetchObjectField(
				objectDefinition.getObjectDefinitionId(),
				CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE);

		_objectDefinitionLocalService.updateTitleObjectFieldId(
			objectDefinition.getObjectDefinitionId(),
			titleObjectField.getObjectFieldId());

		objectDefinition =
			_objectDefinitionLocalService.publishCustomObjectDefinition(
				cmsMigrationContext.getUserId(),
				objectDefinition.getObjectDefinitionId());

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"object-definitions"
		);

		return objectDefinition;
	}

	private ObjectDefinition _getOrAddRepeatableGroupObjectDefinition(
			CMSMigrationContext cmsMigrationContext, DDMFormField ddmFormField,
			DDMStructure ddmStructure, List<DDMFormField> itemDDMFormFields,
			String listTypeKey, ObjectDefinition objectDefinition)
		throws PortalException {

		Map<ObjectField, List<ListTypeEntry>> listTypeEntriesMap =
			new LinkedHashMap<>();

		List<ObjectField> objectFields = _getDDMFormObjectFields(
			cmsMigrationContext, itemDDMFormFields,
			Collections.singletonList(ddmStructure), listTypeEntriesMap,
			listTypeKey);

		_addListTypeDefinitions(
			cmsMigrationContext, listTypeEntriesMap, listTypeKey);

		String externalReferenceCode =
			CMSMigrationDDMFormFieldUtil.
				getRepeatableGroupExternalReferenceCode(
					ddmFormField, objectDefinition.getExternalReferenceCode());

		ObjectDefinition repeatableGroupObjectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					externalReferenceCode, cmsMigrationContext.getCompanyId());

		if (repeatableGroupObjectDefinition != null) {
			_addMissingObjectFields(
				cmsMigrationContext, repeatableGroupObjectDefinition,
				objectFields);

			return repeatableGroupObjectDefinition;
		}

		ObjectFolder objectFolder =
			_objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_STRUCTURE_REPEATABLE_GROUPS,
				cmsMigrationContext.getCompanyId());

		Map<Locale, String> labelMap = _getLabelMap(
			ddmFormField.getLabel(),
			CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField));

		repeatableGroupObjectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				externalReferenceCode, cmsMigrationContext.getUserId(),
				objectFolder.getObjectFolderId(), null, Collections.emptyMap(),
				true, true, false, true, false, true, true, false, true, null,
				labelMap,
				_getRepeatableGroupObjectDefinitionName(
					cmsMigrationContext, ddmFormField,
					ddmStructure.getStructureId()),
				null, null, labelMap, false,
				ObjectDefinitionConstants.SCOPE_DEPOT,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				ListUtil.fromArray(
					_createObjectDefinitionSetting(
						ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
						Boolean.TRUE.toString())),
				objectFields, Collections.emptyList(),
				cmsMigrationContext.getServiceContext());

		repeatableGroupObjectDefinition =
			_objectDefinitionLocalService.publishCustomObjectDefinition(
				cmsMigrationContext.getUserId(),
				repeatableGroupObjectDefinition.getObjectDefinitionId());

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"object-definitions"
		);

		return repeatableGroupObjectDefinition;
	}

	private ObjectRelationship _getOrAddRepeatableGroupObjectRelationship(
			CMSMigrationContext cmsMigrationContext, DDMFormField ddmFormField,
			ObjectDefinition objectDefinition,
			ObjectDefinition repeatableGroupObjectDefinition)
		throws PortalException {

		String externalReferenceCode =
			CMSMigrationDDMFormFieldUtil.
				getRepeatableGroupExternalReferenceCode(
					ddmFormField, objectDefinition.getExternalReferenceCode());

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.
				fetchObjectRelationshipByExternalReferenceCode(
					externalReferenceCode, cmsMigrationContext.getCompanyId(),
					objectDefinition.getObjectDefinitionId());

		if (objectRelationship != null) {
			return objectRelationship;
		}

		return _objectRelationshipLocalService.addObjectRelationship(
			externalReferenceCode, cmsMigrationContext.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			repeatableGroupObjectDefinition.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			Collections.emptyMap(), true,
			repeatableGroupObjectDefinition.getLabelMap(),
			_getRepeatableGroupObjectRelationshipName(
				ddmFormField, objectDefinition,
				repeatableGroupObjectDefinition),
			false, ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);
	}

	private String _getRepeatableGroupObjectDefinitionName(
		CMSMigrationContext cmsMigrationContext, DDMFormField ddmFormField,
		long structureId) {

		String objectFieldName = StringUtil.upperCaseFirstLetter(
			CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField));

		return _getUniqueName(
			name -> {
				ObjectDefinition objectDefinition =
					_objectDefinitionLocalService.fetchObjectDefinition(
						cmsMigrationContext.getCompanyId(), "C_" + name);

				return objectDefinition != null;
			},
			_NAME_MAX_LENGTH,
			"CMSMigrationGroup" + structureId + objectFieldName);
	}

	private String _getRepeatableGroupObjectRelationshipName(
		DDMFormField ddmFormField, ObjectDefinition objectDefinition,
		ObjectDefinition repeatableGroupObjectDefinition) {

		String pkObjectFieldName = objectDefinition.getPKObjectFieldName();

		String objectFieldName = StringUtil.upperCaseFirstLetter(
			CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField));

		return _getUniqueName(
			name -> {
				for (ObjectDefinition curObjectDefinition :
						ListUtil.fromArray(
							objectDefinition,
							repeatableGroupObjectDefinition)) {

					long objectDefinitionId =
						curObjectDefinition.getObjectDefinitionId();

					ObjectField objectField =
						_objectFieldLocalService.fetchObjectField(
							objectDefinitionId, name);
					ObjectRelationship objectRelationship =
						_objectRelationshipLocalService.
							fetchObjectRelationshipByObjectDefinitionId(
								objectDefinitionId, name);

					if ((objectField != null) || (objectRelationship != null)) {
						return true;
					}
				}

				return false;
			},
			Math.min(
				_NAME_MAX_LENGTH,
				ObjectFieldConstants.DB_COLUMN_NAME_MAX_LENGTH -
					pkObjectFieldName.length() - 3),
			"group" + objectFieldName);
	}

	private List<ObjectField> _getSystemObjectFields() {
		return ListUtil.fromArray(
			_createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT, _getLabelMap("title"),
				true, CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE, true),
			_createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT,
				_getLabelMap("description"), true,
				CMSMigrationConstants.OBJECT_FIELD_NAME_DESCRIPTION, false),
			_createAttachmentObjectField(
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT,
				_getLabelMap("small-image"),
				CMSMigrationConstants.OBJECT_FIELD_NAME_SMALL_IMAGE),
			_createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT,
				_getLabelMap("small-image-url"), false,
				CMSMigrationConstants.OBJECT_FIELD_NAME_SMALL_IMAGE_URL,
				false));
	}

	private String _getUniqueName(
		Predicate<String> usedNamePredicate, int maxLength, String name) {

		if (name.length() > maxLength) {
			name = name.substring(0, maxLength);
		}

		String uniqueName = name;

		for (int i = 1; usedNamePredicate.test(uniqueName); i++) {
			String suffix = String.valueOf(i);

			String prefix = name.substring(
				0, Math.min(name.length(), maxLength - suffix.length()));

			uniqueName = prefix + suffix;
		}

		return uniqueName;
	}

	private List<DDMFormField> _partitionAndReportDDMFormFields(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
		int depth, List<DDMFormField> leafDDMFormFields,
		List<DDMFormField> repeatableGroupDDMFormFields) {

		List<DDMFormField> ddmFormFields = new ArrayList<>();

		for (DDMFormField ddmFormField : leafDDMFormFields) {
			if (!cmsMigrationContext.isMigrateRepeatableFields() ||
				!ddmFormField.isRepeatable()) {

				ddmFormFields.add(ddmFormField);

				continue;
			}

			if (depth >= TreeConstants.MAX_HEIGHT) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Migrated the repeatable field ",
						ddmFormField.getFieldReference(), " of the structure ",
						ddmStructure.getStructureKey(),
						" as JSON because repeatable groups cannot be nested ",
						"more than ", TreeConstants.MAX_HEIGHT, " levels deep")
				);

				ddmFormFields.add(ddmFormField);
			}
			else if (!CMSMigrationDDMFormFieldUtil.
						isRepeatableGroupFieldSupported(ddmFormField)) {

				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"Migrated the repeatable field ",
						ddmFormField.getFieldReference(), " of the structure ",
						ddmStructure.getStructureKey(),
						" as JSON because it contains unsupported field types")
				);

				ddmFormFields.add(ddmFormField);
			}
			else {
				repeatableGroupDDMFormFields.add(ddmFormField);
			}
		}

		return ddmFormFields;
	}

	private List<DDMFormField> _partitionAndReportDDMFormFields(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
		List<DDMFormField> repeatableGroupDDMFormFields) {

		DDMForm ddmForm = ddmStructure.getFullHierarchyDDMForm();

		return _partitionAndReportDDMFormFields(
			cmsMigrationContext, ddmStructure, 0,
			CMSMigrationDDMFormFieldUtil.getLeafDDMFormFields(
				ddmForm.getDDMFormFields()),
			repeatableGroupDDMFormFields);
	}

	private void _planRepeatableGroups(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
		int depth, String listTypeKey,
		List<DDMFormField> repeatableGroupDDMFormFields) {

		for (DDMFormField ddmFormField : repeatableGroupDDMFormFields) {
			List<DDMFormField> nestedRepeatableGroupDDMFormFields =
				new ArrayList<>();

			_getDDMFormObjectFields(
				cmsMigrationContext,
				_getItemDDMFormFields(
					cmsMigrationContext, ddmFormField, ddmStructure, depth,
					nestedRepeatableGroupDDMFormFields),
				Collections.singletonList(ddmStructure), new LinkedHashMap<>(),
				listTypeKey);

			_planRepeatableGroups(
				cmsMigrationContext, ddmStructure, depth + 1, listTypeKey,
				nestedRepeatableGroupDDMFormFields);
		}
	}

	private void _registerLeftoverRepeatableGroups(
		CMSMigrationContext cmsMigrationContext,
		List<DDMFormField> ddmFormFields, DDMStructure ddmStructure,
		ObjectDefinition objectDefinition) {

		for (DDMFormField ddmFormField : ddmFormFields) {
			if (!CMSMigrationDDMFormFieldUtil.isJSONField(ddmFormField)) {
				continue;
			}

			ObjectRelationship objectRelationship =
				_objectRelationshipLocalService.
					fetchObjectRelationshipByExternalReferenceCode(
						CMSMigrationDDMFormFieldUtil.
							getRepeatableGroupExternalReferenceCode(
								ddmFormField,
								objectDefinition.getExternalReferenceCode()),
						cmsMigrationContext.getCompanyId(),
						objectDefinition.getObjectDefinitionId());

			if (objectRelationship != null) {
				cmsMigrationContext.
					addLeftoverRepeatableGroupObjectRelationship(
						ddmFormField, objectRelationship,
						StringBundler.concat(
							"the repeatable field ",
							ddmFormField.getFieldReference(),
							" of the structure ",
							ddmStructure.getStructureKey()));
			}
		}
	}

	private static final int _NAME_MAX_LENGTH = 41;

	private final DDMStructureLocalService _ddmStructureLocalService;
	private final DDMStructureVersionLocalService
		_ddmStructureVersionLocalService;
	private final Language _language;
	private final ListTypeDefinitionLocalService
		_listTypeDefinitionLocalService;
	private final ListTypeEntryLocalService _listTypeEntryLocalService;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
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