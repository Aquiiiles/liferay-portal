/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.asset.publisher.util.AssetPublisherHelper;
import com.liferay.blogs.constants.BlogsPortletKeys;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationLayoutUtil;
import com.liferay.cms.migration.web.internal.migration.structure.CMSMigrationDDMFormFieldUtil;
import com.liferay.cms.migration.web.internal.migration.template.InformationTemplateGenerator;
import com.liferay.cms.migration.web.internal.migration.template.JournalTemplateMigrator;
import com.liferay.cms.migration.web.internal.migration.template.WidgetTemplateGenerator;
import com.liferay.cms.migration.web.internal.migration.template.WidgetTemplateMigrator;
import com.liferay.document.library.constants.DLPortletKeys;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.util.DDMIndexer;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.util.UpdateLayoutModifiedDateThreadLocal;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.layout.util.structure.StyledLayoutStructureItem;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.ResourceActions;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.RepositoryLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.permission.PortletPermissionUtil;
import com.liferay.portal.kernel.settings.FallbackKeysSettingsUtil;
import com.liferay.portal.kernel.settings.PortletInstanceSettingsLocator;
import com.liferay.portal.kernel.settings.Settings;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReader;
import com.liferay.portlet.display.template.PortletDisplayTemplate;

import jakarta.portlet.PortletPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Repoints the widgets of a layout. Web Content Display widgets render the
 * migrated entry with the migrated template, as Content Display fragments on
 * content pages and as Asset Publishers on widget pages, Asset Publishers
 * select the migrated entries, and Blogs widgets become Asset Publishers with
 * a widget template that reproduces the Blogs abstract view.
 *
 * @author Lino Alves
 */
public class PortletReferenceRewriter {

	public PortletReferenceRewriter(
		AssetEntryLocalService assetEntryLocalService,
		AssetPublisherHelper assetPublisherHelper,
		AssetQueryReferenceRewriter assetQueryReferenceRewriter,
		DDMStructureLocalService ddmStructureLocalService,
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService,
		GroupLocalService groupLocalService,
		InfoItemReferenceMapper infoItemReferenceMapper,
		InformationTemplateGenerator informationTemplateGenerator,
		JournalArticleLocalService journalArticleLocalService,
		JournalTemplateMigrator journalTemplateMigrator,
		JSONFactory jsonFactory, LayoutLocalService layoutLocalService,
		LayoutPageTemplateStructureLocalService
			layoutPageTemplateStructureLocalService,
		LayoutPageTemplateStructureRelLocalService
			layoutPageTemplateStructureRelLocalService,
		ObjectFieldLocalService objectFieldLocalService, Portal portal,
		PortletPreferencesLocalService portletPreferencesLocalService,
		RepositoryLocalService repositoryLocalService,
		ResourceActions resourceActions,
		ResourceLocalService resourceLocalService,
		ResourcePermissionLocalService resourcePermissionLocalService,
		SAXReader saxReader, WidgetTemplateGenerator widgetTemplateGenerator,
		WidgetTemplateMigrator widgetTemplateMigrator) {

		_assetEntryLocalService = assetEntryLocalService;
		_assetPublisherHelper = assetPublisherHelper;
		_assetQueryReferenceRewriter = assetQueryReferenceRewriter;
		_ddmStructureLocalService = ddmStructureLocalService;
		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
		_groupLocalService = groupLocalService;
		_infoItemReferenceMapper = infoItemReferenceMapper;
		_informationTemplateGenerator = informationTemplateGenerator;
		_journalArticleLocalService = journalArticleLocalService;
		_journalTemplateMigrator = journalTemplateMigrator;
		_jsonFactory = jsonFactory;
		_layoutLocalService = layoutLocalService;
		_layoutPageTemplateStructureLocalService =
			layoutPageTemplateStructureLocalService;
		_layoutPageTemplateStructureRelLocalService =
			layoutPageTemplateStructureRelLocalService;
		_objectFieldLocalService = objectFieldLocalService;
		_portal = portal;
		_portletPreferencesLocalService = portletPreferencesLocalService;
		_repositoryLocalService = repositoryLocalService;
		_resourceActions = resourceActions;
		_resourceLocalService = resourceLocalService;
		_resourcePermissionLocalService = resourcePermissionLocalService;
		_saxReader = saxReader;
		_widgetTemplateGenerator = widgetTemplateGenerator;
		_widgetTemplateMigrator = widgetTemplateMigrator;
	}

	public void rewrite(CMSMigrationContext cmsMigrationContext, Layout layout)
		throws Exception {

		boolean updateLayoutModifiedDate = false;

		if (UpdateLayoutModifiedDateThreadLocal.isUpdateLayoutModifiedDate() &&
			!layout.isDraftLayout()) {

			updateLayoutModifiedDate = true;
		}

		try (SafeCloseable safeCloseable =
				UpdateLayoutModifiedDateThreadLocal.
					setUpdateLayoutModifiedDateWithSafeCloseable(
						updateLayoutModifiedDate)) {

			Map<Long, List<Long>> fragmentEntryLinkIdsMap = new HashMap<>();

			for (com.liferay.portal.kernel.model.PortletPreferences
					portletPreferences :
						_portletPreferencesLocalService.
							getPortletPreferencesByPlid(layout.getPlid())) {

				if (portletPreferences.getOwnerType() !=
						PortletKeys.PREFS_OWNER_TYPE_LAYOUT) {

					continue;
				}

				String portletId = portletPreferences.getPortletId();

				String portletName = PortletIdCodec.decodePortletName(
					portletId);

				try {
					if (portletName.equals(
							AssetPublisherPortletKeys.ASSET_PUBLISHER)) {

						_rewriteAssetPublisher(
							cmsMigrationContext, layout, portletId);
					}
					else if (cmsMigrationContext.isRewriteSourceGroup() &&
							 (portletName.equals(BlogsPortletKeys.BLOGS) ||
							  portletName.equals(
								  BlogsPortletKeys.BLOGS_AGGREGATOR))) {

						_replaceBlogs(cmsMigrationContext, layout, portletId);
					}
					else if (portletName.equals(
								JournalContentPortletKeys.JOURNAL_CONTENT)) {

						_replaceWebContentDisplay(
							cmsMigrationContext, fragmentEntryLinkIdsMap,
							layout, portletId);
					}
					else if (cmsMigrationContext.isMigrateFileEntries() &&
							 (portletName.equals(
								 DLPortletKeys.DOCUMENT_LIBRARY) ||
							  portletName.equals(
								  DLPortletKeys.MEDIA_GALLERY_DISPLAY))) {

						_addDocumentLibraryWidgetWarning(
							cmsMigrationContext, layout, portletId);
					}
					else if (portletName.equals(
								"com_liferay_portal_search_web_custom_facet_" +
									"portlet_CustomFacetPortlet")) {

						_rewriteCustomFacet(
							cmsMigrationContext, layout, portletId);
					}
				}
				catch (Exception exception) {
					cmsMigrationContext.getCMSMigrationReport(
					).addError(
						StringBundler.concat(
							"Unable to rewrite the widget ", portletId, " on ",
							CMSMigrationLayoutUtil.getDescription(layout), ": ",
							exception.getMessage())
					);
				}
			}

			_addImageCustomCSS(fragmentEntryLinkIdsMap, layout);
		}
	}

	private void _addDocumentLibraryWidgetWarning(
			CMSMigrationContext cmsMigrationContext, Layout layout,
			String portletId)
		throws Exception {

		if (_getDocumentLibraryRepositoryId(layout, portletId) !=
				cmsMigrationContext.getSourceGroupId()) {

			return;
		}

		cmsMigrationContext.getCMSMigrationReport(
		).addWarning(
			StringBundler.concat(
				"The Documents and Media widget on the page ",
				CMSMigrationLayoutUtil.getDescription(layout),
				" browses the classic library and has no counterpart for CMS ",
				"files")
		);
	}

	private void _addImageCustomCSS(
			Map<Long, List<Long>> fragmentEntryLinkIdsMap, Layout layout)
		throws Exception {

		if (fragmentEntryLinkIdsMap.isEmpty()) {
			return;
		}

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					layout.getGroupId(), layout.getPlid());

		if (layoutPageTemplateStructure == null) {
			return;
		}

		for (Map.Entry<Long, List<Long>> entry :
				fragmentEntryLinkIdsMap.entrySet()) {

			LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
				_layoutPageTemplateStructureRelLocalService.
					fetchLayoutPageTemplateStructureRel(
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId(),
						entry.getKey());

			if (layoutPageTemplateStructureRel == null) {
				continue;
			}

			boolean changed = false;

			LayoutStructure layoutStructure = LayoutStructure.of(
				layoutPageTemplateStructureRel.getData());

			for (long fragmentEntryLinkId : entry.getValue()) {
				LayoutStructureItem layoutStructureItem =
					layoutStructure.getLayoutStructureItemByFragmentEntryLinkId(
						fragmentEntryLinkId);

				if (!(layoutStructureItem instanceof
						StyledLayoutStructureItem styledLayoutStructureItem)) {

					continue;
				}

				String customCSS = GetterUtil.getString(
					styledLayoutStructureItem.getCustomCSS());

				styledLayoutStructureItem.setCustomCSS(
					customCSS +
						".[$FRAGMENT_CLASS$] img {\n\tmax-width: 100%;\n}\n");

				changed = true;
			}

			if (changed) {
				_layoutPageTemplateStructureRelLocalService.
					updateLayoutPageTemplateStructureRel(
						layoutPageTemplateStructureRel.
							getLayoutPageTemplateStructureId(),
						layoutPageTemplateStructureRel.
							getSegmentsExperienceId(),
						layoutStructure.toString());
			}
		}
	}

	private Map<String, String[]> _copyDecorationPreferences(
		PortletPreferences portletPreferences) {

		Map<String, String[]> preferences = new HashMap<>();

		Map<String, String[]> map = portletPreferences.getMap();

		for (Map.Entry<String, String[]> entry : map.entrySet()) {
			if (entry.getKey(
				).startsWith(
					"portletSetup"
				) ||
				entry.getKey(
				).startsWith(
					"lfrWap"
				)) {

				preferences.put(entry.getKey(), entry.getValue());
			}
		}

		return preferences;
	}

	private DDMFormField _getDDMFormField(
		DDMStructure ddmStructure, String name) {

		DDMForm ddmForm = ddmStructure.getDDMForm();

		Map<String, DDMFormField> ddmFormFieldsReferencesMap =
			ddmForm.getDDMFormFieldsReferencesMap(true);

		DDMFormField ddmFormField = ddmFormFieldsReferencesMap.get(name);

		if (ddmFormField != null) {
			return ddmFormField;
		}

		for (Locale locale : ddmForm.getAvailableLocales()) {
			String suffix =
				StringPool.UNDERLINE + LocaleUtil.toLanguageId(locale);

			if (name.endsWith(suffix)) {
				return ddmFormFieldsReferencesMap.get(
					name.substring(0, name.length() - suffix.length()));
			}
		}

		return null;
	}

	private long _getDisplayStyleGroupId(
		CMSMigrationContext cmsMigrationContext,
		PortletPreferences portletPreferences) {

		String displayStyleGroupExternalReferenceCode =
			portletPreferences.getValue(
				"displayStyleGroupExternalReferenceCode", null);

		if (Validator.isNotNull(displayStyleGroupExternalReferenceCode)) {
			Group group = _groupLocalService.fetchGroupByExternalReferenceCode(
				displayStyleGroupExternalReferenceCode,
				cmsMigrationContext.getCompanyId());

			if (group != null) {
				return group.getGroupId();
			}
		}

		long displayStyleGroupId = GetterUtil.getLong(
			portletPreferences.getValue("displayStyleGroupId", null));

		if (displayStyleGroupId > 0) {
			return displayStyleGroupId;
		}

		return cmsMigrationContext.getSourceGroupId();
	}

	private long _getDocumentLibraryRepositoryId(
			Layout layout, String portletId)
		throws Exception {

		long scopeGroupId = _portal.getScopeGroupId(layout, portletId);

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);

		String selectedGroupExternalReferenceCode = portletPreferences.getValue(
			"selectedGroupExternalReferenceCode", null);

		if (Validator.isNull(selectedGroupExternalReferenceCode)) {
			return scopeGroupId;
		}

		Group group = _groupLocalService.fetchGroupByExternalReferenceCode(
			selectedGroupExternalReferenceCode, layout.getCompanyId());

		if (group == null) {
			return scopeGroupId;
		}

		Group scopeGroup = _groupLocalService.getGroup(scopeGroupId);

		if (group.isStagingGroup() && !scopeGroup.isStagingGroup()) {
			group = group.getLiveGroup();
		}

		String selectedRepositoryExternalReferenceCode =
			portletPreferences.getValue(
				"selectedRepositoryExternalReferenceCode", null);

		if (Validator.isNull(selectedRepositoryExternalReferenceCode)) {
			return group.getGroupId();
		}

		Repository repository =
			_repositoryLocalService.fetchRepositoryByExternalReferenceCode(
				selectedRepositoryExternalReferenceCode, group.getGroupId());

		if (repository == null) {
			return scopeGroupId;
		}

		return repository.getRepositoryId();
	}

	private JournalArticle _getJournalArticle(
		Layout layout, PortletPreferences portletPreferences) {

		long groupId = GetterUtil.getLong(
			portletPreferences.getValue("groupId", null), layout.getGroupId());

		String groupExternalReferenceCode = portletPreferences.getValue(
			"groupExternalReferenceCode", null);

		if (Validator.isNotNull(groupExternalReferenceCode)) {
			Group group = _groupLocalService.fetchGroupByExternalReferenceCode(
				groupExternalReferenceCode, layout.getCompanyId());

			if (group != null) {
				groupId = group.getGroupId();
			}
		}

		String articleExternalReferenceCode = portletPreferences.getValue(
			"articleExternalReferenceCode", null);

		if (Validator.isNotNull(articleExternalReferenceCode)) {
			JournalArticle journalArticle =
				_journalArticleLocalService.
					fetchLatestArticleByExternalReferenceCode(
						groupId, articleExternalReferenceCode);

			if (journalArticle != null) {
				return journalArticle;
			}
		}

		String articleId = portletPreferences.getValue("articleId", null);

		if (Validator.isNull(articleId)) {
			return null;
		}

		return _journalArticleLocalService.fetchLatestArticle(
			groupId, articleId, WorkflowConstants.STATUS_ANY);
	}

	private List<FragmentEntryLink> _getPortletFragmentEntryLinks(
			Layout layout, String portletId)
		throws Exception {

		List<FragmentEntryLink> fragmentEntryLinks = new ArrayList<>();

		String instanceId = GetterUtil.getString(
			PortletIdCodec.decodeInstanceId(portletId));
		String portletName = PortletIdCodec.decodePortletName(portletId);

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), layout.getPlid())) {

			if (fragmentEntryLink.getType() != FragmentConstants.TYPE_PORTLET) {
				continue;
			}

			JSONObject editableValuesJSONObject = _jsonFactory.createJSONObject(
				fragmentEntryLink.getEditableValues());

			if (Objects.equals(
					editableValuesJSONObject.getString("instanceId"),
					instanceId) &&
				Objects.equals(
					editableValuesJSONObject.getString("portletId"),
					portletName)) {

				fragmentEntryLinks.add(fragmentEntryLink);
			}
		}

		return fragmentEntryLinks;
	}

	private String _getValue(Map<String, String[]> settings, String key) {
		String[] values = settings.get(key);

		if (ArrayUtil.isEmpty(values)) {
			return StringPool.BLANK;
		}

		return values[0];
	}

	private String _getValueFieldName(ObjectField objectField) {
		if (objectField.isIndexedAsKeyword() ||
			Objects.equals(
				objectField.getBusinessType(),
				ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST)) {

			return "value_keyword";
		}

		String dbType = objectField.getDBType();

		if (dbType.equals(ObjectFieldConstants.DB_TYPE_BIG_DECIMAL) ||
			dbType.equals(ObjectFieldConstants.DB_TYPE_DOUBLE)) {

			return "value_double";
		}

		if (dbType.equals(ObjectFieldConstants.DB_TYPE_BOOLEAN)) {
			return "value_boolean";
		}

		if (dbType.equals(ObjectFieldConstants.DB_TYPE_DATE) ||
			dbType.equals(ObjectFieldConstants.DB_TYPE_DATE_TIME)) {

			return "value_date";
		}

		if (dbType.equals(ObjectFieldConstants.DB_TYPE_INTEGER)) {
			return "value_integer";
		}

		if (dbType.equals(ObjectFieldConstants.DB_TYPE_LONG)) {
			return "value_long";
		}

		if (dbType.equals(ObjectFieldConstants.DB_TYPE_CLOB) ||
			dbType.equals(ObjectFieldConstants.DB_TYPE_STRING)) {

			return "value_keyword_lowercase";
		}

		return null;
	}

	private boolean _isReadingTimeEnabled(Layout layout, String portletId)
		throws Exception {

		Settings settings = FallbackKeysSettingsUtil.getSettings(
			new PortletInstanceSettingsLocator(
				layout, portletId,
				"com.liferay.blogs.web.internal.configuration." +
					"BlogsPortletInstanceConfiguration"));

		return GetterUtil.getBoolean(
			settings.getValue("enableReadingTime", "false"));
	}

	private boolean _isViewRestricted(Layout layout, String portletId) {
		List<String> actionIds = Collections.singletonList(ActionKeys.VIEW);

		Map<Long, Set<String>> portletRoleIdsToActionIds =
			_resourcePermissionLocalService.
				getAvailableResourcePermissionActionIds(
					layout.getCompanyId(),
					PortletIdCodec.decodePortletName(portletId),
					ResourceConstants.SCOPE_INDIVIDUAL,
					PortletPermissionUtil.getPrimaryKey(
						layout.getPlid(), portletId),
					actionIds);

		if (portletRoleIdsToActionIds.isEmpty()) {
			return false;
		}

		Map<Long, Set<String>> layoutRoleIdsToActionIds =
			_resourcePermissionLocalService.
				getAvailableResourcePermissionActionIds(
					layout.getCompanyId(), Layout.class.getName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(layout.getPlid()), actionIds);

		for (Map.Entry<Long, Set<String>> entry :
				layoutRoleIdsToActionIds.entrySet()) {

			Set<String> layoutActionIds = entry.getValue();

			if (!layoutActionIds.contains(ActionKeys.VIEW)) {
				continue;
			}

			Set<String> portletActionIds = portletRoleIdsToActionIds.get(
				entry.getKey());

			if ((portletActionIds == null) ||
				!portletActionIds.contains(ActionKeys.VIEW)) {

				return true;
			}
		}

		return false;
	}

	private void _replaceBlogs(
			CMSMigrationContext cmsMigrationContext, Layout layout,
			String portletId)
		throws Exception {

		ObjectDefinition objectDefinition =
			cmsMigrationContext.getObjectDefinition(
				BlogsEntry.class.getName(), 0);

		if (objectDefinition == null) {
			return;
		}

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);

		Map<String, String[]> preferences = _copyDecorationPreferences(
			portletPreferences);

		String classNameId = String.valueOf(
			_portal.getClassNameId(objectDefinition.getClassName()));
		Group sourceGroup = cmsMigrationContext.getSourceGroup();

		preferences.put("anyAssetType", new String[] {classNameId});
		preferences.put("classNameIds", new String[] {classNameId});
		preferences.put(
			"delta",
			new String[] {portletPreferences.getValue("pageDelta", "5")});

		String contentDisplayWidgetTemplateKey =
			_widgetTemplateGenerator.getContentDisplayWidgetTemplateKey(
				cmsMigrationContext);

		preferences.put(
			"displayStyle",
			new String[] {
				PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
					contentDisplayWidgetTemplateKey
			});

		preferences.put(
			"displayStyleGroupExternalReferenceCode",
			new String[] {sourceGroup.getExternalReferenceCode()});
		preferences.put(
			"enableReadingTime",
			new String[] {
				String.valueOf(_isReadingTimeEnabled(layout, portletId))
			});
		preferences.put("orderByColumn1", new String[] {"displayDate"});
		preferences.put("orderByType1", new String[] {"DESC"});
		preferences.put("paginationType", new String[] {"regular"});
		preferences.put(
			"scopeIds",
			new String[] {
				_assetPublisherHelper.getScopeId(
					cmsMigrationContext.getDepotGroup(), layout.getGroupId())
			});
		preferences.put("selectionStyle", new String[] {"dynamic"});

		long blogsTemplateEntryId =
			_informationTemplateGenerator.getBlogsTemplateEntryId(
				cmsMigrationContext, objectDefinition);

		preferences.put(
			"templateEntryId",
			new String[] {String.valueOf(blogsTemplateEntryId)});

		_replacePortlet(layout, portletId, preferences);

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"widgets"
		);
	}

	private void _replacePortlet(
			Layout layout, String oldPortletId,
			Map<String, String[]> newPreferences)
		throws Exception {

		String instanceId = PortletIdCodec.decodeInstanceId(oldPortletId);

		if (Validator.isNull(instanceId)) {
			instanceId = PortletIdCodec.generateInstanceId();
		}

		String newPortletId = PortletIdCodec.encode(
			AssetPublisherPortletKeys.ASSET_PUBLISHER, instanceId);

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				newPortletId);

		for (Map.Entry<String, String[]> entry : newPreferences.entrySet()) {
			portletPreferences.setValues(entry.getKey(), entry.getValue());
		}

		_portletPreferencesLocalService.updatePreferences(
			PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(), newPortletId,
			portletPreferences);

		_replacePortletPermissions(layout, oldPortletId, newPortletId);

		if (layout.isTypeContent()) {
			_replacePortletInFragmentEntryLink(
				layout, oldPortletId, AssetPublisherPortletKeys.ASSET_PUBLISHER,
				instanceId);
		}
		else {
			layout = _layoutLocalService.getLayout(layout.getPlid());

			UnicodeProperties typeSettingsUnicodeProperties =
				layout.getTypeSettingsProperties();

			for (Map.Entry<String, String> entry :
					typeSettingsUnicodeProperties.entrySet()) {

				String[] portletIds = StringUtil.split(entry.getValue());

				if (!ArrayUtil.contains(portletIds, oldPortletId)) {
					continue;
				}

				for (int i = 0; i < portletIds.length; i++) {
					if (portletIds[i].equals(oldPortletId)) {
						portletIds[i] = newPortletId;
					}
				}

				entry.setValue(StringUtil.merge(portletIds));
			}

			layout.setTypeSettingsProperties(typeSettingsUnicodeProperties);

			layout = _layoutLocalService.updateLayout(layout);
		}

		_portletPreferencesLocalService.deletePortletPreferences(
			PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
			oldPortletId);
	}

	private void _replacePortletInFragmentEntryLink(
			Layout layout, String oldPortletId, String newPortletName,
			String instanceId)
		throws Exception {

		for (FragmentEntryLink fragmentEntryLink :
				_getPortletFragmentEntryLinks(layout, oldPortletId)) {

			JSONObject editableValuesJSONObject = _jsonFactory.createJSONObject(
				fragmentEntryLink.getEditableValues());

			editableValuesJSONObject.put(
				"instanceId", instanceId
			).put(
				"portletId", newPortletName
			);

			fragmentEntryLink.setEditableValues(
				editableValuesJSONObject.toString());

			fragmentEntryLink.setNamespace(instanceId);

			_fragmentEntryLinkLocalService.updateFragmentEntryLink(
				fragmentEntryLink);
		}
	}

	private void _replacePortletPermissions(
			Layout layout, String oldPortletId, String newPortletId)
		throws Exception {

		String oldPortletName = PortletIdCodec.decodePortletName(oldPortletId);
		String oldPrimKey = PortletPermissionUtil.getPrimaryKey(
			layout.getPlid(), oldPortletId);

		String newPortletName = PortletIdCodec.decodePortletName(newPortletId);

		Map<Long, Set<String>> roleIdsToActionIds =
			_resourcePermissionLocalService.
				getAvailableResourcePermissionActionIds(
					layout.getCompanyId(), oldPortletName,
					ResourceConstants.SCOPE_INDIVIDUAL, oldPrimKey,
					_resourceActions.getPortletResourceActions(newPortletName));

		String newPrimKey = PortletPermissionUtil.getPrimaryKey(
			layout.getPlid(), newPortletId);

		if (roleIdsToActionIds.isEmpty()) {
			_resourceLocalService.addResources(
				layout.getCompanyId(), layout.getGroupId(), 0, newPortletName,
				newPrimKey, true, true, true);
		}
		else {
			_resourcePermissionLocalService.setResourcePermissions(
				layout.getCompanyId(), newPortletName,
				ResourceConstants.SCOPE_INDIVIDUAL, newPrimKey,
				HashMapBuilder.put(
					roleIdsToActionIds.keySet(),
					key -> ArrayUtil.toStringArray(roleIdsToActionIds.get(key))
				).build());
		}

		_resourceLocalService.deleteResource(
			layout.getCompanyId(), oldPortletName,
			ResourceConstants.SCOPE_INDIVIDUAL, oldPrimKey);
	}

	private void _replaceWebContentDisplay(
			CMSMigrationContext cmsMigrationContext,
			Map<Long, List<Long>> fragmentEntryLinkIdsMap, Layout layout,
			String portletId)
		throws Exception {

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);

		JournalArticle journalArticle = _getJournalArticle(
			layout, portletPreferences);

		if (journalArticle == null) {
			return;
		}

		ObjectEntry objectEntry = cmsMigrationContext.getObjectEntry(
			JournalArticle.class.getName(),
			journalArticle.getResourcePrimKey());

		if (objectEntry == null) {
			return;
		}

		String ddmTemplateKey = portletPreferences.getValue(
			"ddmTemplateKey", null);

		if (Validator.isNull(ddmTemplateKey)) {
			ddmTemplateKey = journalArticle.getDDMTemplateKey();
		}

		long templateEntryId = 0;

		if (Validator.isNull(ddmTemplateKey)) {
			templateEntryId =
				_journalTemplateMigrator.getDefaultTemplateEntryId(
					cmsMigrationContext, journalArticle.getDDMStructure());
		}
		else {
			templateEntryId = _infoItemReferenceMapper.getTemplateEntryId(
				cmsMigrationContext, journalArticle.getDDMStructure(),
				ddmTemplateKey);

			if (templateEntryId == 0) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						"The template ", ddmTemplateKey, " of the web content ",
						journalArticle.getArticleId(), " on ",
						CMSMigrationLayoutUtil.getDescription(layout),
						" was not migrated")
				);
			}
		}

		if (layout.isTypeContent()) {
			if (!_replaceWithContentDisplayFragment(
					cmsMigrationContext, fragmentEntryLinkIdsMap, layout,
					objectEntry, portletId, templateEntryId)) {

				return;
			}
		}
		else {
			_replaceWithAssetPublisher(
				cmsMigrationContext, layout, objectEntry, portletId,
				portletPreferences, templateEntryId);
		}

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"widgets"
		);
	}

	private void _replaceWithAssetPublisher(
			CMSMigrationContext cmsMigrationContext, Layout layout,
			ObjectEntry objectEntry, String portletId,
			PortletPreferences portletPreferences, long templateEntryId)
		throws Exception {

		Document document = _saxReader.createDocument(StringPool.UTF8);

		Element assetEntryElement = document.addElement("asset-entry");

		Element assetEntryTypeElement = assetEntryElement.addElement(
			"asset-entry-type");

		ObjectDefinition objectDefinition =
			_infoItemReferenceMapper.getObjectDefinition(objectEntry);

		assetEntryTypeElement.addText(objectDefinition.getClassName());

		Element assetEntryUuidElement = assetEntryElement.addElement(
			"asset-entry-uuid");

		assetEntryUuidElement.addText(objectEntry.getUuid());

		Map<String, String[]> preferences = _copyDecorationPreferences(
			portletPreferences);

		preferences.put(
			"assetEntryXml",
			new String[] {document.formattedString(StringPool.BLANK)});

		String contentDisplayWidgetTemplateKey =
			_widgetTemplateGenerator.getContentDisplayWidgetTemplateKey(
				cmsMigrationContext);

		preferences.put(
			"displayStyle",
			new String[] {
				PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
					contentDisplayWidgetTemplateKey
			});

		Group sourceGroup = cmsMigrationContext.getSourceGroup();

		preferences.put(
			"displayStyleGroupExternalReferenceCode",
			new String[] {sourceGroup.getExternalReferenceCode()});

		preferences.put(
			"scopeIds",
			new String[] {
				_assetPublisherHelper.getScopeId(
					cmsMigrationContext.getDepotGroup(), layout.getGroupId())
			});
		preferences.put("selectionStyle", new String[] {"manual"});
		preferences.put("showAddContentButton", new String[] {"false"});

		if (templateEntryId > 0) {
			preferences.put(
				"templateEntryId",
				new String[] {String.valueOf(templateEntryId)});
		}

		_replacePortlet(layout, portletId, preferences);
	}

	private boolean _replaceWithContentDisplayFragment(
			CMSMigrationContext cmsMigrationContext,
			Map<Long, List<Long>> fragmentEntryLinkIdsMap, Layout layout,
			ObjectEntry objectEntry, String portletId, long templateEntryId)
		throws Exception {

		List<FragmentEntryLink> fragmentEntryLinks =
			_getPortletFragmentEntryLinks(layout, portletId);

		if (fragmentEntryLinks.isEmpty()) {
			return false;
		}

		ObjectDefinition objectDefinition =
			_infoItemReferenceMapper.getObjectDefinition(objectEntry);

		JSONObject itemSelectorJSONObject = JSONUtil.put(
			"className", objectDefinition.getClassName()
		).put(
			"classNameId",
			String.valueOf(
				_portal.getClassNameId(objectDefinition.getClassName()))
		).put(
			"classPK", String.valueOf(objectEntry.getObjectEntryId())
		);

		if (templateEntryId > 0) {
			itemSelectorJSONObject.put(
				"template",
				JSONUtil.put(
					"infoItemRendererKey",
					InfoItemReferenceMapper.TEMPLATE_INFO_ITEM_RENDERER_KEY
				).put(
					"templateKey", String.valueOf(templateEntryId)
				));
		}

		String editableValues = JSONUtil.put(
			"com.liferay.fragment.entry.processor.freemarker." +
				"FreeMarkerFragmentEntryProcessor",
			JSONUtil.put("itemSelector", itemSelectorJSONObject)
		).toString();

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			List<Long> fragmentEntryLinkIds =
				fragmentEntryLinkIdsMap.computeIfAbsent(
					fragmentEntryLink.getSegmentsExperienceId(),
					segmentsExperienceId -> new ArrayList<>());

			fragmentEntryLinkIds.add(
				fragmentEntryLink.getFragmentEntryLinkId());

			fragmentEntryLink.setEditableValues(editableValues);
			fragmentEntryLink.setRendererKey(
				"com.liferay.fragment.internal.renderer." +
					"ContentObjectFragmentRenderer");
			fragmentEntryLink.setType(FragmentConstants.TYPE_COMPONENT);

			_fragmentEntryLinkLocalService.updateFragmentEntryLink(
				fragmentEntryLink);
		}

		if (_isViewRestricted(layout, portletId)) {
			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					"The Web Content Display widget on ",
					CMSMigrationLayoutUtil.getDescription(layout),
					" restricted who can view it, and the Content Display ",
					"fragment that replaces it does not keep widget ",
					"permissions")
			);
		}

		_resourceLocalService.deleteResource(
			layout.getCompanyId(), PortletIdCodec.decodePortletName(portletId),
			ResourceConstants.SCOPE_INDIVIDUAL,
			PortletPermissionUtil.getPrimaryKey(layout.getPlid(), portletId));

		_portletPreferencesLocalService.deletePortletPreferences(
			PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(), portletId);

		return true;
	}

	private String _rewriteAssetEntryXml(
			CMSMigrationContext cmsMigrationContext, String assetEntryXml)
		throws Exception {

		Document document = _saxReader.read(assetEntryXml);

		Element rootElement = document.getRootElement();

		Element assetEntryTypeElement = rootElement.element("asset-entry-type");
		Element assetEntryUuidElement = rootElement.element("asset-entry-uuid");

		if ((assetEntryTypeElement == null) ||
			(assetEntryUuidElement == null)) {

			return assetEntryXml;
		}

		String sourceClassName = _infoItemReferenceMapper.getSourceClassName(
			assetEntryTypeElement.getText());

		if (sourceClassName == null) {
			return assetEntryXml;
		}

		AssetEntry assetEntry = null;

		for (long groupId :
				new long[] {
					cmsMigrationContext.getSourceGroupId(),
					_groupLocalService.getCompanyGroup(
						cmsMigrationContext.getCompanyId()
					).getGroupId()
				}) {

			assetEntry = _assetEntryLocalService.fetchEntry(
				groupId, assetEntryUuidElement.getText());

			if (assetEntry != null) {
				break;
			}
		}

		if (assetEntry == null) {
			return assetEntryXml;
		}

		ObjectEntry objectEntry = _infoItemReferenceMapper.getObjectEntry(
			cmsMigrationContext, sourceClassName, assetEntry.getClassPK());

		if (objectEntry == null) {
			return assetEntryXml;
		}

		ObjectDefinition objectDefinition =
			_infoItemReferenceMapper.getObjectDefinition(objectEntry);

		assetEntryTypeElement.setText(objectDefinition.getClassName());

		assetEntryUuidElement.setText(objectEntry.getUuid());

		return document.formattedString(StringPool.BLANK);
	}

	private void _rewriteAssetPublisher(
			CMSMigrationContext cmsMigrationContext, Layout layout,
			String portletId)
		throws Exception {

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);

		Set<String> scopeIds = new LinkedHashSet<>();

		Collections.addAll(
			scopeIds,
			portletPreferences.getValues(
				"scopeIds",
				new String[] {
					AssetPublisherHelper.SCOPE_ID_GROUP_PREFIX +
						layout.getGroupId()
				}));

		String label =
			"The Asset Publisher on " +
				CMSMigrationLayoutUtil.getDescription(layout);
		String selectionStyle = portletPreferences.getValue(
			"selectionStyle", "dynamic");

		boolean changed = false;

		if (selectionStyle.equals("manual")) {
			List<String> assetEntryXmls = new ArrayList<>();

			for (String assetEntryXml :
					portletPreferences.getValues(
						"assetEntryXml", new String[0])) {

				String newAssetEntryXml = _rewriteAssetEntryXml(
					cmsMigrationContext, assetEntryXml);

				if (!newAssetEntryXml.equals(assetEntryXml)) {
					changed = true;
				}

				assetEntryXmls.add(newAssetEntryXml);
			}

			if (changed) {
				portletPreferences.setValues(
					"assetEntryXml", assetEntryXmls.toArray(new String[0]));
			}
		}
		else if (selectionStyle.equals("dynamic") &&
				 (cmsMigrationContext.isRewriteSourceGroup() ||
				  scopeIds.contains(
					  _assetPublisherHelper.getScopeId(
						  cmsMigrationContext.getSourceGroup(),
						  layout.getGroupId())))) {

			Map<String, String[]> settings = new HashMap<>(
				portletPreferences.getMap());

			String originalSettings = _toString(settings);

			_assetQueryReferenceRewriter.rewrite(
				cmsMigrationContext, settings, label);

			if (!originalSettings.equals(_toString(settings))) {
				_rewriteAssetTagQueryRules(
					cmsMigrationContext, settings, label);

				for (Map.Entry<String, String[]> entry : settings.entrySet()) {
					portletPreferences.setValues(
						entry.getKey(), entry.getValue());
				}

				changed = true;
			}
		}

		if (!changed) {
			return;
		}

		scopeIds.add(
			_assetPublisherHelper.getScopeId(
				cmsMigrationContext.getDepotGroup(), layout.getGroupId()));

		portletPreferences.setValues(
			"scopeIds", scopeIds.toArray(new String[0]));

		_portletPreferencesLocalService.updatePreferences(
			PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(), portletId,
			portletPreferences);

		String displayStyle = portletPreferences.getValue(
			"displayStyle", StringPool.BLANK);

		if (displayStyle.startsWith(
				PortletDisplayTemplate.DISPLAY_STYLE_PREFIX)) {

			_widgetTemplateMigrator.registerWidgetTemplate(
				cmsMigrationContext, displayStyle,
				_getDisplayStyleGroupId(
					cmsMigrationContext, portletPreferences),
				label);
		}
		else if (displayStyle.equals("abstracts") ||
				 displayStyle.equals("full-content")) {

			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					label, " uses the ", displayStyle,
					" display style, which renders object entries with their ",
					"form view, so select a widget template to keep the look")
			);
		}

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"widgets"
		);
	}

	private void _rewriteAssetTagQueryRules(
		CMSMigrationContext cmsMigrationContext, Map<String, String[]> settings,
		String label) {

		for (int i = 0; true; i++) {
			String[] queryValues = settings.get("queryValues" + i);

			if (ArrayUtil.isEmpty(queryValues)) {
				return;
			}

			String queryName = _getValue(settings, "queryName" + i);

			if (queryName.equals("assetCategories") ||
				queryName.equals("keywords")) {

				continue;
			}

			String[] assetTagNames = StringUtil.split(
				StringUtil.merge(queryValues));

			String assetTagNamesString = StringUtil.merge(
				assetTagNames, StringPool.COMMA_AND_SPACE);

			if (!GetterUtil.getBoolean(
					_getValue(settings, "queryContains" + i))) {

				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						label, " hides content with the tags ",
						assetTagNamesString, ", which does not work for ",
						"migrated content, so migrated content with these ",
						"tags is still shown")
				);

				continue;
			}

			if (GetterUtil.getBoolean(
					_getValue(settings, "queryAndOperator" + i))) {

				continue;
			}

			settings.put("queryAndOperator" + i, new String[] {"true"});

			if (assetTagNames.length == 1) {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						label, " shows content with the tags ",
						assetTagNamesString, ", which does not work for ",
						"migrated content with Contains Any, so the filter ",
						"was changed to Contains All, which shows the same ",
						"content")
				);
			}
			else {
				cmsMigrationContext.getCMSMigrationReport(
				).addWarning(
					StringBundler.concat(
						label, " shows content with any of the tags ",
						assetTagNamesString, ", which does not work for ",
						"migrated content, so the filter was changed to ",
						"Contains All, which only shows content with every ",
						"one of these tags")
				);
			}
		}
	}

	private void _rewriteCustomFacet(
			CMSMigrationContext cmsMigrationContext, Layout layout,
			String portletId)
		throws Exception {

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);

		String aggregationField = portletPreferences.getValue(
			"aggregationField", StringPool.BLANK);

		if (!aggregationField.startsWith(DDMIndexer.DDM_FIELD_PREFIX)) {
			return;
		}

		String[] aggregationFieldParts = StringUtil.split(
			aggregationField, DDMIndexer.DDM_FIELD_SEPARATOR);

		if (aggregationFieldParts.length != 4) {
			return;
		}

		long ddmStructureId = GetterUtil.getLong(aggregationFieldParts[2]);

		ObjectDefinition objectDefinition =
			cmsMigrationContext.getObjectDefinition(
				JournalArticle.class.getName(), ddmStructureId);

		if (objectDefinition == null) {
			return;
		}

		DDMFormField ddmFormField = _getDDMFormField(
			_ddmStructureLocalService.getDDMStructure(ddmStructureId),
			aggregationFieldParts[3]);

		ObjectField objectField = null;

		if (ddmFormField != null) {
			objectField = _objectFieldLocalService.fetchObjectField(
				objectDefinition.getObjectDefinitionId(),
				CMSMigrationDDMFormFieldUtil.getObjectFieldName(ddmFormField));
		}

		String valueFieldName = null;

		if ((objectField != null) && objectField.isIndexed()) {
			valueFieldName = _getValueFieldName(objectField);
		}

		String label =
			"The Custom Facet on " +
				CMSMigrationLayoutUtil.getDescription(layout);

		if (valueFieldName == null) {
			cmsMigrationContext.getCMSMigrationReport(
			).addWarning(
				StringBundler.concat(
					label, " aggregates the structure field ", aggregationField,
					", which has no indexed object field counterpart, so it ",
					"only counts the classic content")
			);

			return;
		}

		portletPreferences.setValue(
			"aggregationField",
			StringBundler.concat(
				"nestedFieldArray.", objectField.getName(), StringPool.PERIOD,
				valueFieldName));

		_portletPreferencesLocalService.updatePreferences(
			PortletKeys.PREFS_OWNER_ID_DEFAULT,
			PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(), portletId,
			portletPreferences);

		cmsMigrationContext.getCMSMigrationReport(
		).addWarning(
			StringBundler.concat(
				label, " aggregates the migrated content instead of the ",
				"structure field ", aggregationField, ", so it no longer ",
				"counts the classic content")
		);

		cmsMigrationContext.getCMSMigrationReport(
		).increment(
			"widgets"
		);
	}

	private String _toString(Map<String, String[]> settings) {
		StringBuilder sb = new StringBuilder();

		for (Map.Entry<String, String[]> entry : settings.entrySet()) {
			sb.append(entry.getKey());
			sb.append(StringPool.EQUAL);
			sb.append(StringUtil.merge(entry.getValue()));
			sb.append(StringPool.NEW_LINE);
		}

		return sb.toString();
	}

	private final AssetEntryLocalService _assetEntryLocalService;
	private final AssetPublisherHelper _assetPublisherHelper;
	private final AssetQueryReferenceRewriter _assetQueryReferenceRewriter;
	private final DDMStructureLocalService _ddmStructureLocalService;
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;
	private final GroupLocalService _groupLocalService;
	private final InfoItemReferenceMapper _infoItemReferenceMapper;
	private final InformationTemplateGenerator _informationTemplateGenerator;
	private final JournalArticleLocalService _journalArticleLocalService;
	private final JournalTemplateMigrator _journalTemplateMigrator;
	private final JSONFactory _jsonFactory;
	private final LayoutLocalService _layoutLocalService;
	private final LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;
	private final LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;
	private final ObjectFieldLocalService _objectFieldLocalService;
	private final Portal _portal;
	private final PortletPreferencesLocalService
		_portletPreferencesLocalService;
	private final RepositoryLocalService _repositoryLocalService;
	private final ResourceActions _resourceActions;
	private final ResourceLocalService _resourceLocalService;
	private final ResourcePermissionLocalService
		_resourcePermissionLocalService;
	private final SAXReader _saxReader;
	private final WidgetTemplateGenerator _widgetTemplateGenerator;
	private final WidgetTemplateMigrator _widgetTemplateMigrator;

}