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
import com.liferay.cms.migration.web.internal.migration.reference.WidgetTemplateScriptRewriter;
import com.liferay.dynamic.data.mapping.constants.DDMTemplateConstants;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.journal.model.JournalArticle;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.PortletPreferenceValueTable;
import com.liferay.portal.kernel.model.PortletPreferencesTable;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.PortletPreferenceValueLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.template.TemplateConstants;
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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class WidgetTemplateMigrator {

	public WidgetTemplateMigrator(
		DDMTemplateLocalService ddmTemplateLocalService, Portal portal,
		PortletPreferencesLocalService portletPreferencesLocalService,
		PortletPreferenceValueLocalService portletPreferenceValueLocalService,
		SAXReader saxReader,
		WidgetTemplateScriptRewriter widgetTemplateScriptRewriter) {

		_ddmTemplateLocalService = ddmTemplateLocalService;
		_portal = portal;
		_portletPreferencesLocalService = portletPreferencesLocalService;
		_portletPreferenceValueLocalService =
			portletPreferenceValueLocalService;
		_saxReader = saxReader;
		_widgetTemplateScriptRewriter = widgetTemplateScriptRewriter;
	}

	public String getBlogsWidgetTemplateKey(
			CMSMigrationContext cmsMigrationContext)
		throws Exception {

		long classNameId = _portal.getClassNameId(AssetEntry.class);

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.fetchTemplate(
			cmsMigrationContext.getSourceGroupId(), classNameId,
			_BLOGS_WIDGET_TEMPLATE_KEY);

		if (ddmTemplate != null) {
			return ddmTemplate.getTemplateKey();
		}

		ddmTemplate = _ddmTemplateLocalService.addTemplate(
			CMSMigrationConstants.
				EXTERNAL_REFERENCE_CODE_PREFIX_WIDGET_TEMPLATE + "BLOGS",
			cmsMigrationContext.getUserId(),
			cmsMigrationContext.getSourceGroupId(), classNameId, 0,
			_portal.getClassNameId(PortletDisplayTemplate.class),
			_BLOGS_WIDGET_TEMPLATE_KEY,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), "Blogs (CMS Migration)"
			).build(),
			null, DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
			TemplateConstants.LANG_TYPE_FTL,
			StringUtil.read(
				WidgetTemplateMigrator.class, "dependencies/blogs_entries.ftl"),
			true, false, StringPool.BLANK, null,
			cmsMigrationContext.getServiceContext());

		return ddmTemplate.getTemplateKey();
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

	private String _getSourceClassName(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
			Map<String, String> sourceClassNames)
		throws Exception {

		List<com.liferay.portal.kernel.model.PortletPreferences>
			portletPreferencesList = _portletPreferencesLocalService.dslQuery(
				DSLQueryFactoryUtil.select(
					PortletPreferencesTable.INSTANCE
				).from(
					PortletPreferencesTable.INSTANCE
				).innerJoinON(
					PortletPreferenceValueTable.INSTANCE,
					PortletPreferencesTable.INSTANCE.portletPreferencesId.eq(
						PortletPreferenceValueTable.INSTANCE.
							portletPreferencesId)
				).where(
					PortletPreferenceValueTable.INSTANCE.companyId.eq(
						cmsMigrationContext.getCompanyId()
					).and(
						PortletPreferenceValueTable.INSTANCE.name.eq(
							"displayStyle")
					).and(
						PortletPreferenceValueTable.INSTANCE.smallValue.eq(
							PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
								ddmTemplate.getTemplateKey())
					)
				));

		Set<String> listedSourceClassNames = new HashSet<>();

		for (com.liferay.portal.kernel.model.PortletPreferences
				portletPreferences : portletPreferencesList) {

			if (!Objects.equals(
					PortletIdCodec.decodePortletName(
						portletPreferences.getPortletId()),
					AssetPublisherPortletKeys.ASSET_PUBLISHER)) {

				continue;
			}

			PortletPreferences jxPortletPreferences =
				_portletPreferenceValueLocalService.getPreferences(
					portletPreferences);

			if (!_isDisplayStyleGroup(
					cmsMigrationContext, ddmTemplate, jxPortletPreferences)) {

				continue;
			}

			Set<String> portletListedSourceClassNames =
				_getListedSourceClassNames(
					jxPortletPreferences, sourceClassNames);

			if (portletListedSourceClassNames == null) {
				return null;
			}

			listedSourceClassNames.addAll(portletListedSourceClassNames);
		}

		if (listedSourceClassNames.size() != 1) {
			return null;
		}

		Iterator<String> iterator = listedSourceClassNames.iterator();

		return iterator.next();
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

	private boolean _isDisplayStyleGroup(
		CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
		PortletPreferences jxPortletPreferences) {

		String displayStyleGroupExternalReferenceCode =
			jxPortletPreferences.getValue(
				"displayStyleGroupExternalReferenceCode", null);

		Group sourceGroup = cmsMigrationContext.getSourceGroup();

		if (Validator.isNotNull(displayStyleGroupExternalReferenceCode) &&
			!Objects.equals(
				displayStyleGroupExternalReferenceCode,
				sourceGroup.getExternalReferenceCode())) {

			return false;
		}

		long displayStyleGroupId = GetterUtil.getLong(
			jxPortletPreferences.getValue("displayStyleGroupId", null));

		if ((displayStyleGroupId > 0) &&
			(displayStyleGroupId != ddmTemplate.getGroupId())) {

			return false;
		}

		return true;
	}

	private void _migrate(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
			String messagePrefix, Map<String, String> sourceClassNames)
		throws Exception {

		String sourceClassName = null;

		if (CMSMigrationDDMTemplateUtil.isFreeMarker(ddmTemplate) &&
			(ddmTemplate.getGroupId() ==
				cmsMigrationContext.getSourceGroupId())) {

			sourceClassName = _getSourceClassName(
				cmsMigrationContext, ddmTemplate, sourceClassNames);
		}

		if (Objects.equals(sourceClassName, BlogsEntry.class.getName())) {
			_migrateBlogsEntryWidgetTemplate(
				cmsMigrationContext, ddmTemplate, messagePrefix);
		}
		else if (Objects.equals(
					sourceClassName, JournalArticle.class.getName())) {

			_migrateJournalArticleWidgetTemplate(
				cmsMigrationContext, ddmTemplate, messagePrefix);
		}
		else {
			_warnUnmigratedWidgetTemplate(
				cmsMigrationContext, ddmTemplate, messagePrefix);
		}
	}

	private void _migrateBlogsEntryWidgetTemplate(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
			String messagePrefix)
		throws Exception {

		_migrateTemplate(
			BlogsEntry.class.getName(), cmsMigrationContext, "blog entries",
			ddmTemplate, messagePrefix);
	}

	private void _migrateJournalArticleWidgetTemplate(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate,
			String messagePrefix)
		throws Exception {

		_migrateTemplate(
			JournalArticle.class.getName(), cmsMigrationContext,
			"web content articles", ddmTemplate, messagePrefix);
	}

	private void _migrateTemplate(
			String className, CMSMigrationContext cmsMigrationContext,
			String contentName, DDMTemplate ddmTemplate, String messagePrefix)
		throws Exception {

		String script = ddmTemplate.getScript();

		WidgetTemplateScriptRewriter.Result result =
			_widgetTemplateScriptRewriter.rewrite(className, script);

		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();

		if (!script.equals(result.getScript())) {
			_ddmTemplateLocalService.updateTemplate(
				cmsMigrationContext.getUserId(), ddmTemplate.getTemplateId(),
				ddmTemplate.getClassPK(), ddmTemplate.getNameMap(),
				ddmTemplate.getDescriptionMap(), ddmTemplate.getType(),
				ddmTemplate.getMode(), ddmTemplate.getLanguage(),
				result.getScript(), ddmTemplate.isCacheable(),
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
					", which cannot be rewritten, so it must be adapted to ",
					"object entries"));

			return;
		}

		script = result.getScript();

		Matcher matcher = _staticUtilPattern.matcher(script);

		if (script.contains("serviceLocator") || matcher.find()) {
			cmsMigrationReport.addWarning(
				messagePrefix +
					"uses serviceLocator or staticUtil to read classic " +
						"services and must be adapted to object entries");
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

	private static final String _BLOGS_WIDGET_TEMPLATE_KEY =
		"CMS-MIGRATION-BLOGS";

	private static final Pattern _staticUtilPattern = Pattern.compile(
		"staticUtil\\[\\s*[\"']com\\.liferay\\.(?:blogs|journal)\\.");

	private final DDMTemplateLocalService _ddmTemplateLocalService;
	private final Map<Long, String> _messagePrefixes = new LinkedHashMap<>();
	private final Portal _portal;
	private final PortletPreferenceValueLocalService
		_portletPreferenceValueLocalService;
	private final PortletPreferencesLocalService
		_portletPreferencesLocalService;
	private final SAXReader _saxReader;
	private final WidgetTemplateScriptRewriter _widgetTemplateScriptRewriter;

}