/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.template;

import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.migration.entry.LocalizedValuesUtil;
import com.liferay.cms.migration.web.internal.migration.reference.InfoItemReferenceMapper;
import com.liferay.cms.migration.web.internal.migration.reference.JournalArticleTagRewriter;
import com.liferay.cms.migration.web.internal.migration.reference.JournalTemplateScriptRewriter;
import com.liferay.cms.migration.web.internal.migration.reference.RepeatableGroup;
import com.liferay.dynamic.data.mapping.constants.DDMTemplateConstants;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.util.JournalDefaultTemplateProvider;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.template.TemplateConstants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.template.model.TemplateEntry;
import com.liferay.template.service.TemplateEntryLocalService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the Web Content templates of every migrated structure into
 * information templates of the object definition that replaces the
 * structure. The original FreeMarker code is kept; a generated preamble gives
 * it the variables that Web Content templates expect.
 *
 * @author Lino Alves
 */
public class JournalTemplateMigrator {

	public JournalTemplateMigrator(
		DDMTemplateLocalService ddmTemplateLocalService,
		InfoItemReferenceMapper infoItemReferenceMapper,
		JournalDefaultTemplateProvider journalDefaultTemplateProvider,
		JournalTemplateScriptRewriter journalTemplateScriptRewriter,
		ObjectDefinitionLocalService objectDefinitionLocalService,
		Portal portal, TemplateEntryLocalService templateEntryLocalService) {

		_ddmTemplateLocalService = ddmTemplateLocalService;
		_infoItemReferenceMapper = infoItemReferenceMapper;
		_journalDefaultTemplateProvider = journalDefaultTemplateProvider;
		_journalTemplateScriptRewriter = journalTemplateScriptRewriter;
		_objectDefinitionLocalService = objectDefinitionLocalService;
		_portal = portal;
		_templateEntryLocalService = templateEntryLocalService;
	}

	public long getDefaultTemplateEntryId(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure) {

		Long templateEntryId = _defaultTemplateEntryIds.get(
			ddmStructure.getStructureId());

		if (templateEntryId != null) {
			return templateEntryId;
		}

		templateEntryId = 0L;

		ObjectDefinition objectDefinition =
			cmsMigrationContext.getObjectDefinition(
				JournalArticle.class.getName(), ddmStructure.getStructureId());

		if (objectDefinition != null) {
			try {
				templateEntryId = _addDefaultTemplateEntry(
					cmsMigrationContext, ddmStructure, objectDefinition);
			}
			catch (Exception exception) {
				cmsMigrationContext.getCMSMigrationReport(
				).addError(
					StringBundler.concat(
						"Unable to migrate the default template of the ",
						"structure ", ddmStructure.getStructureKey(), ": ",
						exception.getMessage())
				);
			}
		}

		_defaultTemplateEntryIds.put(
			ddmStructure.getStructureId(), templateEntryId);

		return templateEntryId;
	}

	public void migrate(CMSMigrationContext cmsMigrationContext) {
		for (DDMStructure ddmStructure :
				new ArrayList<>(cmsMigrationContext.getDDMStructures())) {

			migrate(cmsMigrationContext, ddmStructure);
		}

		updateTemplateEntryIds(cmsMigrationContext);
	}

	/**
	 * Migrates the templates of one structure, unless they were already
	 * migrated. References to a structure that has no content, such as its
	 * display page templates, register the structure after the templates
	 * phase, so they call this method to migrate its templates on demand.
	 */
	public void migrate(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure) {

		ObjectDefinition objectDefinition =
			cmsMigrationContext.getObjectDefinition(
				JournalArticle.class.getName(), ddmStructure.getStructureId());

		if ((objectDefinition == null) ||
			!cmsMigrationContext.addTemplateDDMStructureId(
				ddmStructure.getStructureId())) {

			return;
		}

		List<DDMTemplate> ddmTemplates = Collections.emptyList();

		try {
			ddmTemplates = _ddmTemplateLocalService.getTemplates(
				cmsMigrationContext.getSourceGroupId(),
				_portal.getClassNameId(DDMStructure.class),
				ddmStructure.getStructureId(), true);
		}
		catch (PortalException portalException) {
			cmsMigrationContext.getCMSMigrationReport(
			).addError(
				StringBundler.concat(
					"Unable to get the templates of the structure ",
					ddmStructure.getStructureKey(), ": ",
					portalException.getMessage())
			);
		}

		for (DDMTemplate ddmTemplate : ddmTemplates) {
			cmsMigrationContext.sendStatus(ddmTemplate.getTemplateKey());

			try {
				_migrate(
					cmsMigrationContext, ddmStructure, ddmTemplate,
					objectDefinition);
			}
			catch (Exception exception) {
				cmsMigrationContext.getCMSMigrationReport(
				).addError(
					StringBundler.concat(
						"Unable to migrate the template ",
						CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate), ": ",
						exception.getMessage())
				);
			}
		}

		for (TemplateEntry templateEntry :
				_templateEntryLocalService.getTemplateEntries(
					cmsMigrationContext.getSourceGroupId(),
					JournalArticle.class.getName(),
					String.valueOf(ddmStructure.getStructureId()),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)) {

			try {
				_migrateInformationTemplate(
					cmsMigrationContext, ddmStructure, objectDefinition,
					templateEntry);
			}
			catch (Exception exception) {
				cmsMigrationContext.getCMSMigrationReport(
				).addError(
					StringBundler.concat(
						"Unable to migrate the information template ",
						templateEntry.getTemplateEntryId(), ": ",
						exception.getMessage())
				);
			}
		}
	}

	public void updateTemplateEntryIds(
		CMSMigrationContext cmsMigrationContext) {

		for (Map.Entry<Long, String> entry : _scripts.entrySet()) {
			try {
				DDMTemplate ddmTemplate =
					_ddmTemplateLocalService.getDDMTemplate(entry.getKey());

				String script = _journalArticleTagRewriter.setTemplateEntryIds(
					cmsMigrationContext.getDefaultTemplateEntryIds(),
					entry.getValue(),
					cmsMigrationContext.getTemplateEntryIds());

				if (script.equals(ddmTemplate.getScript())) {
					continue;
				}

				_ddmTemplateLocalService.updateTemplate(
					cmsMigrationContext.getUserId(),
					ddmTemplate.getTemplateId(), ddmTemplate.getClassPK(),
					ddmTemplate.getNameMap(), ddmTemplate.getDescriptionMap(),
					ddmTemplate.getType(), ddmTemplate.getMode(),
					ddmTemplate.getLanguage(), script,
					ddmTemplate.isCacheable(),
					cmsMigrationContext.getServiceContext());
			}
			catch (PortalException portalException) {
				cmsMigrationContext.getCMSMigrationReport(
				).addError(
					StringBundler.concat(
						"Unable to update the template ", entry.getKey(), ": ",
						portalException.getMessage())
				);
			}
		}
	}

	private long _addDefaultTemplateEntry(
			CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
			ObjectDefinition objectDefinition)
		throws Exception {

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.createDDMTemplate(0);

		ddmTemplate.setGroupId(ddmStructure.getGroupId());
		ddmTemplate.setTemplateKey(StringPool.BLANK);
		ddmTemplate.setNameMap(ddmStructure.getNameMap());
		ddmTemplate.setDescriptionMap(ddmStructure.getDescriptionMap());
		ddmTemplate.setLanguage(_journalDefaultTemplateProvider.getLanguage());
		ddmTemplate.setScript(
			_journalDefaultTemplateProvider.getScript(
				ddmStructure.getStructureId()));
		ddmTemplate.setCacheable(_journalDefaultTemplateProvider.isCacheable());

		TemplateEntry templateEntry = _addOrUpdateTemplateEntry(
			cmsMigrationContext, ddmTemplate,
			CMSMigrationConstants.
				EXTERNAL_REFERENCE_CODE_PREFIX_DEFAULT_DDM_TEMPLATE +
					ddmStructure.getStructureId(),
			objectDefinition,
			_getScript(
				cmsMigrationContext, ddmStructure, ddmTemplate,
				objectDefinition));

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			CMSMigrationConstants.PHASE_TEMPLATES
		);

		return templateEntry.getTemplateEntryId();
	}

	private TemplateEntry _addOrUpdateTemplateEntry(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String script)
		throws PortalException {

		Map<Locale, String> nameMap = ddmTemplate.getNameMap();

		LocalizedValuesUtil.putSiteDefaultValue(
			nameMap, ddmTemplate.getName(LocaleUtil.getSiteDefault()));

		TemplateEntry templateEntry =
			_templateEntryLocalService.
				fetchTemplateEntryByExternalReferenceCode(
					externalReferenceCode,
					cmsMigrationContext.getSourceGroupId());

		if (templateEntry != null) {
			DDMTemplate infoDDMTemplate =
				_ddmTemplateLocalService.getDDMTemplate(
					templateEntry.getDDMTemplateId());

			_ddmTemplateLocalService.updateTemplate(
				cmsMigrationContext.getUserId(),
				infoDDMTemplate.getTemplateId(), infoDDMTemplate.getClassPK(),
				nameMap, ddmTemplate.getDescriptionMap(),
				DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
				TemplateConstants.LANG_TYPE_FTL, script,
				ddmTemplate.isCacheable(),
				cmsMigrationContext.getServiceContext());

			return templateEntry;
		}

		long templateEntryClassNameId = _portal.getClassNameId(
			TemplateEntry.class);

		DDMTemplate infoDDMTemplate = _ddmTemplateLocalService.addTemplate(
			externalReferenceCode, cmsMigrationContext.getUserId(),
			cmsMigrationContext.getSourceGroupId(), templateEntryClassNameId, 0,
			templateEntryClassNameId, nameMap, ddmTemplate.getDescriptionMap(),
			DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
			TemplateConstants.LANG_TYPE_FTL, script,
			cmsMigrationContext.getServiceContext());

		return _templateEntryLocalService.addTemplateEntry(
			externalReferenceCode, cmsMigrationContext.getUserId(),
			cmsMigrationContext.getSourceGroupId(),
			infoDDMTemplate.getTemplateId(), objectDefinition.getClassName(),
			StringPool.BLANK, cmsMigrationContext.getServiceContext());
	}

	private String _getInformationTemplateScript(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
		DDMTemplate ddmTemplate, ObjectDefinition objectDefinition) {

		String script = _replaceInformationTemplateVariables(
			cmsMigrationContext, ddmStructure, ddmTemplate, objectDefinition,
			_informationTemplateQuotedVariablePattern, ddmTemplate.getScript());

		script = _replaceInformationTemplateVariables(
			cmsMigrationContext, ddmStructure, ddmTemplate, objectDefinition,
			_informationTemplateVariablePattern, script);

		return StringBundler.concat(
			"<#-- Generated by the CMS migration from the information ",
			"template ", ddmTemplate.getTemplateKey(), ". -->\n", script);
	}

	private RepeatableGroup _getRepeatableGroup(
		CMSMigrationContext cmsMigrationContext, DDMFormField ddmFormField,
		long objectDefinitionId) {

		ObjectRelationship objectRelationship =
			cmsMigrationContext.getRepeatableGroupObjectRelationship(
				ddmFormField, objectDefinitionId);

		if (objectRelationship == null) {
			return null;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				objectDefinitionId);

		if (objectDefinition == null) {
			return null;
		}

		return new RepeatableGroup(
			objectRelationship.getObjectDefinitionId2(),
			objectRelationship.getName(),
			objectDefinition.getRESTContextPath());
	}

	private String _getScript(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
		DDMTemplate ddmTemplate, ObjectDefinition objectDefinition) {

		long ddmStructureClassNameId = _portal.getClassNameId(
			DDMStructure.class);

		JournalTemplateScriptRewriter.Result result =
			_journalTemplateScriptRewriter.rewrite(
				ddmStructure.getFullHierarchyDDMForm(),
				HashMapBuilder.put(
					"article_group_id",
					String.valueOf(cmsMigrationContext.getDepotGroupId())
				).put(
					"class_name_id", String.valueOf(ddmStructureClassNameId)
				).put(
					"ddm_structure_id",
					String.valueOf(ddmStructure.getStructureId())
				).put(
					"ddm_structure_key", ddmStructure.getStructureKey()
				).put(
					"ddm_template_id",
					String.valueOf(ddmTemplate.getTemplateId())
				).put(
					"ddm_template_key", ddmTemplate.getTemplateKey()
				).build(),
				objectDefinition.getClassName(),
				objectDefinition.getObjectDefinitionId(),
				(ddmFormField, objectDefinitionId) -> _getRepeatableGroup(
					cmsMigrationContext, ddmFormField, objectDefinitionId),
				ddmTemplate.getScript(),
				StringBundler.concat(
					TemplateConstants.TEMPLATE_SEPARATOR, StringPool.SLASH,
					cmsMigrationContext.getCompanyId(), StringPool.SLASH,
					ddmTemplate.getGroupId(), StringPool.SLASH,
					ddmStructureClassNameId));

		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();

		Set<String> changedVariableNames = result.getChangedVariableNames();

		if (SetUtil.isNotEmpty(changedVariableNames)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					"The template ",
					CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate),
					" reads ",
					StringUtil.merge(
						changedVariableNames, StringPool.COMMA_AND_SPACE),
					", which returns a different value for object entries, so ",
					"it must be reviewed"));
		}

		Set<String> unsupportedReferences = result.getUnsupportedReferences();

		if (SetUtil.isNotEmpty(unsupportedReferences)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					"The template ",
					CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate),
					" references ",
					StringUtil.merge(
						unsupportedReferences, StringPool.COMMA_AND_SPACE),
					", which cannot be rewritten, so it must be adapted to ",
					"object entries"));
		}

		Set<String> unsupportedServiceCalls =
			result.getUnsupportedServiceCalls();

		if (SetUtil.isNotEmpty(unsupportedServiceCalls)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					"The template ",
					CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate),
					" calls ",
					StringUtil.merge(
						unsupportedServiceCalls, StringPool.COMMA_AND_SPACE),
					", which has no replacement for object entries, so it ",
					"must be adapted to object entries"));
		}

		Set<String> customServiceClassNames =
			result.getCustomServiceClassNames();

		if (SetUtil.isNotEmpty(customServiceClassNames)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					"The template ",
					CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate),
					" uses the custom service ",
					StringUtil.merge(
						customServiceClassNames, StringPool.COMMA_AND_SPACE),
					", so it must be reviewed"));
		}

		String templateDescription = "template " + ddmTemplate.getTemplateKey();

		if (Validator.isNull(ddmTemplate.getTemplateKey())) {
			templateDescription =
				"default template of the structure " +
					ddmStructure.getStructureKey();
		}

		return StringBundler.concat(
			"<#-- Generated by the CMS migration from the Web Content ",
			templateDescription,
			". -->\n<div class=\"journal-content-article\">",
			result.getScript(), "</div>");
	}

	private void _migrate(
			CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
			DDMTemplate ddmTemplate, ObjectDefinition objectDefinition)
		throws PortalException {

		if (!CMSMigrationDDMTemplateUtil.isFreeMarker(ddmTemplate)) {
			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					"Skipped the template ",
					CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate),
					" because only FreeMarker templates can be migrated")
			);

			return;
		}

		String script = _getScript(
			cmsMigrationContext, ddmStructure, ddmTemplate, objectDefinition);

		String newScript = _journalArticleTagRewriter.setTemplateEntryIds(
			cmsMigrationContext.getDefaultTemplateEntryIds(), script,
			cmsMigrationContext.getTemplateEntryIds());

		TemplateEntry templateEntry = _addOrUpdateTemplateEntry(
			cmsMigrationContext, ddmTemplate,
			CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX_DDM_TEMPLATE +
				ddmTemplate.getTemplateId(),
			objectDefinition, newScript);

		if (!script.equals(newScript)) {
			_scripts.put(templateEntry.getDDMTemplateId(), script);
		}

		cmsMigrationContext.addDefaultTemplateEntryId(
			objectDefinition.getObjectDefinitionId(),
			templateEntry.getTemplateEntryId());
		cmsMigrationContext.addTemplateEntryId(
			ddmStructure.getStructureId(), ddmTemplate.getTemplateKey(),
			templateEntry.getTemplateEntryId());

		Map<Locale, String> nameMap = ddmTemplate.getNameMap();

		for (String name : nameMap.values()) {
			cmsMigrationContext.addTemplateEntryName(
				name, templateEntry.getTemplateEntryId());
		}

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			CMSMigrationConstants.PHASE_TEMPLATES
		);
	}

	private void _migrateInformationTemplate(
			CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
			ObjectDefinition objectDefinition, TemplateEntry templateEntry)
		throws PortalException {

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.getDDMTemplate(
			templateEntry.getDDMTemplateId());

		cmsMigrationContext.sendStatus(ddmTemplate.getTemplateKey());

		if (!CMSMigrationDDMTemplateUtil.isFreeMarker(ddmTemplate)) {
			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					"Skipped the information template ",
					CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate),
					" because only FreeMarker templates can be migrated")
			);

			return;
		}

		TemplateEntry newTemplateEntry = _addOrUpdateTemplateEntry(
			cmsMigrationContext, ddmTemplate,
			CMSMigrationConstants.EXTERNAL_REFERENCE_CODE_PREFIX_DDM_TEMPLATE +
				ddmTemplate.getTemplateId(),
			objectDefinition,
			_getInformationTemplateScript(
				cmsMigrationContext, ddmStructure, ddmTemplate,
				objectDefinition));

		cmsMigrationContext.addInformationTemplateEntryId(
			templateEntry.getTemplateEntryId(),
			newTemplateEntry.getTemplateEntryId());

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			CMSMigrationConstants.PHASE_TEMPLATES
		);
	}

	private String _replaceInformationTemplateVariables(
		CMSMigrationContext cmsMigrationContext, DDMStructure ddmStructure,
		DDMTemplate ddmTemplate, ObjectDefinition objectDefinition,
		Pattern pattern, String script) {

		Matcher matcher = pattern.matcher(script);

		StringBuffer sb = new StringBuffer();

		while (matcher.find()) {
			String fieldId = matcher.group(1);

			String newFieldId = _infoItemReferenceMapper.getFieldId(
				cmsMigrationContext, JournalArticle.class.getName(),
				ddmStructure, objectDefinition, fieldId, false);

			String replacement = matcher.group();

			if (newFieldId == null) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"The field ", fieldId, " of the information template ",
						ddmTemplate.getTemplateKey(), " has no counterpart in ",
						objectDefinition.getName())
				);
			}
			else if (!replacement.startsWith(".vars") &&
					 Validator.isVariableName(newFieldId)) {

				replacement = newFieldId;
			}
			else {
				replacement = ".vars[\"" + newFieldId + "\"]";
			}

			matcher.appendReplacement(
				sb, Matcher.quoteReplacement(replacement));
		}

		matcher.appendTail(sb);

		return sb.toString();
	}

	private static final Pattern _informationTemplateQuotedVariablePattern =
		Pattern.compile(
			"\\.vars\\[\\s*\"((?:DDMStructure|JournalArticle)_[^\"]+)\"" +
				"\\s*\\]");
	private static final Pattern _informationTemplateVariablePattern =
		Pattern.compile("(?<![\\w.\"#])((?:DDMStructure|JournalArticle)_\\w+)");

	private final DDMTemplateLocalService _ddmTemplateLocalService;
	private final Map<Long, Long> _defaultTemplateEntryIds = new HashMap<>();
	private final InfoItemReferenceMapper _infoItemReferenceMapper;
	private final JournalArticleTagRewriter _journalArticleTagRewriter =
		new JournalArticleTagRewriter();
	private final JournalDefaultTemplateProvider
		_journalDefaultTemplateProvider;
	private final JournalTemplateScriptRewriter _journalTemplateScriptRewriter;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
	private final Portal _portal;
	private final Map<Long, String> _scripts = new LinkedHashMap<>();
	private final TemplateEntryLocalService _templateEntryLocalService;

}