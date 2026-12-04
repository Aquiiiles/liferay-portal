/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.template;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cms.migration.web.internal.constants.CMSMigrationConstants;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.migration.entry.LocalizedValuesUtil;
import com.liferay.cms.migration.web.internal.migration.reference.JournalArticleTagRewriter;
import com.liferay.cms.migration.web.internal.migration.reference.WidgetTemplateScriptRewriter;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.journal.model.JournalArticle;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutTable;
import com.liferay.portal.kernel.model.PortletPreferenceValueTable;
import com.liferay.portal.kernel.model.PortletPreferencesTable;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PortletPreferenceValueLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReader;
import com.liferay.portlet.display.template.PortletDisplayTemplate;

import jakarta.portlet.PortletPreferences;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author Albert Gomes Cabral
 */
public class WidgetTemplateMigrator {

	public WidgetTemplateMigrator(
		DDMTemplateLocalService ddmTemplateLocalService,
		GroupLocalService groupLocalService,
		ObjectFieldLocalService objectFieldLocalService, Portal portal,
		PortletPreferencesLocalService portletPreferencesLocalService,
		PortletPreferenceValueLocalService portletPreferenceValueLocalService,
		SAXReader saxReader,
		WidgetTemplateScriptRewriter widgetTemplateScriptRewriter) {

		_ddmTemplateLocalService = ddmTemplateLocalService;
		_groupLocalService = groupLocalService;
		_objectFieldLocalService = objectFieldLocalService;
		_portal = portal;
		_portletPreferencesLocalService = portletPreferencesLocalService;
		_portletPreferenceValueLocalService =
			portletPreferenceValueLocalService;
		_saxReader = saxReader;
		_widgetTemplateScriptRewriter = widgetTemplateScriptRewriter;
	}

	public int getCount() {
		return _messagePrefixes.size();
	}

	public void migrate(CMSMigrationContext cmsMigrationContext) {
		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();
		Map<String, String> sourceClassNames = _getSourceClassNames(
			cmsMigrationContext);

		for (Map.Entry<Long, String> entry : _messagePrefixes.entrySet()) {
			DDMTemplate ddmTemplate = _ddmTemplateLocalService.fetchDDMTemplate(
				entry.getKey());

			if (ddmTemplate == null) {
				continue;
			}

			cmsMigrationContext.sendStatus(
				ddmTemplate.getName(LocaleUtil.getSiteDefault()));

			try {
				_migrate(
					cmsMigrationContext, ddmTemplate, entry.getValue(),
					sourceClassNames);
			}
			catch (Exception exception) {
				cmsMigrationReport.addError(
					StringBundler.concat(
						"Unable to migrate the widget template ",
						CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate), ": ",
						exception.getMessage()));
			}
		}

		_messagePrefixes.clear();
	}

	public void registerWidgetTemplate(
		CMSMigrationContext cmsMigrationContext, String displayStyle,
		long displayStyleGroupId, String label) {

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.fetchTemplate(
			displayStyleGroupId, _portal.getClassNameId(AssetEntry.class),
			displayStyle.substring(
				PortletDisplayTemplate.DISPLAY_STYLE_PREFIX.length()),
			true);

		if (ddmTemplate == null) {
			return;
		}

		_messagePrefixes.putIfAbsent(
			ddmTemplate.getTemplateId(),
			StringBundler.concat(
				label, " uses the widget template ",
				CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate), ", which "));
	}

	private DDMTemplate _addDDMTemplate(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate)
		throws Exception {

		String externalReferenceCode =
			CMSMigrationConstants.
				EXTERNAL_REFERENCE_CODE_PREFIX_WIDGET_TEMPLATE +
					ddmTemplate.getTemplateId();

		DDMTemplate newDDMTemplate =
			_ddmTemplateLocalService.fetchDDMTemplateByExternalReferenceCode(
				externalReferenceCode, cmsMigrationContext.getSourceGroupId());

		if (newDDMTemplate != null) {
			return newDDMTemplate;
		}

		Map<Locale, String> nameMap = ddmTemplate.getNameMap();

		LocalizedValuesUtil.putSiteDefaultValue(
			nameMap, ddmTemplate.getName(LocaleUtil.getSiteDefault()));

		Group group = _groupLocalService.getGroup(
			cmsMigrationContext.getSourceGroupId());

		for (Map.Entry<Locale, String> entry : nameMap.entrySet()) {
			entry.setValue(
				StringBundler.concat(
					entry.getValue(), " (",
					group.getDescriptiveName(entry.getKey()), ")"));
		}

		return _ddmTemplateLocalService.addTemplate(
			externalReferenceCode, cmsMigrationContext.getUserId(),
			cmsMigrationContext.getSourceGroupId(),
			ddmTemplate.getClassNameId(), ddmTemplate.getClassPK(),
			ddmTemplate.getResourceClassNameId(), nameMap,
			ddmTemplate.getDescriptionMap(), ddmTemplate.getType(),
			ddmTemplate.getMode(), ddmTemplate.getLanguage(),
			ddmTemplate.getScript(), cmsMigrationContext.getServiceContext());
	}

	private Set<String> _getAttachmentObjectFieldNames(
		String className, CMSMigrationContext cmsMigrationContext) {

		Set<String> attachmentObjectFieldNames = new HashSet<>();

		Map<String, ObjectDefinition> objectDefinitions =
			cmsMigrationContext.getObjectDefinitions();

		for (Map.Entry<String, ObjectDefinition> entry :
				objectDefinitions.entrySet()) {

			if (!Objects.equals(
					StringUtil.extractFirst(entry.getKey(), StringPool.POUND),
					className)) {

				continue;
			}

			ObjectDefinition objectDefinition = entry.getValue();

			for (ObjectField objectField :
					_objectFieldLocalService.getObjectFields(
						objectDefinition.getObjectDefinitionId())) {

				if (Objects.equals(
						objectField.getBusinessType(),
						ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT)) {

					attachmentObjectFieldNames.add(objectField.getName());
				}
			}
		}

		return attachmentObjectFieldNames;
	}

	private Set<String> _getListedSourceClassNames(
			PortletPreferences jxPortletPreferences,
			Map<String, String> sourceClassNames)
		throws Exception {

		Set<String> listedSourceClassNames = new HashSet<>();

		String selectionStyle = jxPortletPreferences.getValue(
			"selectionStyle", "dynamic");

		if (selectionStyle.equals("manual")) {
			for (String assetEntryXml :
					jxPortletPreferences.getValues(
						"assetEntryXml", new String[0])) {

				Document document = _saxReader.read(assetEntryXml);

				Element rootElement = document.getRootElement();

				String sourceClassName = sourceClassNames.get(
					rootElement.elementText("asset-entry-type"));

				if (sourceClassName == null) {
					return null;
				}

				listedSourceClassNames.add(sourceClassName);
			}

			return listedSourceClassNames;
		}

		String anyAssetType = jxPortletPreferences.getValue(
			"anyAssetType", "true");

		if (anyAssetType.equals("true")) {
			return null;
		}

		String[] classNameIds = {anyAssetType};

		if (anyAssetType.equals("false")) {
			classNameIds = jxPortletPreferences.getValues(
				"classNameIds", new String[0]);
		}

		for (String classNameId : classNameIds) {
			String sourceClassName = sourceClassNames.get(
				_portal.getClassName(GetterUtil.getLong(classNameId)));

			if (sourceClassName == null) {
				return null;
			}

			listedSourceClassNames.add(sourceClassName);
		}

		return listedSourceClassNames;
	}

	private List<com.liferay.portal.kernel.model.PortletPreferences>
		_getPortletPreferencesList(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
			Group group) {

		Predicate predicate = PortletPreferenceValueTable.INSTANCE.companyId.eq(
			cmsMigrationContext.getCompanyId()
		).and(
			PortletPreferenceValueTable.INSTANCE.name.eq("displayStyle")
		).and(
			PortletPreferenceValueTable.INSTANCE.smallValue.eq(
				PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
					ddmTemplate.getTemplateKey())
		);

		if (ddmTemplate.getGroupId() !=
				cmsMigrationContext.getSourceGroupId()) {

			predicate = predicate.and(
				PortletPreferencesTable.INSTANCE.plid.in(
					DSLQueryFactoryUtil.select(
						LayoutTable.INSTANCE.plid
					).from(
						LayoutTable.INSTANCE
					).where(
						LayoutTable.INSTANCE.groupId.eq(
							cmsMigrationContext.getSourceGroupId())
					)));
		}

		List<com.liferay.portal.kernel.model.PortletPreferences>
			portletPreferencesList = new ArrayList<>();

		for (com.liferay.portal.kernel.model.PortletPreferences
				portletPreferences :
					_portletPreferencesLocalService.
						<List
							<com.liferay.portal.kernel.model.
								PortletPreferences>>dslQuery(
							DSLQueryFactoryUtil.select(
								PortletPreferencesTable.INSTANCE
							).from(
								PortletPreferencesTable.INSTANCE
							).innerJoinON(
								PortletPreferenceValueTable.INSTANCE,
								PortletPreferencesTable.INSTANCE.
									portletPreferencesId.eq(
										PortletPreferenceValueTable.INSTANCE.
											portletPreferencesId)
							).where(
								predicate
							))) {

			if (Objects.equals(
					PortletIdCodec.decodePortletName(
						portletPreferences.getPortletId()),
					AssetPublisherPortletKeys.ASSET_PUBLISHER) &&
				_isDisplayStyleGroup(
					cmsMigrationContext, group,
					_portletPreferenceValueLocalService.getPreferences(
						portletPreferences))) {

				portletPreferencesList.add(portletPreferences);
			}
		}

		return portletPreferencesList;
	}

	private String _getSourceClassName(
			PortletPreferences jxPortletPreferences,
			Map<String, String> sourceClassNames)
		throws Exception {

		Set<String> listedSourceClassNames = _getListedSourceClassNames(
			jxPortletPreferences, sourceClassNames);

		if ((listedSourceClassNames == null) ||
			(listedSourceClassNames.size() != 1)) {

			return null;
		}

		Iterator<String> iterator = listedSourceClassNames.iterator();

		return iterator.next();
	}

	private String _getSourceClassName(String script) {
		if (script.contains("BlogsEntry")) {
			return BlogsEntry.class.getName();
		}

		if (script.contains("JournalArticle") ||
			script.contains("getArticle") ||
			script.contains("liferay_journal")) {

			return JournalArticle.class.getName();
		}

		return null;
	}

	private Map<String, String> _getSourceClassNames(
		CMSMigrationContext cmsMigrationContext) {

		Map<String, String> sourceClassNames = new HashMap<>();

		Map<String, ObjectDefinition> objectDefinitions =
			cmsMigrationContext.getObjectDefinitions();

		for (Map.Entry<String, ObjectDefinition> entry :
				objectDefinitions.entrySet()) {

			ObjectDefinition objectDefinition = entry.getValue();

			sourceClassNames.put(
				objectDefinition.getClassName(),
				StringUtil.extractFirst(entry.getKey(), StringPool.POUND));
		}

		return sourceClassNames;
	}

	private DDMTemplate _getSourceDDMTemplate(DDMTemplate ddmTemplate) {
		String externalReferenceCode = ddmTemplate.getExternalReferenceCode();

		if (!externalReferenceCode.startsWith(
				CMSMigrationConstants.
					EXTERNAL_REFERENCE_CODE_PREFIX_WIDGET_TEMPLATE)) {

			return ddmTemplate;
		}

		DDMTemplate sourceDDMTemplate =
			_ddmTemplateLocalService.fetchDDMTemplate(
				GetterUtil.getLong(
					externalReferenceCode.substring(
						CMSMigrationConstants.
							EXTERNAL_REFERENCE_CODE_PREFIX_WIDGET_TEMPLATE.
								length())));

		if (sourceDDMTemplate == null) {
			return ddmTemplate;
		}

		return sourceDDMTemplate;
	}

	private boolean _isDisplayStyleGroup(
		CMSMigrationContext cmsMigrationContext, Group group,
		PortletPreferences jxPortletPreferences) {

		String displayStyleGroupExternalReferenceCode =
			jxPortletPreferences.getValue(
				"displayStyleGroupExternalReferenceCode", null);

		if (Validator.isNotNull(displayStyleGroupExternalReferenceCode)) {
			return Objects.equals(
				displayStyleGroupExternalReferenceCode,
				group.getExternalReferenceCode());
		}

		long displayStyleGroupId = GetterUtil.getLong(
			jxPortletPreferences.getValue("displayStyleGroupId", null));

		if (displayStyleGroupId > 0) {
			if (displayStyleGroupId == group.getGroupId()) {
				return true;
			}

			return false;
		}

		if (group.getGroupId() == cmsMigrationContext.getSourceGroupId()) {
			return true;
		}

		return false;
	}

	private boolean _isUntyped(
		CMSMigrationContext cmsMigrationContext,
		PortletPreferences jxPortletPreferences) {

		String selectionStyle = jxPortletPreferences.getValue(
			"selectionStyle", "dynamic");

		if (!selectionStyle.equals("dynamic") ||
			!GetterUtil.getBoolean(
				jxPortletPreferences.getValue("anyAssetType", "true"))) {

			return false;
		}

		String[] scopeIds = jxPortletPreferences.getValues(
			"scopeIds", new String[0]);

		if (ArrayUtil.isEmpty(scopeIds) ||
			ArrayUtil.contains(scopeIds, "Group_default") ||
			ArrayUtil.contains(
				scopeIds, "Group_" + cmsMigrationContext.getSourceGroupId())) {

			return true;
		}

		return false;
	}

	private void _migrate(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
			String messagePrefix, Map<String, String> sourceClassNames)
		throws Exception {

		if (!CMSMigrationDDMTemplateUtil.isFreeMarker(ddmTemplate)) {
			_warnUnmigratedWidgetTemplate(
				cmsMigrationContext, ddmTemplate, messagePrefix);

			return;
		}

		Set<String> listedSourceClassNames = new HashSet<>();
		List<com.liferay.portal.kernel.model.PortletPreferences>
			migratedPortletPreferencesList = new ArrayList<>();
		List<com.liferay.portal.kernel.model.PortletPreferences>
			unmigratedPortletPreferencesList = new ArrayList<>();
		List<com.liferay.portal.kernel.model.PortletPreferences>
			untypedPortletPreferencesList = new ArrayList<>();

		for (com.liferay.portal.kernel.model.PortletPreferences
				portletPreferences :
					_getPortletPreferencesList(
						cmsMigrationContext, ddmTemplate,
						_groupLocalService.getGroup(
							ddmTemplate.getGroupId()))) {

			PortletPreferences jxPortletPreferences =
				_portletPreferenceValueLocalService.getPreferences(
					portletPreferences);

			String sourceClassName = _getSourceClassName(
				jxPortletPreferences, sourceClassNames);

			if (sourceClassName != null) {
				listedSourceClassNames.add(sourceClassName);
				migratedPortletPreferencesList.add(portletPreferences);
			}
			else if (_isUntyped(cmsMigrationContext, jxPortletPreferences)) {
				untypedPortletPreferencesList.add(portletPreferences);
			}
			else {
				unmigratedPortletPreferencesList.add(portletPreferences);
			}
		}

		DDMTemplate sourceDDMTemplate = _getSourceDDMTemplate(ddmTemplate);

		boolean copied = false;

		if (sourceDDMTemplate.getTemplateId() != ddmTemplate.getTemplateId()) {
			copied = true;

			_updateDisplayStyle(
				sourceDDMTemplate, unmigratedPortletPreferencesList);
		}

		String sourceClassName = null;

		if (listedSourceClassNames.size() == 1) {
			Iterator<String> iterator = listedSourceClassNames.iterator();

			sourceClassName = iterator.next();
		}
		else if (listedSourceClassNames.isEmpty() &&
				 !untypedPortletPreferencesList.isEmpty()) {

			sourceClassName = _getSourceClassName(
				sourceDDMTemplate.getScript());
		}

		String contentName = _contentNames.get(sourceClassName);

		if (contentName == null) {
			_warnUnmigratedWidgetTemplate(
				cmsMigrationContext, ddmTemplate, messagePrefix);

			return;
		}

		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();

		if (!copied) {
			ddmTemplate = _addDDMTemplate(cmsMigrationContext, ddmTemplate);

			_updateDisplayStyle(ddmTemplate, migratedPortletPreferencesList);
			_updateDisplayStyle(ddmTemplate, untypedPortletPreferencesList);

			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "was copied for the migrated ", contentName,
					" as ", CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate)));
		}

		if (!untypedPortletPreferencesList.isEmpty()) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "is used to list every asset type, so its ",
					"copy for the migrated ", contentName,
					" must be reviewed for other asset types"));
		}

		_migrateTemplate(
			sourceClassName, cmsMigrationContext, contentName, ddmTemplate,
			messagePrefix, sourceDDMTemplate.getScript());
	}

	private void _migrateTemplate(
			String className, CMSMigrationContext cmsMigrationContext,
			String contentName, DDMTemplate ddmTemplate, String messagePrefix,
			String script)
		throws Exception {

		WidgetTemplateScriptRewriter.Result result =
			_widgetTemplateScriptRewriter.rewrite(
				_getAttachmentObjectFieldNames(className, cmsMigrationContext),
				className, script);

		String newScript = _journalArticleTagRewriter.setTemplateEntryIds(
			cmsMigrationContext.getDefaultTemplateEntryIds(),
			result.getScript(), cmsMigrationContext.getTemplateEntryIds());

		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();

		Map<String, Long> templateEntryIds =
			cmsMigrationContext.getTemplateEntryIds();

		for (String templateName :
				_journalArticleTagRewriter.getTemplateNames(newScript)) {

			if (templateEntryIds.containsKey(
					JournalArticleTagRewriter.KEY_PREFIX_TEMPLATE_NAME +
						templateName)) {

				continue;
			}

			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "displays the ", contentName,
					" with the Web Content template \"", templateName,
					"\", which was not migrated, so it must be reviewed"));
		}

		if (!newScript.equals(ddmTemplate.getScript())) {
			_ddmTemplateLocalService.updateTemplate(
				cmsMigrationContext.getUserId(), ddmTemplate.getTemplateId(),
				ddmTemplate.getClassPK(), ddmTemplate.getNameMap(),
				ddmTemplate.getDescriptionMap(), ddmTemplate.getType(),
				ddmTemplate.getMode(), ddmTemplate.getLanguage(), newScript,
				ddmTemplate.isCacheable(),
				cmsMigrationContext.getServiceContext());

			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "was changed to read the migrated ",
					contentName));
		}

		Set<String> changedMethodNames = result.getChangedMethodNames();

		if (SetUtil.isNotEmpty(changedMethodNames)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "calls ",
					StringUtil.merge(
						changedMethodNames, StringPool.COMMA_AND_SPACE),
					" on ", contentName,
					", which returns a different value for object entries, so ",
					"it must be reviewed"));
		}

		Set<String> unsupportedMethodNames = result.getUnsupportedMethodNames();

		if (SetUtil.isNotEmpty(unsupportedMethodNames)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "calls ",
					StringUtil.merge(
						unsupportedMethodNames, StringPool.COMMA_AND_SPACE),
					" on ", contentName,
					", which object entries do not support, so it must be ",
					"adapted to object entries"));
		}

		Set<String> unsupportedReferences = result.getUnsupportedReferences();

		if (SetUtil.isNotEmpty(unsupportedReferences)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "references ",
					StringUtil.merge(
						unsupportedReferences, StringPool.COMMA_AND_SPACE),
					", which does not apply to object entries, so it must be ",
					"adapted to object entries"));
		}

		Set<String> unsupportedServiceCalls =
			result.getUnsupportedServiceCalls();

		if (SetUtil.isNotEmpty(unsupportedServiceCalls)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "calls ",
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
					messagePrefix, "uses the custom service ",
					StringUtil.merge(
						customServiceClassNames, StringPool.COMMA_AND_SPACE),
					", so it must be reviewed"));
		}
	}

	private void _updateDisplayStyle(
			DDMTemplate ddmTemplate,
			List<com.liferay.portal.kernel.model.PortletPreferences>
				portletPreferencesList)
		throws Exception {

		if (portletPreferencesList.isEmpty()) {
			return;
		}

		Group group = _groupLocalService.getGroup(ddmTemplate.getGroupId());

		for (com.liferay.portal.kernel.model.PortletPreferences
				portletPreferences : portletPreferencesList) {

			PortletPreferences jxPortletPreferences =
				_portletPreferenceValueLocalService.getPreferences(
					portletPreferences);

			jxPortletPreferences.setValue(
				"displayStyle",
				PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
					ddmTemplate.getTemplateKey());
			jxPortletPreferences.setValue(
				"displayStyleGroupExternalReferenceCode",
				group.getExternalReferenceCode());
			jxPortletPreferences.setValue(
				"displayStyleGroupId", String.valueOf(group.getGroupId()));

			_portletPreferencesLocalService.updatePreferences(
				portletPreferences.getOwnerId(),
				portletPreferences.getOwnerType(), portletPreferences.getPlid(),
				portletPreferences.getPortletId(), jxPortletPreferences);
		}
	}

	private void _warnUnmigratedWidgetTemplate(
		CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
		String messagePrefix) {

		String script = ddmTemplate.getScript();

		if (script.contains(".getAssetObject()") ||
			script.contains("BlogsEntry") ||
			script.contains("JournalArticle") ||
			script.contains("getArticle") || script.contains("getDocument") ||
			script.contains("serviceLocator")) {

			CMSMigrationReport cmsMigrationReport =
				cmsMigrationContext.getCMSMigrationReport();

			cmsMigrationReport.addWarning(
				messagePrefix +
					"reads Web Content or Blogs APIs and must be adapted to " +
						"object entries");
		}
	}

	private static final Map<String, String> _contentNames = HashMapBuilder.put(
		BlogsEntry.class.getName(), "blog entries"
	).put(
		JournalArticle.class.getName(), "web content articles"
	).build();

	private final DDMTemplateLocalService _ddmTemplateLocalService;
	private final GroupLocalService _groupLocalService;
	private final JournalArticleTagRewriter _journalArticleTagRewriter =
		new JournalArticleTagRewriter();
	private final Map<Long, String> _messagePrefixes = new LinkedHashMap<>();
	private final ObjectFieldLocalService _objectFieldLocalService;
	private final Portal _portal;
	private final PortletPreferenceValueLocalService
		_portletPreferenceValueLocalService;
	private final PortletPreferencesLocalService
		_portletPreferencesLocalService;
	private final SAXReader _saxReader;
	private final WidgetTemplateScriptRewriter _widgetTemplateScriptRewriter;

}