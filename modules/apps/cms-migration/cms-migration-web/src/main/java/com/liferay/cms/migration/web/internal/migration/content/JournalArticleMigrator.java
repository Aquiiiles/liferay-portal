/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.content;

import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.entry.AttachmentCopier;
import com.liferay.cms.migration.web.internal.migration.entry.DDMFormValuesConverter;
import com.liferay.cms.migration.web.internal.migration.entry.LocalizedValuesUtil;
import com.liferay.cms.migration.web.internal.migration.entry.ObjectEntryValues;
import com.liferay.cms.migration.web.internal.migration.entry.ObjectEntryWriter;
import com.liferay.cms.migration.web.internal.migration.structure.CMSMigrationDDMFormFieldUtil;
import com.liferay.cms.migration.web.internal.migration.structure.ObjectDefinitionMigrator;
import com.liferay.dynamic.data.mapping.model.DDMFieldAttributeTable;
import com.liferay.dynamic.data.mapping.model.DDMFieldTable;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.Value;
import com.liferay.dynamic.data.mapping.service.DDMFieldLocalService;
import com.liferay.dynamic.data.mapping.storage.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.storage.DDMFormValues;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalArticleResource;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.service.JournalArticleResourceLocalService;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HtmlParserUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Migrates the latest version of every web content article of a site. An
 * article with an approved version migrates that version; an article that was
 * never approved migrates as a draft.
 *
 * @author Lino Alves
 */
public class JournalArticleMigrator {

	public JournalArticleMigrator(
		AttachmentCopier attachmentCopier,
		DDMFieldLocalService ddmFieldLocalService,
		DDMFormValuesConverter ddmFormValuesConverter,
		JournalArticleLocalService journalArticleLocalService,
		JournalArticleResourceLocalService journalArticleResourceLocalService,
		JSONFactory jsonFactory, Language language,
		ObjectDefinitionMigrator objectDefinitionMigrator,
		ObjectEntryLocalService objectEntryLocalService,
		ObjectEntryWriter objectEntryWriter) {

		_attachmentCopier = attachmentCopier;
		_ddmFieldLocalService = ddmFieldLocalService;
		_ddmFormValuesConverter = ddmFormValuesConverter;
		_journalArticleLocalService = journalArticleLocalService;
		_journalArticleResourceLocalService =
			journalArticleResourceLocalService;
		_jsonFactory = jsonFactory;
		_language = language;
		_objectDefinitionMigrator = objectDefinitionMigrator;
		_objectEntryLocalService = objectEntryLocalService;
		_objectEntryWriter = objectEntryWriter;
	}

	public List<JournalArticleResource> getJournalArticleResources(
		CMSMigrationContext cmsMigrationContext) {

		return _journalArticleResourceLocalService.getArticleResources(
			cmsMigrationContext.getSourceGroupId());
	}

	public ObjectEntry migrate(
			CMSMigrationContext cmsMigrationContext, long resourcePrimKey)
		throws PortalException {

		ObjectEntry objectEntry = cmsMigrationContext.getObjectEntry(
			JournalArticle.class.getName(), resourcePrimKey);

		if (objectEntry != null) {
			return objectEntry;
		}

		JournalArticle journalArticle = _fetchJournalArticle(resourcePrimKey);

		if (journalArticle == null) {
			return null;
		}

		boolean approved = journalArticle.isApproved();

		DDMStructure ddmStructure = journalArticle.getDDMStructure();

		ObjectDefinition objectDefinition =
			_objectDefinitionMigrator.getOrAddDDMStructureObjectDefinition(
				cmsMigrationContext, ddmStructure);

		String externalReferenceCode =
			CMSMigrationConstants.
				EXTERNAL_REFERENCE_CODE_PREFIX_JOURNAL_ARTICLE +
					resourcePrimKey;

		objectEntry = _objectEntryWriter.fetchRestoredObjectEntry(
			cmsMigrationContext, externalReferenceCode, objectDefinition);

		long objectEntryFolderId = _getObjectEntryFolderId(
			cmsMigrationContext, journalArticle);

		Date modifiedDate = journalArticle.getModifiedDate();

		if (cmsMigrationContext.isSkipUnchangedEntries() &&
			_objectEntryWriter.isUnchangedObjectEntry(
				approved, JournalArticle.class.getName(), resourcePrimKey,
				modifiedDate, objectDefinition, objectEntry,
				objectEntryFolderId) &&
			_hasUnchangedRepeatableFieldStorage(
				cmsMigrationContext, ddmStructure, objectEntry)) {

			_objectEntryWriter.registerUnchangedObjectEntry(
				JournalArticle.class.getName(), resourcePrimKey,
				cmsMigrationContext, objectEntry);

			return objectEntry;
		}

		ObjectEntryValues objectEntryValues =
			_ddmFormValuesConverter.getObjectEntryValues(
				cmsMigrationContext, _getDDMFormValues(journalArticle),
				objectDefinition.getObjectDefinitionId());

		Map<String, Serializable> values = objectEntryValues.getValues();

		Map<Locale, String> descriptionMap = new HashMap<>();
		Map<Locale, String> titleMap = new HashMap<>();

		for (String languageId :
				_journalArticleLocalService.getArticleLocalizationLanguageIds(
					journalArticle.getCompanyId(), journalArticle.getId())) {

			Locale locale = LocaleUtil.fromLanguageId(languageId, false);

			descriptionMap.put(
				locale, journalArticle.getDescription(languageId, false));
			titleMap.put(locale, journalArticle.getTitle(languageId, false));
		}

		values.put(
			CMSMigrationConstants.OBJECT_FIELD_NAME_DESCRIPTION + "_i18n",
			LocalizedValuesUtil.toValues(
				descriptionMap, HtmlParserUtil::extractText));
		values.put(
			CMSMigrationConstants.OBJECT_FIELD_NAME_TITLE + "_i18n",
			LocalizedValuesUtil.toValues(
				titleMap, value -> _truncateTitle(cmsMigrationContext, value)));

		_putSmallImageValues(
			cmsMigrationContext, externalReferenceCode, journalArticle,
			objectDefinition, values);

		Date expirationDate = journalArticle.getExpirationDate();

		if ((expirationDate != null) && expirationDate.after(new Date())) {
			values.put("expirationDate", expirationDate);
		}

		objectEntry = _objectEntryWriter.write(
			cmsMigrationContext, JournalArticle.class.getName(),
			resourcePrimKey, objectDefinition, objectEntryFolderId,
			externalReferenceCode, journalArticle.getUserId(),
			journalArticle.getDefaultLanguageId(), values,
			LocalizedValuesUtil.toLanguageIdMap(
				journalArticle.getFriendlyURLMap()),
			journalArticle.getCreateDate(), modifiedDate, approved);

		boolean wroteRepeatableGroupItems = _writeRepeatableGroupItems(
			approved, cmsMigrationContext, modifiedDate, objectEntry,
			objectEntryValues);

		boolean deletedRepeatableGroupItems =
			_deleteLeftoverRepeatableGroupItems(
				cmsMigrationContext, ddmStructure, objectEntry);

		if (wroteRepeatableGroupItems || deletedRepeatableGroupItems) {
			objectEntry = _objectEntryLocalService.getObjectEntry(
				objectEntry.getObjectEntryId());

			objectEntry.setModifiedDate(modifiedDate);

			objectEntry = _objectEntryLocalService.updateObjectEntry(
				objectEntry);
		}

		cmsMigrationContext.addObjectEntry(
			JournalArticle.class.getName(), resourcePrimKey, objectEntry);

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			CMSMigrationConstants.PHASE_JOURNAL_ARTICLES
		);

		return objectEntry;
	}

	public void migrateAll(CMSMigrationContext cmsMigrationContext) {
		_forEachJournalArticleResource(
			cmsMigrationContext,
			resourcePrimKey -> migrate(cmsMigrationContext, resourcePrimKey));
	}

	public void planAll(CMSMigrationContext cmsMigrationContext) {
		_forEachJournalArticleResource(
			cmsMigrationContext,
			resourcePrimKey -> _plan(cmsMigrationContext, resourcePrimKey));
	}

	private void _addLocalizedValues(
		Map<String, Map<String, String>> attributesMap,
		List<DDMFormFieldValue> ddmFormFieldValues,
		List<String> unavailableLanguageIds) {

		for (DDMFormFieldValue ddmFormFieldValue : ddmFormFieldValues) {
			Value value = ddmFormFieldValue.getValue();

			if ((value != null) && value.isLocalized()) {
				for (String languageId : unavailableLanguageIds) {
					Map<String, String> attributes = attributesMap.get(
						ddmFormFieldValue.getInstanceId() + StringPool.POUND +
							languageId);

					if (attributes != null) {
						value.addString(
							LocaleUtil.fromLanguageId(languageId, false),
							_getValueString(attributes));
					}
				}
			}

			_addLocalizedValues(
				attributesMap, ddmFormFieldValue.getNestedDDMFormFieldValues(),
				unavailableLanguageIds);
		}
	}

	private boolean _deleteLeftoverRepeatableGroupItems(
			CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
			ObjectEntry objectEntry)
		throws PortalException {

		boolean deletedRepeatableGroupItems = false;

		DDMForm ddmForm = ddmStructure.getFullHierarchyDDMForm();

		for (DDMFormField ddmFormField :
				CMSMigrationDDMFormFieldUtil.getLeafDDMFormFields(
					ddmForm.getDDMFormFields())) {

			ObjectRelationship objectRelationship =
				cmsMigrationContext.
					getLeftoverRepeatableGroupObjectRelationship(
						ddmFormField, objectEntry.getObjectDefinitionId());

			if (objectRelationship != null) {
				_objectEntryWriter.deleteRepeatableGroupItems(
					cmsMigrationContext, ddmFormField, objectEntry,
					objectRelationship);

				deletedRepeatableGroupItems = true;
			}
		}

		return deletedRepeatableGroupItems;
	}

	private JournalArticle _fetchJournalArticle(long resourcePrimKey) {
		JournalArticle journalArticle =
			_journalArticleLocalService.fetchLatestArticle(
				resourcePrimKey, WorkflowConstants.STATUS_APPROVED);

		if (journalArticle == null) {
			journalArticle = _journalArticleLocalService.fetchLatestArticle(
				resourcePrimKey, WorkflowConstants.STATUS_ANY);
		}

		if ((journalArticle == null) || journalArticle.isInTrash() ||
			(journalArticle.getClassNameId() !=
				JournalArticleConstants.CLASS_NAME_ID_DEFAULT)) {

			return null;
		}

		return journalArticle;
	}

	private void _forEachJournalArticleResource(
		CMSMigrationContext cmsMigrationContext,
		UnsafeConsumer<Long, Exception> unsafeConsumer) {

		for (JournalArticleResource journalArticleResource :
				getJournalArticleResources(cmsMigrationContext)) {

			cmsMigrationContext.sendStatus(
				journalArticleResource.getArticleId());

			try {
				unsafeConsumer.accept(
					journalArticleResource.getResourcePrimKey());
			}
			catch (Exception exception) {
				cmsMigrationContext.getCMSMigrationReport(
				).addError(
					StringBundler.concat(
						"Unable to migrate the web content ",
						journalArticleResource.getArticleId(), ": ",
						exception.getMessage())
				);
			}
		}
	}

	private DDMFormValues _getDDMFormValues(JournalArticle journalArticle) {
		DDMFormValues ddmFormValues = journalArticle.getDDMFormValues();

		if (ddmFormValues == null) {
			DDMStructure ddmStructure = journalArticle.getDDMStructure();

			ddmFormValues = new DDMFormValues(
				ddmStructure.getFullHierarchyDDMForm());

			ddmFormValues.setDefaultLocale(
				LocaleUtil.fromLanguageId(
					journalArticle.getDefaultLanguageId()));

			return ddmFormValues;
		}

		List<String> unavailableLanguageIds = new ArrayList<>();

		for (String languageId : journalArticle.getAvailableLanguageIds()) {
			if (!_language.isAvailableLocale(languageId)) {
				unavailableLanguageIds.add(languageId);
			}
		}

		if (unavailableLanguageIds.isEmpty()) {
			return ddmFormValues;
		}

		Map<String, Map<String, String>> attributesMap = new HashMap<>();

		for (Object[] columns :
				_ddmFieldLocalService.<List<Object[]>>dslQuery(
					DSLQueryFactoryUtil.select(
						DDMFieldTable.INSTANCE.instanceId,
						DDMFieldAttributeTable.INSTANCE.languageId,
						DDMFieldAttributeTable.INSTANCE.attributeName,
						DDMFieldAttributeTable.INSTANCE.largeAttributeValue,
						DDMFieldAttributeTable.INSTANCE.smallAttributeValue
					).from(
						DDMFieldTable.INSTANCE
					).innerJoinON(
						DDMFieldAttributeTable.INSTANCE,
						DDMFieldAttributeTable.INSTANCE.fieldId.eq(
							DDMFieldTable.INSTANCE.fieldId)
					).where(
						DDMFieldTable.INSTANCE.storageId.eq(
							journalArticle.getId()
						).and(
							DDMFieldAttributeTable.INSTANCE.languageId.in(
								unavailableLanguageIds.toArray(new String[0]))
						)
					))) {

			String attributeValue = GetterUtil.getString(columns[3]);

			if (Validator.isBlank(attributeValue)) {
				attributeValue = GetterUtil.getString(columns[4]);
			}

			Map<String, String> attributes = attributesMap.computeIfAbsent(
				GetterUtil.getString(columns[0]) + StringPool.POUND +
					GetterUtil.getString(columns[1]),
				attributesKey -> new HashMap<>());

			attributes.put(GetterUtil.getString(columns[2]), attributeValue);
		}

		_addLocalizedValues(
			attributesMap, ddmFormValues.getDDMFormFieldValues(),
			unavailableLanguageIds);

		return ddmFormValues;
	}

	private long _getObjectEntryFolderId(
		CMSMigrationContext cmsMigrationContext,
		JournalArticle journalArticle) {

		long objectEntryFolderId = cmsMigrationContext.getObjectEntryFolderId(
			JournalFolder.class.getName(), journalArticle.getFolderId());

		if (objectEntryFolderId == 0) {
			objectEntryFolderId = cmsMigrationContext.getObjectEntryFolderId(
				JournalFolder.class.getName(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		}

		return objectEntryFolderId;
	}

	private String _getValueString(Map<String, String> attributes) {
		if ((attributes.size() == 1) &&
			attributes.containsKey(StringPool.BLANK)) {

			return attributes.get(StringPool.BLANK);
		}

		JSONObject jsonObject = _jsonFactory.createJSONObject();

		for (Map.Entry<String, String> entry : attributes.entrySet()) {
			jsonObject.put(
				entry.getKey(),
				_jsonFactory.looseDeserialize(entry.getValue()));
		}

		return jsonObject.toString();
	}

	private boolean _hasUnchangedRepeatableFieldStorage(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
		ObjectEntry objectEntry) {

		DDMForm ddmForm = ddmStructure.getFullHierarchyDDMForm();

		Map<String, Serializable> values = objectEntry.getValues();

		for (DDMFormField ddmFormField :
				CMSMigrationDDMFormFieldUtil.getLeafDDMFormFields(
					ddmForm.getDDMFormFields())) {

			if (!CMSMigrationDDMFormFieldUtil.isJSONField(ddmFormField)) {
				continue;
			}

			String json = GetterUtil.getString(
				values.get(
					CMSMigrationDDMFormFieldUtil.getObjectFieldName(
						ddmFormField)));

			boolean jsonArray = false;

			if (Validator.isNotNull(json) && JSONUtil.isJSONArray(json)) {
				jsonArray = true;
			}

			ObjectRelationship objectRelationship =
				cmsMigrationContext.getRepeatableGroupObjectRelationship(
					ddmFormField, objectEntry.getObjectDefinitionId());

			if ((objectRelationship == null) != jsonArray) {
				return false;
			}
		}

		return true;
	}

	private void _plan(
			CMSMigrationContext cmsMigrationContext, long resourcePrimKey)
		throws PortalException {

		JournalArticle journalArticle = _fetchJournalArticle(resourcePrimKey);

		if (journalArticle == null) {
			return;
		}

		_objectDefinitionMigrator.planDDMStructureObjectDefinition(
			cmsMigrationContext, journalArticle.getDDMStructure());
	}

	private void _putSmallImageValues(
		CMSMigrationContext cmsMigrationContext, String externalReferenceCode,
		JournalArticle journalArticle, ObjectDefinition objectDefinition,
		Map<String, Serializable> values) {

		int smallImageSource = journalArticle.getSmallImageSource();

		long fileEntryId = 0;

		if (smallImageSource ==
				JournalArticleConstants.
					SMALL_IMAGE_SOURCE_DOCUMENTS_AND_MEDIA) {

			fileEntryId = _attachmentCopier.copy(
				cmsMigrationContext, objectDefinition,
				CMSMigrationConstants.OBJECT_FIELD_NAME_SMALL_IMAGE,
				externalReferenceCode + "_SMALL_IMAGE",
				journalArticle.getSmallImageId());
		}
		else if (smallImageSource ==
					JournalArticleConstants.SMALL_IMAGE_SOURCE_URL) {

			if (Validator.isNotNull(journalArticle.getSmallImageURL())) {
				_objectEntryWriter.putSmallImageURL(
					cmsMigrationContext, externalReferenceCode,
					objectDefinition, journalArticle.getSmallImageURL(),
					values);
			}
		}
		else if (smallImageSource ==
					JournalArticleConstants.SMALL_IMAGE_SOURCE_USER_COMPUTER) {

			fileEntryId = _attachmentCopier.copyImage(
				cmsMigrationContext, objectDefinition,
				CMSMigrationConstants.OBJECT_FIELD_NAME_SMALL_IMAGE,
				externalReferenceCode + "_SMALL_IMAGE",
				journalArticle.getSmallImageId());
		}

		if (fileEntryId > 0) {
			values.put(
				CMSMigrationConstants.OBJECT_FIELD_NAME_SMALL_IMAGE,
				fileEntryId);
		}
	}

	private String _truncateTitle(
		CMSMigrationContext cmsMigrationContext, String title) {

		if (title.length() > _TITLE_MAX_LENGTH) {
			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				"Truncated the title of the web content " + title
			);
		}

		return LocalizedValuesUtil.truncate(title, _TITLE_MAX_LENGTH);
	}

	private boolean _writeRepeatableGroupItems(
			boolean approved, CMSMigrationContext cmsMigrationContext,
			Date modifiedDate, ObjectEntry objectEntry,
			ObjectEntryValues objectEntryValues)
		throws PortalException {

		Map<DDMFormField, List<ObjectEntryValues>> repeatableGroupItemsMap =
			objectEntryValues.getRepeatableGroupItemsMap();

		if (repeatableGroupItemsMap.isEmpty()) {
			return false;
		}

		for (Map.Entry<DDMFormField, List<ObjectEntryValues>> entry :
				repeatableGroupItemsMap.entrySet()) {

			List<ObjectEntryValues> itemObjectEntryValuesList =
				entry.getValue();

			List<ObjectEntry> itemObjectEntries =
				_objectEntryWriter.writeRepeatableGroupItems(
					approved, cmsMigrationContext, entry.getKey(),
					itemObjectEntryValuesList, modifiedDate, objectEntry);

			for (int i = 0; i < itemObjectEntries.size(); i++) {
				_writeRepeatableGroupItems(
					approved, cmsMigrationContext, modifiedDate,
					itemObjectEntries.get(i), itemObjectEntryValuesList.get(i));
			}
		}

		return true;
	}

	private static final int _TITLE_MAX_LENGTH = 280;

	private final AttachmentCopier _attachmentCopier;
	private final DDMFieldLocalService _ddmFieldLocalService;
	private final DDMFormValuesConverter _ddmFormValuesConverter;
	private final JournalArticleLocalService _journalArticleLocalService;
	private final JournalArticleResourceLocalService
		_journalArticleResourceLocalService;
	private final JSONFactory _jsonFactory;
	private final Language _language;
	private final ObjectDefinitionMigrator _objectDefinitionMigrator;
	private final ObjectEntryLocalService _objectEntryLocalService;
	private final ObjectEntryWriter _objectEntryWriter;

}