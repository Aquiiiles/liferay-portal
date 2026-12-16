/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.background.task.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyGroupRel;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyGroupRelLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.blogs.constants.BlogsPortletKeys;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.service.BlogsEntryLocalService;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.document.library.kernel.store.DLStoreUtil;
import com.liferay.dynamic.data.mapping.constants.DDMTemplateConstants;
import com.liferay.dynamic.data.mapping.form.field.type.constants.DDMFormFieldTypeConstants;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMFormFieldOptions;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.dynamic.data.mapping.test.util.DDMFormTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.dynamic.data.mapping.util.DDMUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.info.item.renderer.InfoItemRendererRegistry;
import com.liferay.info.item.renderer.InfoItemTemplatedRenderer;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.StyledLayoutStructureItem;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.constants.ObjectValidationRuleConstants;
import com.liferay.object.constants.ObjectValidationRuleSettingConstants;
import com.liferay.object.entry.folder.util.ObjectEntryFolderThreadLocal;
import com.liferay.object.exception.NoSuchObjectEntryFolderException;
import com.liferay.object.field.builder.AttachmentObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.service.ObjectValidationRuleLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.tree.constants.TreeConstants;
import com.liferay.object.validation.rule.setting.builder.ObjectValidationRuleSettingBuilder;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskExecutor;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskResult;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskThreadLocal;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.dao.orm.ProjectionFactoryUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.messaging.DestinationNames;
import com.liferay.portal.kernel.messaging.MessageBusInterceptor;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portletdisplaytemplate.PortletDisplayTemplateManager;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepositoryUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistryUtil;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.PortletPermissionUtil;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.template.TemplateConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleThreadLocal;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.display.template.PortletDisplayTemplate;
import com.liferay.reading.time.model.ReadingTimeEntry;
import com.liferay.reading.time.service.ReadingTimeEntryLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.template.model.TemplateEntry;
import com.liferay.template.service.TemplateEntryLocalService;

import jakarta.portlet.PortletPreferences;

import jakarta.servlet.DispatcherType;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.Serializable;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.GZIPInputStream;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Lino Alves
 */
@RunWith(Arquillian.class)
public class CMSMigrationBackgroundTaskExecutorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_depotEntry = _addDepotEntry();

		_originalObjectDefinitionIds = _getObjectDefinitionIds();
	}

	@After
	public void tearDown() throws Exception {
		for (long backgroundTaskId : _backgroundTaskIds) {
			_backgroundTaskLocalService.deleteBackgroundTask(backgroundTaskId);
		}

		if (_objectDefinition != null) {
			_objectDefinitionLocalService.deleteObjectDefinition(
				_objectDefinition.getObjectDefinitionId());
		}

		if (_relatedObjectDefinition != null) {
			_objectDefinitionLocalService.deleteObjectDefinition(
				_relatedObjectDefinition.getObjectDefinitionId());
		}

		_deleteDepotEntry(_depotEntry);

		for (long objectDefinitionId : _getObjectDefinitionIds()) {
			if (_originalObjectDefinitionIds.contains(objectDefinitionId)) {
				continue;
			}

			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.fetchObjectDefinition(
					objectDefinitionId);

			if (objectDefinition != null) {
				_deleteObjectDefinition(objectDefinition);
			}
		}
	}

	@Test
	public void testExecute() throws Exception {
		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			"<p>" + RandomTestUtil.randomString() + "</p>",
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(
			"CMS_MIGRATION_BLOGS_ENTRY",
			"CMS_MIGRATION_BLOGS_ENTRY_" + blogsEntry.getEntryId());

		Assert.assertEquals(
			blogsEntry.getTitle(), objectEntry.getTitleValue("en_US"));

		objectEntry = _getObjectEntry(fileEntry);

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertNotEquals(0L, values.get("file"));

		objectEntry = _getObjectEntry(journalArticle);

		Assert.assertEquals(
			journalArticle.getTitle(LocaleUtil.getSiteDefault()),
			objectEntry.getTitleValue(
				LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault())));

		_assertSuccessful(_execute(_group.getGroupId(), false));

		Assert.assertEquals(
			objectEntry.getObjectEntryId(),
			_getObjectEntry(
				journalArticle
			).getObjectEntryId());
	}

	@Test
	public void testExecuteWithAssetCategories() throws Exception {
		Group companyGroup = _groupLocalService.getCompanyGroup(
			_group.getCompanyId());

		AssetVocabulary globalAssetVocabulary = _addAssetVocabulary(
			companyGroup.getGroupId());

		DepotEntry depotEntry = _addDepotEntry();

		try {
			AssetVocabulary siteAssetVocabulary = _addAssetVocabulary(
				_group.getGroupId());

			AssetVocabulary spaceAssetVocabulary = _addAssetVocabulary(
				_group.getGroupId());

			_assetVocabularyGroupRelLocalService.addAssetVocabularyGroupRel(
				depotEntry.getGroupId(), spaceAssetVocabulary.getVocabularyId(),
				DepotConstants.TYPE_SPACE);

			AssetCategory globalAssetCategory = _addAssetCategory(
				globalAssetVocabulary);
			AssetCategory siteAssetCategory = _addAssetCategory(
				siteAssetVocabulary);
			AssetCategory spaceAssetCategory = _addAssetCategory(
				spaceAssetVocabulary);

			long[] assetCategoryIds = {
				globalAssetCategory.getCategoryId(),
				siteAssetCategory.getCategoryId(),
				spaceAssetCategory.getCategoryId()
			};

			JournalArticle journalArticle = _addJournalArticle(
				assetCategoryIds);

			_assertSuccessful(_execute(_group.getGroupId(), false));
			_assertSuccessful(_execute(_group.getGroupId(), false));

			Assert.assertArrayEquals(
				ArrayUtil.sortedUnique(assetCategoryIds),
				ArrayUtil.sortedUnique(_getAssetCategoryIds(journalArticle)));

			_assertAssetVocabularyGroupRelGroupIds(globalAssetVocabulary);
			_assertAssetVocabularyGroupRelGroupIds(
				siteAssetVocabulary, _depotEntry.getGroupId());
			_assertAssetVocabularyGroupRelGroupIds(
				spaceAssetVocabulary, depotEntry.getGroupId(),
				_depotEntry.getGroupId());
		}
		finally {
			_assetVocabularyLocalService.deleteVocabulary(
				globalAssetVocabulary);

			_deleteDepotEntry(depotEntry);
		}
	}

	@Test
	public void testExecuteWithAssetCategoriesAndSiteScopedObjectEntry()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		AssetCategory assetCategory = _addAssetCategory(
			_addAssetVocabulary(_group.getGroupId()));

		ObjectEntry objectEntry = _addObjectEntry(
			new long[] {assetCategory.getCategoryId()}, _group.getGroupId(),
			objectFieldName, RandomTestUtil.randomString());

		_assertAssetCategoryIds(objectEntry, assetCategory.getCategoryId());

		_addJournalArticle(assetCategory.getCategoryId());

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {assetCategory.getCategoryId()});

		objectEntry = _objectEntryLocalService.updateObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(), objectEntry.getValues(),
			serviceContext);

		_assertAssetCategoryIds(objectEntry, assetCategory.getCategoryId());
	}

	@Test
	public void testExecuteWithAttachmentWithDisallowedFileExtension()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		JournalArticle journalArticle = _addJournalArticleWithImage(
			RandomTestUtil.randomString(), fileEntry,
			LocaleUtil.getSiteDefault());

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					_PID_DL_CONFIGURATION,
					HashMapDictionaryBuilder.<String, Object>put(
						"fileExtensions", new String[] {".pdf"}
					).build())) {

			_assertSuccessful(_execute(_group.getGroupId(), false));
		}

		FileEntry attachmentFileEntry = _getAttachmentFileEntry(fileEntry);

		Assert.assertEquals(
			fileEntry.getExtension(), attachmentFileEntry.getExtension());

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			attachmentFileEntry.getFileEntryId(),
			GetterUtil.getLong(values.get("image")));
	}

	@Test
	public void testExecuteWithBlogsEntryReadingTime() throws Exception {
		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			_getContent(530),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ReadingTimeEntry readingTimeEntry =
			_readingTimeEntryLocalService.fetchReadingTimeEntry(
				_getObjectEntry(
					"CMS_MIGRATION_BLOGS_ENTRY",
					"CMS_MIGRATION_BLOGS_ENTRY_" + blogsEntry.getEntryId()));

		Assert.assertEquals(120000, readingTimeEntry.getReadingTime());
	}

	@Test
	public void testExecuteWithBlogsEntryWithoutReadingTimeEntry()
		throws Exception {

		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			_getContent(530),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_readingTimeEntryLocalService.deleteReadingTimeEntry(blogsEntry);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		Assert.assertNull(
			_readingTimeEntryLocalService.fetchReadingTimeEntry(blogsEntry));

		ReadingTimeEntry readingTimeEntry =
			_readingTimeEntryLocalService.fetchReadingTimeEntry(
				_getObjectEntry(
					"CMS_MIGRATION_BLOGS_ENTRY",
					"CMS_MIGRATION_BLOGS_ENTRY_" + blogsEntry.getEntryId()));

		Assert.assertEquals(120000, readingTimeEntry.getReadingTime());
	}

	@Test
	public void testExecuteWithCheckboxDDMFormField() throws Exception {
		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"checkbox", "checkbox", DDMFormFieldTypeConstants.CHECKBOX,
				"boolean", false, false, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), _portal.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL,
			"${getterUtil.getBoolean(checkbox.getData())?c}", LocaleUtil.US);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringBundler.concat(
					"<root available-locales=\"en_US\" ",
					"default-locale=\"en_US\">",
					"<dynamic-element field-reference=\"checkbox\" ",
					"index-type=\"keyword\" instance-id=\"",
					RandomTestUtil.randomString(8),
					"\" name=\"checkbox\" type=\"checkbox\"><dynamic-content ",
					"language-id=\"en_US\"><![CDATA[true]]></dynamic-content>",
					"</dynamic-element></root>"),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		String content = _render(ddmTemplate, _getObjectEntry(journalArticle));

		Assert.assertTrue(content, content.contains(">true</div>"));
	}

	@Test
	public void testExecuteWithDefaultResourcePermissions() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		Assert.assertTrue(_hasViewResourcePermission(objectEntry, guestRole));

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_setResourcePermissions(
			objectEntry.getModelClassName(), objectEntry.getObjectEntryId(),
			_role, ActionKeys.VIEW);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		Assert.assertTrue(_hasViewResourcePermission(objectEntry, _role));
	}

	@Test
	public void testExecuteWithDocumentLibraryWidgets() throws Exception {
		Layout layout1 = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout1, PortletKeys.DOCUMENT_LIBRARY, new HashMap<>());

		Layout layout2 = LayoutTestUtil.addTypePortletLayout(_group);

		_groupLocalService.checkScopeGroup(
			layout2, TestPropsValues.getUserId());

		LayoutTestUtil.addPortletToLayout(
			layout2, PortletKeys.DOCUMENT_LIBRARY,
			HashMapBuilder.put(
				"lfrScopeLayoutUuid", new String[] {layout2.getUuid()}
			).put(
				"lfrScopeType", new String[] {"layout"}
			).build());

		Repository repository = PortletFileRepositoryUtil.addPortletRepository(
			_group.getGroupId(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Layout layout3 = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout3, PortletKeys.DOCUMENT_LIBRARY,
			HashMapBuilder.put(
				"selectedGroupExternalReferenceCode",
				new String[] {_group.getExternalReferenceCode()}
			).put(
				"selectedRepositoryExternalReferenceCode",
				new String[] {repository.getExternalReferenceCode()}
			).build());

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		try {
			Group depotGroup = depotEntry.getGroup();

			Layout layout4 = LayoutTestUtil.addTypePortletLayout(_group);

			LayoutTestUtil.addPortletToLayout(
				layout4, PortletKeys.DOCUMENT_LIBRARY,
				HashMapBuilder.put(
					"selectedGroupExternalReferenceCode",
					new String[] {depotGroup.getExternalReferenceCode()}
				).build());

			BackgroundTaskResult backgroundTaskResult = _execute(
				HashMapBuilder.<String, Serializable>put(
					"depotEntryId", _depotEntry.getDepotEntryId()
				).put(
					"migrateBlogsEntries", true
				).put(
					"migrateFileEntries", false
				).put(
					"rewritePages", true
				).put(
					"sourceGroupId", _group.getGroupId()
				).build());

			_assertSuccessful(backgroundTaskResult);

			String statusMessage = backgroundTaskResult.getStatusMessage();

			Assert.assertFalse(
				statusMessage,
				statusMessage.contains(
					"The Documents and Media widget on the page"));

			backgroundTaskResult = _execute(_group.getGroupId(), true);

			_assertSuccessful(backgroundTaskResult);

			statusMessage = backgroundTaskResult.getStatusMessage();

			Assert.assertEquals(
				statusMessage, 1,
				StringUtil.count(
					statusMessage,
					"The Documents and Media widget on the page"));
			Assert.assertTrue(
				statusMessage,
				statusMessage.contains(
					_getDocumentLibraryWidgetWarning(layout1)));
		}
		finally {
			_deleteDepotEntry(depotEntry);
		}
	}

	@Test
	public void testExecuteWithEditPages() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		Group cmsGroup = _groupLocalService.getGroup(
			_group.getCompanyId(), GroupConstants.CMS);

		_addEditLayoutPageTemplateEntry(true, classNameId, cmsGroup);
		_addLayoutPageTemplateEntry(
			classNameId, cmsGroup, "LFR_CMS_COMPARE_" + classNameId);
		_addLayoutPageTemplateEntry(
			classNameId, cmsGroup, "LFR_CMS_TRANSLATION_" + classNameId);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		Assert.assertNull(
			_layoutPageTemplateEntryLocalService.
				fetchDefaultLayoutPageTemplateEntry(
					cmsGroup.getGroupId(), classNameId, 0));
		Assert.assertNull(
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				cmsGroup.getGroupId(), "LFR_CMS_COMPARE_" + classNameId));
		Assert.assertNull(
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				cmsGroup.getGroupId(), "LFR_CMS_TRANSLATION_" + classNameId));

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addEditLayoutPageTemplateEntry(false, classNameId, cmsGroup);

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"Kept the customized edit page of the structure " +
					objectDefinition.getExternalReferenceCode()));

		Assert.assertNotNull(
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()));
	}

	@Test
	public void testExecuteWithFileEntryDescription() throws Exception {
		String description = RandomTestUtil.randomString();

		FileEntry fileEntry = _addFileEntry(description);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		FileEntry attachmentFileEntry = _getAttachmentFileEntry(fileEntry);

		Assert.assertEquals(description, attachmentFileEntry.getDescription());
	}

	@Test
	public void testExecuteWithFileEntryLinkedFromJournalArticleContent()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"content", "content", DDMFormFieldTypeConstants.RICH_TEXT,
				"html", true, false, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		String adaptiveMediaURL = StringBundler.concat(
			"/o/adaptive-media/image/", fileEntry.getFileEntryId(),
			"/Preview-1000x0/", fileEntry.getTitle());
		String fileEntryIdAttribute =
			"data-fileentryid=\"" + fileEntry.getFileEntryId() + "\"";

		String friendlyURL = _dlURLHelper.getPreviewURL(
			fileEntry, fileEntry.getFileVersion(), null, StringPool.BLANK,
			false, false);

		Assert.assertTrue(friendlyURL, friendlyURL.startsWith("/documents/d/"));

		String uuidURL = StringBundler.concat(
			"/documents/", fileEntry.getGroupId(), "/", fileEntry.getFolderId(),
			"/", fileEntry.getTitle(), "/", fileEntry.getUuid());

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				DDMStructureTestUtil.getSampleStructuredContent(
					"content",
					Collections.singletonList(
						HashMapBuilder.put(
							LocaleUtil.US,
							StringBundler.concat(
								"<p><a href=\"", uuidURL, "\">",
								fileEntry.getTitle(), "</a><a href=\"",
								friendlyURL, "\">", fileEntry.getTitle(),
								"</a><img ", fileEntryIdAttribute, " src=\"",
								adaptiveMediaURL, "\" /></p>")
						).build()),
					LocaleUtil.toLanguageId(LocaleUtil.US)),
				ddmStructure.getStructureKey(), null);

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		ObjectEntry fileObjectEntry = _getObjectEntry(fileEntry);

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				_depotEntry.getGroupId(),
				fileObjectEntry.getObjectDefinitionId()));

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		JSONObject countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(1, countsJSONObject.getLong("file-entries"));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		Map<String, String> contentMap = (Map<String, String>)values.get(
			"content_i18n");

		String content = contentMap.get(LocaleUtil.toLanguageId(LocaleUtil.US));

		FileEntry attachmentFileEntry = _getAttachmentFileEntry(fileEntry);

		Assert.assertEquals(
			content, 3,
			StringUtil.count(
				content,
				_dlURLHelper.getPreviewURL(
					attachmentFileEntry, attachmentFileEntry.getFileVersion(),
					null, StringPool.BLANK, false, false)));
		Assert.assertTrue(
			content,
			content.contains(
				"data-fileentryid=\"" + attachmentFileEntry.getFileEntryId() +
					"\""));

		Assert.assertFalse(content, content.contains(adaptiveMediaURL));
		Assert.assertFalse(content, content.contains(fileEntryIdAttribute));
		Assert.assertFalse(content, content.contains(friendlyURL));
		Assert.assertFalse(content, content.contains(uuidURL));
	}

	@Test
	public void testExecuteWithGlobalSourceGroup() throws Exception {
		Group companyGroup = _groupLocalService.getCompanyGroup(
			_group.getCompanyId());

		JournalArticle globalJournalArticle = JournalTestUtil.addArticle(
			companyGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		try {
			JournalArticle journalArticle = JournalTestUtil.addArticle(
				_group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

			Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

			String globalPortletId = _addJournalContentPortlet(
				layout, globalJournalArticle);
			String portletId = _addJournalContentPortlet(
				layout, journalArticle);

			_assertSuccessful(_execute(companyGroup.getGroupId(), true));

			ObjectEntry objectEntry = _getObjectEntry(globalJournalArticle);

			Assert.assertEquals(
				globalJournalArticle.getTitle(LocaleUtil.getSiteDefault()),
				objectEntry.getTitleValue(
					LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault())));

			layout = _layoutLocalService.getLayout(layout.getPlid());

			LayoutTypePortlet layoutTypePortlet =
				(LayoutTypePortlet)layout.getLayoutType();

			List<String> portletIds = layoutTypePortlet.getPortletIds();

			String newPortletId = PortletIdCodec.encode(
				AssetPublisherPortletKeys.ASSET_PUBLISHER,
				PortletIdCodec.decodeInstanceId(globalPortletId));

			Assert.assertTrue(portletIds.contains(newPortletId));

			Assert.assertFalse(portletIds.contains(globalPortletId));
			Assert.assertTrue(portletIds.contains(portletId));

			PortletPreferences portletPreferences =
				_portletPreferencesLocalService.getPreferences(
					layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
					PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
					newPortletId);

			_assertContentDisplayAssetPublisher(
				objectEntry, portletPreferences);

			Assert.assertNotNull(
				_depotEntryGroupRelLocalService.
					fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
						_depotEntry.getDepotEntryId(), _group.getGroupId()));
		}
		finally {
			_journalArticleLocalService.deleteArticle(globalJournalArticle);
		}
	}

	@Test
	public void testExecuteWithGlobalSourceGroupAndDocumentLibraryWidgets()
		throws Exception {

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout1, PortletKeys.DOCUMENT_LIBRARY, new HashMap<>());

		Layout layout2 = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout2, PortletKeys.DOCUMENT_LIBRARY,
			HashMapBuilder.put(
				"lfrScopeType", new String[] {"company"}
			).build());

		Layout layout3 = LayoutTestUtil.addTypePortletLayout(_group);

		Group companyGroup = _groupLocalService.getCompanyGroup(
			_group.getCompanyId());

		LayoutTestUtil.addPortletToLayout(
			layout3, PortletKeys.DOCUMENT_LIBRARY,
			HashMapBuilder.put(
				"selectedGroupExternalReferenceCode",
				new String[] {companyGroup.getExternalReferenceCode()}
			).build());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), companyGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				companyGroup.getGroupId()));

		try {
			Layout layout4 = LayoutTestUtil.addTypePortletLayout(_group);

			LayoutTestUtil.addPortletToLayout(
				layout4, PortletKeys.DOCUMENT_LIBRARY,
				HashMapBuilder.put(
					"rootFolderExternalReferenceCode",
					new String[] {folder.getExternalReferenceCode()}
				).put(
					"selectedGroupExternalReferenceCode",
					new String[] {companyGroup.getExternalReferenceCode()}
				).build());

			Layout layout5 = LayoutTestUtil.addTypePortletLayout(_group);

			LayoutTestUtil.addPortletToLayout(
				layout5, PortletKeys.DOCUMENT_LIBRARY,
				HashMapBuilder.put(
					"lfrScopeType", new String[] {"company"}
				).put(
					"selectedGroupExternalReferenceCode",
					new String[] {_group.getExternalReferenceCode()}
				).build());

			Layout layout6 = LayoutTestUtil.addTypePortletLayout(_group);

			LayoutTestUtil.addPortletToLayout(
				layout6, PortletKeys.MEDIA_GALLERY_DISPLAY,
				HashMapBuilder.put(
					"selectedGroupExternalReferenceCode",
					new String[] {companyGroup.getExternalReferenceCode()}
				).build());

			Layout layout7 = LayoutTestUtil.addTypePortletLayout(_group);

			_groupLocalService.checkScopeGroup(
				layout7, TestPropsValues.getUserId());

			LayoutTestUtil.addPortletToLayout(
				layout7, PortletKeys.DOCUMENT_LIBRARY,
				HashMapBuilder.put(
					"lfrScopeLayoutUuid", new String[] {layout7.getUuid()}
				).put(
					"lfrScopeType", new String[] {"layout"}
				).build());

			_anotherGroup = GroupTestUtil.addGroup();

			GroupTestUtil.enableLocalStaging(_anotherGroup);

			ServiceContextThreadLocal.popServiceContext();

			Group stagingGroup = _anotherGroup.getStagingGroup();

			Layout layout8 = LayoutTestUtil.addTypePortletLayout(stagingGroup);

			LayoutTestUtil.addPortletToLayout(
				layout8, PortletKeys.DOCUMENT_LIBRARY,
				HashMapBuilder.put(
					"selectedGroupExternalReferenceCode",
					new String[] {stagingGroup.getExternalReferenceCode()}
				).build());

			Layout layout9 = LayoutTestUtil.addTypePortletLayout(stagingGroup);

			LayoutTestUtil.addPortletToLayout(
				layout9, PortletKeys.DOCUMENT_LIBRARY,
				HashMapBuilder.put(
					"selectedGroupExternalReferenceCode",
					new String[] {companyGroup.getExternalReferenceCode()}
				).build());

			BackgroundTaskResult backgroundTaskResult = _execute(
				companyGroup.getGroupId(), true);

			_assertSuccessful(backgroundTaskResult);

			String statusMessage = backgroundTaskResult.getStatusMessage();

			Assert.assertEquals(
				statusMessage, 5,
				StringUtil.count(
					statusMessage,
					"The Documents and Media widget on the page"));

			for (Layout layout :
					new Layout[] {
						layout2, layout3, layout4, layout6, layout9
					}) {

				Assert.assertTrue(
					statusMessage,
					statusMessage.contains(
						_getDocumentLibraryWidgetWarning(layout)));
			}
		}
		finally {
			_dlAppLocalService.deleteFolder(folder.getFolderId());
		}
	}

	@Test
	public void testExecuteWithHTMLDescription() throws Exception {
		String description = RandomTestUtil.randomString();
		Locale locale = LocaleUtil.getSiteDefault();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			HashMapBuilder.put(
				locale, RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				locale, "<p>" + description + "</p>"
			).build(),
			HashMapBuilder.put(
				locale, RandomTestUtil.randomString()
			).build(),
			locale, false, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			HashMapBuilder.put(
				LocaleUtil.toLanguageId(locale), description
			).build(),
			values.get("description_i18n"));
	}

	@Test
	public void testExecuteWithImageAlternativeText() throws Exception {
		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		String alternativeText = RandomTestUtil.randomString();
		Locale locale = LocaleUtil.getSiteDefault();

		JournalArticle journalArticle = _addJournalArticleWithImage(
			alternativeText, fileEntry, locale);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		FileEntry attachmentFileEntry = _dlAppLocalService.getFileEntry(
			GetterUtil.getLong(values.get("image")));

		Assert.assertEquals(
			alternativeText, attachmentFileEntry.getDescription());

		Assert.assertEquals(
			HashMapBuilder.put(
				LocaleUtil.toLanguageId(locale), alternativeText
			).build(),
			values.get("imageAlt_i18n"));
	}

	@Test
	public void testExecuteWithImageAlternativeTextWhenFileEntryHasDescription()
		throws Exception {

		String description = RandomTestUtil.randomString();

		FileEntry fileEntry = _addFileEntry(description);

		JournalArticle journalArticle = _addJournalArticleWithImage(
			RandomTestUtil.randomString(), fileEntry,
			LocaleUtil.getSiteDefault());

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		FileEntry attachmentFileEntry = _dlAppLocalService.getFileEntry(
			GetterUtil.getLong(values.get("image")));

		Assert.assertEquals(description, attachmentFileEntry.getDescription());
	}

	@Test
	public void testExecuteWithIndexReadOnly() throws Exception {
		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			"<p>" + RandomTestUtil.randomString() + "</p>",
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		_assertNotSearchable(
			_getObjectEntry(
				"CMS_MIGRATION_BLOGS_ENTRY",
				"CMS_MIGRATION_BLOGS_ENTRY_" + blogsEntry.getEntryId()));
		_assertNotSearchable(_getObjectEntry(fileEntry));
		_assertNotSearchable(_getObjectEntry(journalArticle));

		FileEntry attachmentFileEntry = _getAttachmentFileEntry(fileEntry);

		_assertNotSearchable(
			DLFileEntry.class.getName(), attachmentFileEntry.getFileEntryId(),
			attachmentFileEntry.getGroupId());
	}

	@Test
	public void testExecuteWithJournalArticleDates() throws Exception {
		_testExecuteWithJournalArticleDates(
			JournalTestUtil.addArticle(
				_group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID));
	}

	@Test
	public void testExecuteWithJournalArticleDatesAndContentLinks()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"content", "content", DDMFormFieldTypeConstants.RICH_TEXT,
				"html", true, false, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		JournalArticle linkedJournalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_testExecuteWithJournalArticleDates(
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				DDMStructureTestUtil.getSampleStructuredContent(
					"content",
					Collections.singletonList(
						HashMapBuilder.put(
							LocaleUtil.US,
							StringBundler.concat(
								"<p><a href=\"/w/",
								linkedJournalArticle.getUrlTitle(), "\">",
								RandomTestUtil.randomString(), "</a></p>")
						).build()),
					LocaleUtil.toLanguageId(LocaleUtil.US)),
				ddmStructure.getStructureKey(), null));
	}

	@Test
	public void testExecuteWithJournalArticlePriority() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			JournalArticle.class.getName(),
			journalArticle.getResourcePrimKey());

		assetEntry.setPriority(2.5);

		_assetEntryLocalService.updateAssetEntry(assetEntry);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		assetEntry = _assetEntryLocalService.getEntry(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		Assert.assertEquals(2.5, assetEntry.getPriority(), 0);
	}

	@Test
	public void testExecuteWithJournalArticlePriorityAndContentLinks()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"content", "content", DDMFormFieldTypeConstants.RICH_TEXT,
				"html", true, false, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		JournalArticle linkedJournalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		String link = "/w/" + linkedJournalArticle.getUrlTitle();

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				DDMStructureTestUtil.getSampleStructuredContent(
					"content",
					Collections.singletonList(
						HashMapBuilder.put(
							LocaleUtil.US,
							StringBundler.concat(
								"<p><a href=\"", link, "\">",
								RandomTestUtil.randomString(), "</a></p>")
						).build()),
					LocaleUtil.toLanguageId(LocaleUtil.US)),
				ddmStructure.getStructureKey(), null);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			JournalArticle.class.getName(),
			journalArticle.getResourcePrimKey());

		assetEntry.setPriority(2.5);

		_assetEntryLocalService.updateAssetEntry(assetEntry);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(
			"CMS_MIGRATION_DDM_STRUCTURE_" + journalArticle.getDDMStructureId(),
			"CMS_MIGRATION_JOURNAL_ARTICLE_" +
				journalArticle.getResourcePrimKey());

		Map<String, Serializable> values = objectEntry.getValues();

		for (Serializable value : values.values()) {
			String valueString = String.valueOf(value);

			Assert.assertFalse(valueString, valueString.contains(link));
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		assetEntry = _assetEntryLocalService.getEntry(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		Assert.assertEquals(2.5, assetEntry.getPriority(), 0);
	}

	@Test
	public void testExecuteWithLongFolderNames() throws Exception {
		int maxLength = ModelHintsUtil.getMaxLength(
			ObjectEntryFolder.class.getName(), "name");

		String name = RandomTestUtil.randomString(maxLength);

		Folder folder1 = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, name + "1",
			StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
		Folder folder2 = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, name + "2",
			StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_execute(_group.getGroupId(), false));

		for (Folder folder : new Folder[] {folder1, folder2}) {
			ObjectEntryFolder objectEntryFolder =
				_objectEntryFolderLocalService.
					getObjectEntryFolderByExternalReferenceCode(
						"CMS_MIGRATION_DL_FOLDER_" + folder.getFolderId(),
						_depotEntry.getGroupId(), _group.getCompanyId());

			String suffix = StringPool.DASH + folder.getFolderId();

			Assert.assertEquals(
				name.substring(0, maxLength - suffix.length()) + suffix,
				objectEntryFolder.getName());
		}
	}

	@Test
	public void testExecuteWithLongSelectDDMFormFieldOptions()
		throws Exception {

		int maxLength = ModelHintsUtil.getMaxLength(
			ListTypeEntry.class.getName(), "key");

		String optionValue = RandomTestUtil.randomString(maxLength);

		String[] optionValues = {optionValue + "1", optionValue + "2"};

		DDMStructure ddmStructure = _addSelectDDMStructure(optionValues);

		Map<String, JournalArticle> journalArticlesByOptionValue =
			new HashMap<>();

		for (String curOptionValue : optionValues) {
			journalArticlesByOptionValue.put(
				curOptionValue,
				JournalTestUtil.addArticleWithXMLContent(
					_group.getGroupId(),
					DDMStructureTestUtil.getSampleStructuredContent(
						"choice", "[\"" + curOptionValue + "\"]"),
					ddmStructure.getStructureKey(), null));
		}

		_assertSuccessful(_execute(_group.getGroupId(), false));

		for (Map.Entry<String, JournalArticle> entry :
				journalArticlesByOptionValue.entrySet()) {

			String curOptionValue = entry.getKey();

			ObjectEntry objectEntry = _getObjectEntry(entry.getValue());

			Map<String, Serializable> values = objectEntry.getValues();

			String suffix = Integer.toHexString(curOptionValue.hashCode());

			Assert.assertEquals(
				curOptionValue.substring(0, maxLength - suffix.length()) +
					suffix,
				values.get("choice"));
		}
	}

	@Test
	public void testExecuteWithLongSmallImageURL() throws Exception {
		String smallImageURL = RandomTestUtil.randomString(300);

		JournalArticle journalArticle = _addJournalArticleWithSmallImageURL(
			DDMStructureTestUtil.addStructure(
				_group.getGroupId(), JournalArticle.class.getName(),
				DDMFormTestUtil.createDDMForm("name")),
			smallImageURL);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(smallImageURL, values.get("smallImageURL"));
	}

	@Test
	public void testExecuteWithLongSmallImageURLAndTextObjectField()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(),
			DDMFormTestUtil.createDDMForm("name"));

		JournalArticle journalArticle = _addJournalArticleWithSmallImageURL(
			ddmStructure, RandomTestUtil.randomString());

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		_objectFieldLocalService.deleteObjectField(
			_objectFieldLocalService.getObjectField(
				objectEntry.getObjectDefinitionId(), "smallImageURL"));

		_objectFieldLocalService.addCustomObjectField(
			null, TestPropsValues.getUserId(), 0,
			objectEntry.getObjectDefinitionId(),
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, null, false, false, null,
			Collections.singletonMap(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()),
			false, "smallImageURL", ObjectFieldConstants.READ_ONLY_FALSE, null,
			false, false,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_MAX_LENGTH
				).value(
					"100"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_SHOW_COUNTER
				).value(
					"true"
				).build()));

		journalArticle = _addJournalArticleWithSmallImageURL(
			ddmStructure, RandomTestUtil.randomString(150));

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"Skipped the small image URL of the entry ",
					"CMS_MIGRATION_JOURNAL_ARTICLE_",
					journalArticle.getResourcePrimKey(),
					" because it exceeds 100 characters")));

		objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertTrue(Validator.isNull(values.get("smallImageURL")));
	}

	@Test
	public void testExecuteWithMissingContentsFolder() throws Exception {
		_dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		try (SafeCloseable safeCloseable =
				ObjectEntryFolderThreadLocal.
					setForceDeleteSystemObjectEntryFolderWithSafeCloseable(
						true)) {

			_objectEntryFolderLocalService.
				deleteObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
					_depotEntry.getGroupId(), _depotEntry.getCompanyId());
		}

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.cms.migration.web.internal.background.task." +
					"CMSMigrationBackgroundTaskExecutor",
				LoggerTestUtil.ERROR)) {

			BackgroundTaskResult backgroundTaskResult = _execute(
				_group.getGroupId(), false);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());

			LogEntry logEntry = logEntries.get(0);

			Assert.assertTrue(
				logEntry.getThrowable() instanceof
					NoSuchObjectEntryFolderException);

			String statusMessage = backgroundTaskResult.getStatusMessage();

			Assert.assertEquals(
				statusMessage, BackgroundTaskConstants.STATUS_FAILED,
				backgroundTaskResult.getStatus());
			Assert.assertTrue(
				statusMessage, statusMessage.contains("The migration stopped"));

			JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
				statusMessage);

			JSONObject countsJSONObject = jsonObject.getJSONObject("counts");

			Assert.assertEquals(
				statusMessage, 1, countsJSONObject.getLong("folders"));
		}
	}

	@Test
	public void testExecuteWithMissingFileEntryContent() throws Exception {
		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		DLFileEntry dlFileEntry = (DLFileEntry)fileEntry.getModel();

		DLStoreUtil.deleteFile(
			dlFileEntry.getCompanyId(), dlFileEntry.getDataRepositoryId(),
			dlFileEntry.getName());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertEquals(
			statusMessage, BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
			backgroundTaskResult.getStatus());
		Assert.assertTrue(
			statusMessage,
			statusMessage.contains("Unable to migrate the document"));
	}

	@Test
	public void testExecuteWithNumericDDMFormField() throws Exception {
		DDMForm ddmForm = DDMFormTestUtil.createDDMForm("name");

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"numeric", "numeric", DDMFormFieldTypeConstants.NUMERIC,
				"double", false, false, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				DDMStructureTestUtil.getSampleStructuredContent(),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectEntry.getObjectDefinitionId(), "numeric");

		Assert.assertEquals(
			ObjectFieldConstants.DB_TYPE_DOUBLE, objectField.getDBType());
		Assert.assertTrue(Validator.isNull(objectField.getIndexedLanguageId()));
	}

	@Test
	public void testExecuteWithRemovedDDMFormFieldOption() throws Exception {
		String optionValue = RandomTestUtil.randomString();
		String removedOptionValue = RandomTestUtil.randomString();

		DDMStructure ddmStructure = _addSelectDDMStructure(
			optionValue, removedOptionValue);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				DDMStructureTestUtil.getSampleStructuredContent(
					"choice", "[\"" + removedOptionValue + "\"]"),
				ddmStructure.getStructureKey(), null);

		DDMForm ddmForm = ddmStructure.getDDMForm();

		Map<String, DDMFormField> ddmFormFieldsMap =
			ddmForm.getDDMFormFieldsMap(false);

		DDMFormField ddmFormField = ddmFormFieldsMap.get("choice");

		DDMFormFieldOptions ddmFormFieldOptions = new DDMFormFieldOptions();

		ddmFormFieldOptions.addOptionLabel(
			optionValue, LocaleUtil.US, optionValue);

		ddmFormField.setDDMFormFieldOptions(ddmFormFieldOptions);

		_ddmStructureLocalService.updateStructure(
			TestPropsValues.getUserId(), ddmStructure.getStructureId(), ddmForm,
			DDMUtil.getDefaultDDMFormLayout(ddmForm),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(removedOptionValue, values.get("choice"));
	}

	@Test
	public void testExecuteWithRepeatableDDMFormFieldAsJSONAndThenAsRepeatableGroup()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"text", "text", DDMFormFieldTypeConstants.TEXT, "string", false,
				true, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), _portal.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL,
			"<#list text.getSiblings() as item>[${item.getData()}]</#list>",
			LocaleUtil.US);

		String[] texts = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), _getTextsContent(texts),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		String text = GetterUtil.getString(values.get("text"));

		Assert.assertTrue(text, text.contains(texts[0]));

		String[] newTexts = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		journalArticle = JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(),
			_getTextsContent(newTexts), false, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true, false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"as a repeatable group and deleted the JSON field text"));

		Assert.assertNull(
			_objectFieldLocalService.fetchObjectField(
				objectEntry.getObjectDefinitionId(), "text"));

		List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
			objectEntry);

		Assert.assertEquals(
			itemObjectEntries.toString(), newTexts.length,
			itemObjectEntries.size());

		String content = _render(ddmTemplate, objectEntry);

		Assert.assertTrue(
			content,
			content.contains(
				StringBundler.concat(
					"[", newTexts[0], "][", newTexts[1], "]")));
		Assert.assertFalse(content, content.contains(texts[0]));

		backgroundTaskResult = _execute(
			_group.getGroupId(), false, false, true);

		_assertSuccessful(backgroundTaskResult);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		JSONObject countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(
			countsJSONObject.toString(), 1,
			countsJSONObject.getLong("journal-articles"));

		objectEntry = _getObjectEntry(journalArticle);

		values = objectEntry.getValues();

		text = GetterUtil.getString(values.get("text"));

		Assert.assertTrue(text, text.contains(newTexts[0]));
	}

	@Test
	public void testExecuteWithRepeatableDDMFormFieldAsRepeatableGroupAndResourcePermissions()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"text", "text", DDMFormFieldTypeConstants.TEXT, "string", false,
				true, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				_getTextsContent(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString()),
				ddmStructure.getStructureKey(), null);

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		_deleteResourcePermissions(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			guestRole);

		_assertSuccessful(_execute(_group.getGroupId(), true, false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
			objectEntry);

		Assert.assertEquals(
			itemObjectEntries.toString(), 2, itemObjectEntries.size());

		ObjectEntry itemObjectEntry = itemObjectEntries.get(0);

		ModelResourcePermission<ObjectEntry> modelResourcePermission =
			_objectEntryService.getModelResourcePermission(
				itemObjectEntry.getObjectDefinitionId());

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(
				_userLocalService.getGuestUser(_group.getCompanyId()));

		Assert.assertFalse(
			modelResourcePermission.contains(
				permissionChecker, itemObjectEntry, ActionKeys.VIEW));

		_setResourcePermissions(
			objectEntry.getModelClassName(), objectEntry.getObjectEntryId(),
			guestRole, ActionKeys.VIEW);

		Assert.assertTrue(
			modelResourcePermission.contains(
				permissionChecker, itemObjectEntry, ActionKeys.VIEW));
	}

	@Test
	public void testExecuteWithRepeatableDDMFormFieldAsRepeatableGroupAndThenAsJSON()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"text", "text", DDMFormFieldTypeConstants.TEXT, "string", false,
				true, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		String[] texts = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), _getTextsContent(texts),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), true, false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
			objectEntry);

		Assert.assertEquals(
			itemObjectEntries.toString(), texts.length,
			itemObjectEntries.size());

		String[] newTexts = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		journalArticle = JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(),
			_getTextsContent(newTexts), false, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains("as JSON and deleted the repeatable group"));

		List<ObjectRelationship> objectRelationships =
			_objectRelationshipLocalService.getObjectRelationships(
				objectEntry.getObjectDefinitionId(), true);

		Assert.assertEquals(
			objectRelationships.toString(), 0, objectRelationships.size());

		ObjectEntry itemObjectEntry = itemObjectEntries.get(0);

		Assert.assertNull(
			_objectDefinitionLocalService.fetchObjectDefinition(
				itemObjectEntry.getObjectDefinitionId()));

		for (ObjectEntry curItemObjectEntry : itemObjectEntries) {
			Assert.assertNull(
				_objectEntryLocalService.fetchObjectEntry(
					curItemObjectEntry.getObjectEntryId()));
		}

		objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		String text = GetterUtil.getString(values.get("text"));

		Assert.assertTrue(text, text.contains(newTexts[0]));
		Assert.assertTrue(text, text.contains(newTexts[1]));
		Assert.assertFalse(text, text.contains(texts[0]));

		JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(), _getTextsContent(),
			false, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_execute(_group.getGroupId(), false, false, true));

		objectEntry = _getObjectEntry(journalArticle);

		values = objectEntry.getValues();

		Assert.assertEquals("[]", values.get("text"));
	}

	@Test
	public void testExecuteWithRepeatableDDMFormFieldAsRepeatableGroupWithRemovedItems()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"text", "text", DDMFormFieldTypeConstants.TEXT, "string", false,
				true, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		String[] texts = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString()
		};

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), _getTextsContent(texts),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), true, false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
			objectEntry);

		Assert.assertEquals(
			itemObjectEntries.toString(), texts.length,
			itemObjectEntries.size());

		journalArticle = JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(),
			_getTextsContent(texts[0]), false, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_execute(_group.getGroupId(), true, false));

		itemObjectEntries = _getItemObjectEntries(objectEntry);

		Assert.assertEquals(
			itemObjectEntries.toString(), 1, itemObjectEntries.size());

		ObjectEntry itemObjectEntry = itemObjectEntries.get(0);

		Map<String, Serializable> values = itemObjectEntry.getValues();

		Assert.assertEquals(texts[0], GetterUtil.getString(values.get("text")));

		JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(),
			_getTextsContent(StringPool.BLANK), false, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_execute(_group.getGroupId(), true, false));

		Assert.assertEquals(
			Collections.emptyList(), _getItemObjectEntries(objectEntry));
	}

	@Test
	public void testExecuteWithRepeatableDDMFormFieldNestedBeyondMaximumDepth()
		throws Exception {

		DDMFormField parentDDMFormField = null;

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		for (int i = 1; i <= (TreeConstants.MAX_HEIGHT + 1); i++) {
			DDMFormField ddmFormField = DDMFormTestUtil.createDDMFormField(
				"level" + i, "level" + i, DDMFormFieldTypeConstants.TEXT,
				"string", false, true, false);

			if (parentDDMFormField == null) {
				ddmForm.addDDMFormField(ddmFormField);
			}
			else {
				parentDDMFormField.addNestedDDMFormField(ddmFormField);
			}

			parentDDMFormField = ddmFormField;
		}

		String leafName = StringUtil.randomId();

		parentDDMFormField.addNestedDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				leafName, leafName, DDMFormFieldTypeConstants.TEXT, "string",
				false, false, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		String dynamicElement = _getDynamicElement(
			RandomTestUtil.randomString(), leafName,
			DDMFormFieldTypeConstants.TEXT);

		for (int i = TreeConstants.MAX_HEIGHT + 1; i > 0; i--) {
			dynamicElement = _getDynamicElement(
				RandomTestUtil.randomString(), "level" + i,
				DDMFormFieldTypeConstants.TEXT, dynamicElement);
		}

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringBundler.concat(
					"<root available-locales=\"en_US\" ",
					"default-locale=\"en_US\">", dynamicElement, "</root>"),
				ddmStructure.getStructureKey(), null);

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true, false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"Migrated the repeatable field level",
					TreeConstants.MAX_HEIGHT + 1, "FieldSet of the structure ",
					ddmStructure.getStructureKey(),
					" as JSON because repeatable groups cannot be nested more ",
					"than ", TreeConstants.MAX_HEIGHT, " levels deep")));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		for (int i = 1; i <= TreeConstants.MAX_HEIGHT; i++) {
			List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
				objectEntry);

			Assert.assertEquals(
				itemObjectEntries.toString(), 1, itemObjectEntries.size());

			objectEntry = itemObjectEntries.get(0);
		}

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectEntry.getObjectDefinitionId(),
			"level" + (TreeConstants.MAX_HEIGHT + 1) + "FieldSet");

		Assert.assertEquals(
			ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
			objectField.getBusinessType());

		Assert.assertEquals(
			Collections.emptyList(),
			_objectRelationshipLocalService.getObjectRelationships(
				objectEntry.getObjectDefinitionId()));
	}

	@Test
	public void testExecuteWithRepeatableDDMFormFieldWithNestedRepeatableDDMFormFieldAsRepeatableGroups()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		DDMFormField accordionDDMFormField = DDMFormTestUtil.createDDMFormField(
			"accordion", "accordion", DDMFormFieldTypeConstants.TEXT, "string",
			false, true, false);

		DDMFormField accordionDescriptionDDMFormField =
			DDMFormTestUtil.createDDMFormField(
				"accordionDescription", "accordionDescription",
				DDMFormFieldTypeConstants.TEXT, "string", false, true, false);

		accordionDescriptionDDMFormField.addNestedDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"url", "url", DDMFormFieldTypeConstants.TEXT, "string", false,
				false, false));

		accordionDDMFormField.addNestedDDMFormField(
			accordionDescriptionDDMFormField);

		ddmForm.addDDMFormField(accordionDDMFormField);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), _portal.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL,
			StringBundler.concat(
				"<#list accordionFieldSet.getSiblings() as accordion>[",
				"${accordion.accordion.getData()}<#list ",
				"accordion.accordionDescriptionFieldSet.getSiblings() as ",
				"accordionDescription>(",
				"${accordionDescription.accordionDescription.getData()}|",
				"${accordionDescription.accordionDescriptionFieldSetFieldSet.",
				"url.getData()})</#list>]</#list>"),
			LocaleUtil.US);

		StringBundler sb = new StringBundler();

		sb.append("<root available-locales=\"en_US\" ");
		sb.append("default-locale=\"en_US\">");

		String[] accordions = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};
		String[][] accordionDescriptions = {
			{RandomTestUtil.randomString(), RandomTestUtil.randomString()},
			{RandomTestUtil.randomString()}
		};
		String[][] urls = {
			{RandomTestUtil.randomString(), RandomTestUtil.randomString()},
			{RandomTestUtil.randomString()}
		};

		StringBundler expectedContentSB = new StringBundler();

		for (int i = 0; i < accordions.length; i++) {
			expectedContentSB.append("[");
			expectedContentSB.append(accordions[i]);

			String[] accordionDescriptionDynamicElements =
				new String[accordionDescriptions[i].length];

			for (int j = 0; j < accordionDescriptions[i].length; j++) {
				accordionDescriptionDynamicElements[j] = _getDynamicElement(
					accordionDescriptions[i][j], "accordionDescription",
					DDMFormFieldTypeConstants.TEXT,
					_getDynamicElement(
						urls[i][j], "url", DDMFormFieldTypeConstants.TEXT));

				expectedContentSB.append("(");
				expectedContentSB.append(accordionDescriptions[i][j]);
				expectedContentSB.append("|");
				expectedContentSB.append(urls[i][j]);
				expectedContentSB.append(")");
			}

			expectedContentSB.append("]");

			sb.append(
				_getDynamicElement(
					accordions[i], "accordion", DDMFormFieldTypeConstants.TEXT,
					accordionDescriptionDynamicElements));
		}

		sb.append("</root>");

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), sb.toString(),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		_withNewDepotEntry(
			() -> {
				BackgroundTaskResult backgroundTaskResult = _execute(
					_group.getGroupId(), true, false);

				_assertSuccessful(backgroundTaskResult);

				String statusMessage = backgroundTaskResult.getStatusMessage();

				Assert.assertFalse(
					statusMessage, statusMessage.contains(" as JSON because"));

				ObjectEntry objectEntry = _getObjectEntry(journalArticle);

				List<ObjectRelationship> objectRelationships =
					_objectRelationshipLocalService.getObjectRelationships(
						objectEntry.getObjectDefinitionId());

				ObjectRelationship objectRelationship = objectRelationships.get(
					0);

				List<ObjectRelationship> nestedObjectRelationships =
					_objectRelationshipLocalService.getObjectRelationships(
						objectRelationship.getObjectDefinitionId2());

				ObjectRelationship nestedObjectRelationship =
					nestedObjectRelationships.get(0);

				String externalReferenceCode =
					nestedObjectRelationship.getExternalReferenceCode();

				Assert.assertTrue(
					externalReferenceCode,
					externalReferenceCode.length() <= 75);

				List<ObjectEntry> accordionObjectEntries =
					_getItemObjectEntries(objectEntry);

				Assert.assertEquals(
					accordionObjectEntries.toString(), accordions.length,
					accordionObjectEntries.size());

				for (int i = 0; i < accordions.length; i++) {
					ObjectEntry accordionObjectEntry =
						accordionObjectEntries.get(i);

					Map<String, Serializable> values =
						accordionObjectEntry.getValues();

					Assert.assertEquals(
						accordions[i],
						GetterUtil.getString(values.get("accordion")));

					List<ObjectEntry> accordionDescriptionObjectEntries =
						_getItemObjectEntries(accordionObjectEntry);

					Assert.assertEquals(
						accordionDescriptionObjectEntries.toString(),
						accordionDescriptions[i].length,
						accordionDescriptionObjectEntries.size());

					for (int j = 0; j < accordionDescriptions[i].length; j++) {
						ObjectEntry accordionDescriptionObjectEntry =
							accordionDescriptionObjectEntries.get(j);

						Map<String, Serializable> accordionDescriptionValues =
							accordionDescriptionObjectEntry.getValues();

						Assert.assertEquals(
							accordionDescriptions[i][j],
							GetterUtil.getString(
								accordionDescriptionValues.get(
									"accordionDescription")));
						Assert.assertEquals(
							urls[i][j],
							GetterUtil.getString(
								accordionDescriptionValues.get("url")));
					}
				}

				String content = _render(ddmTemplate, objectEntry);

				Assert.assertTrue(
					content, content.contains(expectedContentSB.toString()));
			});
	}

	@Test
	public void testExecuteWithRepeatableDocumentLibraryDDMFormFieldAsRepeatableGroup()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"document", "document",
				DDMFormFieldTypeConstants.DOCUMENT_LIBRARY, "document-library",
				false, true, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		FileEntry[] fileEntries = {
			_addFileEntry(null), _addFileEntry(null), _addFileEntry(null)
		};

		StringBundler sb = new StringBundler();

		sb.append("<root available-locales=\"en_US\" ");
		sb.append("default-locale=\"en_US\">");

		for (FileEntry fileEntry : fileEntries) {
			sb.append(
				_getDynamicElement(
					_getFileEntryData(fileEntry), "document",
					DDMFormFieldTypeConstants.DOCUMENT_LIBRARY));
		}

		sb.append(
			_getDynamicElement(
				JSONUtil.put(
					"title", RandomTestUtil.randomString()
				).toString(),
				"document", DDMFormFieldTypeConstants.DOCUMENT_LIBRARY));

		sb.append("</root>");

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), sb.toString(),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), true, false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Assert.assertNull(
			_objectFieldLocalService.fetchObjectField(
				objectEntry.getObjectDefinitionId(), "document"));

		List<ObjectRelationship> objectRelationships =
			_objectRelationshipLocalService.getObjectRelationships(
				objectEntry.getObjectDefinitionId());

		Assert.assertEquals(
			objectRelationships.toString(), 1, objectRelationships.size());

		ObjectRelationship objectRelationship = objectRelationships.get(0);

		Assert.assertTrue(objectRelationship.isEdge());
		Assert.assertEquals(
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			objectRelationship.getDeletionType());
		Assert.assertEquals(
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY,
			objectRelationship.getType());

		ObjectDefinition repeatableGroupObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectRelationship.getObjectDefinitionId2());

		Assert.assertFalse(
			repeatableGroupObjectDefinition.isAllowStandaloneObjectEntry());
		Assert.assertEquals(
			"CMS_MIGRATION_DDM_STRUCTURE_" + ddmStructure.getStructureId() +
				"_document",
			repeatableGroupObjectDefinition.getExternalReferenceCode());

		ObjectFolder objectFolder = _objectFolderLocalService.getObjectFolder(
			repeatableGroupObjectDefinition.getObjectFolderId());

		Assert.assertEquals(
			ObjectFolderConstants.
				EXTERNAL_REFERENCE_CODE_STRUCTURE_REPEATABLE_GROUPS,
			objectFolder.getExternalReferenceCode());

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			repeatableGroupObjectDefinition.getObjectDefinitionId(),
			"document");

		Assert.assertEquals(
			ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
			objectField.getBusinessType());

		List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
			objectEntry);

		Assert.assertEquals(
			itemObjectEntries.toString(), fileEntries.length + 1,
			itemObjectEntries.size());

		for (int i = 0; i < fileEntries.length; i++) {
			ObjectEntry itemObjectEntry = itemObjectEntries.get(i);

			Assert.assertEquals(
				StringBundler.concat(
					objectEntry.getExternalReferenceCode(), "_document_", i),
				itemObjectEntry.getExternalReferenceCode());

			Map<String, Serializable> values = itemObjectEntry.getValues();

			FileEntry fileEntry = _dlAppLocalService.getFileEntry(
				GetterUtil.getLong(values.get("document")));

			Assert.assertEquals(
				fileEntries[i].getFileName(), fileEntry.getFileName());
		}

		ObjectEntry itemObjectEntry = itemObjectEntries.get(fileEntries.length);

		Map<String, Serializable> values = itemObjectEntry.getValues();

		Assert.assertEquals(0, GetterUtil.getLong(values.get("document")));
	}

	@Test
	public void testExecuteWithRepeatableFieldsetDDMFormField()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		DDMFormField ddmFormField = DDMFormTestUtil.createDDMFormField(
			"fieldset", "fieldset", DDMFormFieldTypeConstants.FIELDSET,
			StringPool.BLANK, false, true, false);

		DDMFormTestUtil.addNestedTextDDMFormFields(ddmFormField, "text");

		ddmForm.addDDMFormField(ddmFormField);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), _portal.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL, RandomTestUtil.randomString(),
			LocaleUtil.US);

		String[] texts = {
			"<a href=\"https://www.liferay.com\">a</a> & b",
			RandomTestUtil.randomString(65000)
		};

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringBundler.concat(
					"<root available-locales=\"en_US\" ",
					"default-locale=\"en_US\">",
					_getDynamicElement(
						null, "fieldset", DDMFormFieldTypeConstants.FIELDSET,
						_getDynamicElement(
							texts[0], "text", DDMFormFieldTypeConstants.TEXT)),
					_getDynamicElement(
						null, "fieldset", DDMFormFieldTypeConstants.FIELDSET,
						_getDynamicElement(
							texts[1], "text", DDMFormFieldTypeConstants.TEXT)),
					"</root>"),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(
			"CMS_MIGRATION_DDM_STRUCTURE_" + ddmStructure.getStructureId(),
			"CMS_MIGRATION_JOURNAL_ARTICLE_" +
				journalArticle.getResourcePrimKey());

		Assert.assertNull(
			_objectFieldLocalService.fetchObjectField(
				objectEntry.getObjectDefinitionId(), "text"));

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectEntry.getObjectDefinitionId(), "fieldsetFieldSet");

		Assert.assertEquals(
			ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
			objectField.getBusinessType());

		Assert.assertEquals(
			Collections.emptyList(),
			_objectRelationshipLocalService.getObjectRelationships(
				objectEntry.getObjectDefinitionId()));

		Map<String, Serializable> values = objectEntry.getValues();

		JSONArray jsonArray = JSONFactoryUtil.createJSONArray(
			StringUtil.replace(
				GetterUtil.getString(values.get("fieldsetFieldSet")),
				new String[] {"&quot;", "&lt;", "&gt;", "&amp;"},
				new String[] {"\"", "<", ">", "&"}));

		Assert.assertEquals(texts.length, jsonArray.length());

		for (int i = 0; i < texts.length; i++) {
			Assert.assertEquals(
				texts[i],
				JSONUtil.getValueAsString(
					jsonArray.getJSONObject(i), "JSONArray/nestedFieldValues",
					"JSONObject/1", "JSONArray/nestedFieldValues",
					"JSONObject/0", "JSONObject/values", "Object/en_US"));
		}

		DDMTemplate migratedDDMTemplate =
			_ddmTemplateLocalService.getDDMTemplateByExternalReferenceCode(
				"CMS_MIGRATION_DDM_TEMPLATE_" + ddmTemplate.getTemplateId(),
				_group.getGroupId());

		String script = migratedDDMTemplate.getScript();

		Assert.assertFalse(
			script, script.contains("cmsMigrationTemplateContextHelper"));
	}

	@Test
	public void testExecuteWithRepeatableFieldsetDDMFormFieldAsRepeatableGroup()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		DDMFormField ddmFormField = DDMFormTestUtil.createDDMFormField(
			"fieldset", "fieldset", DDMFormFieldTypeConstants.FIELDSET,
			StringPool.BLANK, false, true, false);

		DDMFormTestUtil.addNestedTextDDMFormFields(ddmFormField, "text");

		ddmFormField.addNestedDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"image", "image", DDMFormFieldTypeConstants.IMAGE, "image",
				false, false, false));

		ddmForm.addDDMFormField(ddmFormField);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), _portal.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL,
			"<#list fieldsetFieldSet.getSiblings() as item>[" +
				"${item.fieldsetFieldSetFieldSet.text.getData()}]</#list>",
			LocaleUtil.US);

		StringBundler sb = new StringBundler();

		sb.append("<root available-locales=\"en_US\" ");
		sb.append("default-locale=\"en_US\">");

		FileEntry[] fileEntries = {_addFileEntry(null), _addFileEntry(null)};
		String[] texts = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		for (int i = 0; i < texts.length; i++) {
			sb.append(
				_getDynamicElement(
					null, "fieldset", DDMFormFieldTypeConstants.FIELDSET,
					_getDynamicElement(
						texts[i], "text", DDMFormFieldTypeConstants.TEXT),
					_getDynamicElement(
						_getFileEntryData(fileEntries[i]), "image",
						DDMFormFieldTypeConstants.IMAGE)));
		}

		sb.append("</root>");

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), sb.toString(),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		_withNewDepotEntry(
			() -> {
				BackgroundTaskResult backgroundTaskResult = _execute(
					_group.getGroupId(), true, false);

				_assertSuccessful(backgroundTaskResult);

				String statusMessage = backgroundTaskResult.getStatusMessage();

				Assert.assertTrue(
					statusMessage,
					statusMessage.contains(
						StringBundler.concat(
							"Migrated the repeatable field fieldsetFieldSet ",
							"of the structure ", ddmStructure.getStructureKey(),
							" as a repeatable group and kept the JSON field ",
							"fieldsetFieldSet")));

				ObjectEntry objectEntry = _getObjectEntry(journalArticle);

				Assert.assertNull(
					_objectFieldLocalService.fetchObjectField(
						objectEntry.getObjectDefinitionId(), "text"));

				List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
					objectEntry);

				Assert.assertEquals(
					itemObjectEntries.toString(), texts.length,
					itemObjectEntries.size());

				for (int i = 0; i < texts.length; i++) {
					ObjectEntry itemObjectEntry = itemObjectEntries.get(i);

					Map<String, Serializable> values =
						itemObjectEntry.getValues();

					Assert.assertEquals(
						texts[i], GetterUtil.getString(values.get("text")));

					FileEntry fileEntry = _dlAppLocalService.getFileEntry(
						GetterUtil.getLong(values.get("image")));

					Assert.assertEquals(
						fileEntries[i].getFileName(), fileEntry.getFileName());
				}

				String content = _render(ddmTemplate, objectEntry);

				Assert.assertTrue(
					content,
					content.contains(
						StringBundler.concat(
							"[", texts[0], "][", texts[1], "]")));
			});
	}

	@Test
	public void testExecuteWithRepeatableFieldsetDDMFormFieldWithUnsupportedDDMFormField()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		DDMFormField ddmFormField = DDMFormTestUtil.createDDMFormField(
			"fieldset", "fieldset", DDMFormFieldTypeConstants.FIELDSET,
			StringPool.BLANK, false, true, false);

		ddmFormField.addNestedDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"color", "color", DDMFormFieldTypeConstants.COLOR, "string",
				false, false, false));

		ddmForm.addDDMFormField(ddmFormField);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringBundler.concat(
					"<root available-locales=\"en_US\" ",
					"default-locale=\"en_US\">",
					_getDynamicElement(
						null, "fieldset", DDMFormFieldTypeConstants.FIELDSET,
						_getDynamicElement(
							RandomTestUtil.randomString(), "color",
							DDMFormFieldTypeConstants.COLOR)),
					"</root>"),
				ddmStructure.getStructureKey(), null);

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true, false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"Migrated the repeatable field fieldsetFieldSet of the ",
					"structure ", ddmStructure.getStructureKey(),
					" as JSON because it contains unsupported field types")));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectEntry.getObjectDefinitionId(), "fieldsetFieldSet");

		Assert.assertEquals(
			ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
			objectField.getBusinessType());

		Assert.assertEquals(
			Collections.emptyList(),
			_objectRelationshipLocalService.getObjectRelationships(
				objectEntry.getObjectDefinitionId()));
	}

	@Test
	public void testExecuteWithRepeatableNumericDDMFormFieldAsRepeatableGroup()
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"numeric", "numeric", DDMFormFieldTypeConstants.NUMERIC,
				"integer", false, true, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringBundler.concat(
					"<root available-locales=\"en_US\" ",
					"default-locale=\"en_US\">",
					_getDynamicElement(
						"0", "numeric", DDMFormFieldTypeConstants.NUMERIC),
					_getDynamicElement(
						StringPool.BLANK, "numeric",
						DDMFormFieldTypeConstants.NUMERIC),
					_getDynamicElement(
						"5", "numeric", DDMFormFieldTypeConstants.NUMERIC),
					"</root>"),
				ddmStructure.getStructureKey(), null);

		_assertSuccessful(_execute(_group.getGroupId(), true, false));

		List<ObjectEntry> itemObjectEntries = _getItemObjectEntries(
			_getObjectEntry(journalArticle));

		Assert.assertEquals(
			itemObjectEntries.toString(), 2, itemObjectEntries.size());

		ObjectEntry itemObjectEntry = itemObjectEntries.get(0);

		Map<String, Serializable> values = itemObjectEntry.getValues();

		Assert.assertEquals(0L, GetterUtil.getLong(values.get("numeric"), -1));

		itemObjectEntry = itemObjectEntries.get(1);

		values = itemObjectEntry.getValues();

		Assert.assertEquals(5L, GetterUtil.getLong(values.get("numeric")));
	}

	@Test
	public void testExecuteWithResourcePermissions() throws Exception {
		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		_deleteResourcePermissions(
			DLFileEntry.class.getName(), fileEntry.getFileEntryId(), guestRole);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_deleteResourcePermissions(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			guestRole);
		_deleteResourcePermissions(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			_roleLocalService.getRole(
				_group.getCompanyId(), RoleConstants.SITE_MEMBER));

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_setResourcePermissions(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			_role, ActionKeys.EXPIRE, ActionKeys.VIEW);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(fileEntry);

		Role depotMemberRole = _roleLocalService.getRole(
			_group.getCompanyId(), DepotRolesConstants.ASSET_LIBRARY_MEMBER);

		Assert.assertTrue(
			_hasViewResourcePermission(objectEntry, depotMemberRole));

		Assert.assertFalse(_hasViewResourcePermission(objectEntry, guestRole));

		objectEntry = _getObjectEntry(journalArticle);

		Assert.assertFalse(
			_hasViewResourcePermission(objectEntry, depotMemberRole));

		Assert.assertFalse(_hasViewResourcePermission(objectEntry, guestRole));
		Assert.assertEquals(
			Arrays.asList(ActionKeys.VIEW, ActionKeys.ADD_DISCUSSION),
			_resourcePermissionLocalService.
				getAvailableResourcePermissionActionIds(
					objectEntry.getCompanyId(), objectEntry.getModelClassName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(objectEntry.getObjectEntryId()),
					_role.getRoleId(),
					ResourceActionsUtil.getModelResourceActions(
						objectEntry.getModelClassName())));

		_setResourcePermissions(
			objectEntry.getModelClassName(), objectEntry.getObjectEntryId(),
			guestRole, ActionKeys.VIEW);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		Assert.assertTrue(_hasViewResourcePermission(objectEntry, guestRole));
		Assert.assertTrue(_hasViewResourcePermission(objectEntry, _role));
	}

	@Test
	public void testExecuteWithResourcePermissionsAndSiteRole()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		_deleteResourcePermissions(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			guestRole);

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);

		_setResourcePermissions(
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			_role, ActionKeys.VIEW);

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"Skipped the permissions of the role " + _role.getName()));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Role depotMemberRole = _roleLocalService.getRole(
			_group.getCompanyId(), DepotRolesConstants.ASSET_LIBRARY_MEMBER);

		Assert.assertTrue(
			_hasViewResourcePermission(objectEntry, depotMemberRole));

		Assert.assertFalse(_hasViewResourcePermission(objectEntry, guestRole));
		Assert.assertFalse(_hasViewResourcePermission(objectEntry, _role));
	}

	@Test
	public void testExecuteWithRewritePages() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Layout contentLayout = LayoutTestUtil.addTypeContentLayout(_group);

		FragmentEntryLink fragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				JSONUtil.put(
					"com.liferay.fragment.entry.processor.editable." +
						"EditableFragmentEntryProcessor",
					JSONUtil.put(
						"element-text",
						JSONUtil.put(
							"classNameId",
							String.valueOf(
								_portal.getClassNameId(JournalArticle.class))
						).put(
							"classPK",
							String.valueOf(journalArticle.getResourcePrimKey())
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "JournalArticle_title"
						))
				).toString(),
				contentLayout,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(contentLayout.getPlid()));

		Layout portletLayout = LayoutTestUtil.addTypePortletLayout(_group);

		String portletId = _addJournalContentPortlet(
			portletLayout, journalArticle);

		_assertSuccessful(_execute(_group.getGroupId(), true));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		fragmentEntryLink = _fragmentEntryLinkLocalService.getFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		JSONObject editableValuesJSONObject = JSONFactoryUtil.createJSONObject(
			fragmentEntryLink.getEditableValues());

		JSONObject elementTextJSONObject =
			editableValuesJSONObject.getJSONObject(
				"com.liferay.fragment.entry.processor.editable." +
					"EditableFragmentEntryProcessor"
			).getJSONObject(
				"element-text"
			);

		Assert.assertEquals(
			String.valueOf(
				_portal.getClassNameId(objectDefinition.getClassName())),
			elementTextJSONObject.getString("classNameId"));
		Assert.assertEquals(
			String.valueOf(objectEntry.getObjectEntryId()),
			elementTextJSONObject.getString("classPK"));
		Assert.assertEquals(
			"ObjectField_title", elementTextJSONObject.getString("fieldId"));

		portletLayout = _layoutLocalService.getLayout(portletLayout.getPlid());

		LayoutTypePortlet layoutTypePortlet =
			(LayoutTypePortlet)portletLayout.getLayoutType();

		String newPortletId = PortletIdCodec.encode(
			AssetPublisherPortletKeys.ASSET_PUBLISHER,
			PortletIdCodec.decodeInstanceId(portletId));

		Assert.assertTrue(
			layoutTypePortlet.getPortletIds(
			).contains(
				newPortletId
			));

		Assert.assertFalse(
			layoutTypePortlet.getPortletIds(
			).contains(
				portletId
			));

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				portletLayout.getCompanyId(),
				PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, portletLayout.getPlid(),
				newPortletId);

		_assertContentDisplayAssetPublisher(objectEntry, portletPreferences);

		String content = _renderAssetPublisherWidgetTemplate(
			portletLayout, objectEntry, "CMS-MIGRATION-CONTENT-DISPLAY");

		Assert.assertTrue(content, content.contains("class=\"asset-content\""));
		Assert.assertTrue(
			content, content.contains("class=\"journal-content-article\""));
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherTagFilters()
		throws Exception {

		String assetTagName = RandomTestUtil.randomString();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), LocaleUtil.getSiteDefault(), false,
			true, serviceContext);

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String excludedAssetTagName = RandomTestUtil.randomString();

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(JournalArticle.class))
				}
			).put(
				"anyClassTypeJournalArticleAssetRendererFactory",
				new String[] {
					String.valueOf(journalArticle.getDDMStructureId())
				}
			).put(
				"queryAndOperator0", new String[] {"false"}
			).put(
				"queryAndOperator1", new String[] {"false"}
			).put(
				"queryContains0", new String[] {"true"}
			).put(
				"queryContains1", new String[] {"false"}
			).put(
				"queryName0", new String[] {"assetTags"}
			).put(
				"queryName1", new String[] {"assetTags"}
			).put(
				"queryValues0", new String[] {assetTagName}
			).put(
				"queryValues1", new String[] {excludedAssetTagName}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		Assert.assertEquals(
			"true",
			_getAssetPublisherPreferenceValue(layout, "queryAndOperator0"));
		Assert.assertEquals(
			"false",
			_getAssetPublisherPreferenceValue(layout, "queryAndOperator1"));

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"shows content with the tags " + assetTagName));
		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"hides content with the tags " + excludedAssetTagName));
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplate()
		throws Exception {

		String coverImageCaption = RandomTestUtil.randomString();

		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), new Date(), false, false,
			new String[0], coverImageCaption, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		DDMTemplate ddmTemplate = _addWidgetTemplate(
			StringBundler.concat(
				"<#list entries as curEntry><#assign assetRenderer = ",
				"curEntry.getAssetRenderer() blogsEntry = ",
				"assetRenderer.getAssetObject() />",
				"${blogsEntry.getUrlTitle()}|",
				"${blogsEntry.getCoverImageCaption()}|${blogsEntry.title}",
				"</#list>"));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(BlogsEntry.class))
				}
			).put(
				"displayStyle",
				new String[] {
					PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
						ddmTemplate.getTemplateKey()
				}
			).put(
				"displayStyleGroupId",
				new String[] {String.valueOf(_group.getGroupId())}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		_assertNoWidgetTemplateWarning(
			backgroundTaskResult.getStatusMessage(), "must be adapted");

		ddmTemplate = _getMigratedWidgetTemplate(ddmTemplate);

		String script = ddmTemplate.getScript();

		Assert.assertFalse(
			script, script.contains("cmsMigrationTemplateContextHelper"));

		Assert.assertEquals(
			StringBundler.concat(
				blogsEntry.getUrlTitle(), StringPool.PIPE, coverImageCaption,
				StringPool.PIPE, blogsEntry.getTitle()),
			_renderAssetPublisherWidgetTemplate(
				blogsEntry, layout, ddmTemplate.getTemplateKey()));
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplateInAnotherSite()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_anotherGroup = GroupTestUtil.addGroup();

		String script = StringBundler.concat(
			"<#assign journalArticleLocalService = ",
			"serviceLocator.findService(\"com.liferay.journal.service.",
			"JournalArticleLocalService\") /><#list entries as curEntry>",
			"<#assign article = journalArticleLocalService.fetchLatestArticle(",
			"curEntry.getClassPK()) />${article.getTitle(locale)}</#list>");

		DDMTemplate ddmTemplate = _addWidgetTemplate(
			_anotherGroup.getGroupId(), script);

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(JournalArticle.class))
				}
			).put(
				"anyClassTypeJournalArticleAssetRendererFactory",
				new String[] {
					String.valueOf(journalArticle.getDDMStructureId())
				}
			).put(
				"displayStyle",
				new String[] {
					PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
						ddmTemplate.getTemplateKey()
				}
			).put(
				"displayStyleGroupId",
				new String[] {String.valueOf(_anotherGroup.getGroupId())}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"uses the widget template ",
					ddmTemplate.getName(LocaleUtil.getSiteDefault()), " (ID ",
					ddmTemplate.getTemplateId(), ", key ",
					ddmTemplate.getTemplateKey(),
					"), which was copied for the migrated web content ",
					"articles as ")));

		DDMTemplate migratedDDMTemplate = _getMigratedWidgetTemplate(
			ddmTemplate);

		Locale locale = LocaleUtil.getSiteDefault();

		Assert.assertEquals(
			StringBundler.concat(
				ddmTemplate.getName(locale), " (",
				_group.getDescriptiveName(locale), ")"),
			migratedDDMTemplate.getName(locale));

		Assert.assertEquals(
			StringBundler.concat(
				"<#list entries as curEntry><#assign objectEntry = ",
				"curEntry.getAssetRenderer().getAssetObject() />",
				"${objectEntry.getTitleValue(locale.toString())}</#list>"),
			migratedDDMTemplate.getScript());

		ddmTemplate = _ddmTemplateLocalService.getTemplate(
			ddmTemplate.getTemplateId());

		Assert.assertEquals(script, ddmTemplate.getScript());
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplateReadingWebContent()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		DDMTemplate ddmTemplate = _addWidgetTemplate(
			StringBundler.concat(
				"<#list entries as curEntry><#assign article = ",
				"curEntry.getAssetRenderer().getArticle() />",
				"${article.getTitle(locale)}|${article.getUrlTitle()}|",
				"${article.getArticleId()}</#list>"));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(JournalArticle.class))
				}
			).put(
				"anyClassTypeJournalArticleAssetRendererFactory",
				new String[] {
					String.valueOf(journalArticle.getDDMStructureId())
				}
			).put(
				"displayStyle",
				new String[] {
					PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
						ddmTemplate.getTemplateKey()
				}
			).put(
				"displayStyleGroupId",
				new String[] {String.valueOf(_group.getGroupId())}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"uses the widget template ",
					ddmTemplate.getName(LocaleUtil.getSiteDefault()), " (ID ",
					ddmTemplate.getTemplateId(), ", key ",
					ddmTemplate.getTemplateKey(),
					"), which calls getArticleId on web content articles")));

		ddmTemplate = _getMigratedWidgetTemplate(ddmTemplate);

		Assert.assertEquals(
			StringBundler.concat(
				"<#list entries as curEntry><#assign objectEntry = ",
				"curEntry.getAssetRenderer().getAssetObject() />",
				"${objectEntry.getTitleValue(locale.toString())}|",
				"${(objectEntry.getURLTitle(locale)!\"\")}|",
				"${objectEntry.getArticleId()}</#list>"),
			ddmTemplate.getScript());
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplateRenderingWebContent()
		throws Exception {

		String description = RandomTestUtil.randomString();
		String title = RandomTestUtil.randomString();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, title, description,
			RandomTestUtil.randomString(), LocaleUtil.getSiteDefault(), false,
			true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		DDMTemplate ddmTemplate = _addWidgetTemplate(
			StringBundler.concat(
				"<#list entries as curEntry><#assign article = ",
				"curEntry.getAssetRenderer().getArticle() />",
				"${article.getTitle(locale)}|",
				"${article.getDescription(locale)}</#list>"));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(JournalArticle.class))
				}
			).put(
				"anyClassTypeJournalArticleAssetRendererFactory",
				new String[] {
					String.valueOf(journalArticle.getDDMStructureId())
				}
			).put(
				"displayStyle",
				new String[] {
					PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
						ddmTemplate.getTemplateKey()
				}
			).put(
				"displayStyleGroupId",
				new String[] {String.valueOf(_group.getGroupId())}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		_assertNoWidgetTemplateWarning(
			backgroundTaskResult.getStatusMessage(), "must be adapted");

		ddmTemplate = _getMigratedWidgetTemplate(ddmTemplate);

		Assert.assertEquals(
			title + StringPool.PIPE + description,
			_renderAssetPublisherWidgetTemplate(
				layout, _getObjectEntry(journalArticle),
				ddmTemplate.getTemplateKey()));
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplateUsedByUnmigratedContent()
		throws Exception {

		_blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		String script = StringBundler.concat(
			"<#list entries as curEntry><#assign entry = ",
			"curEntry.getAssetRenderer().getAssetObject() />",
			"${entry.getUrlTitle()}</#list>");

		DDMTemplate ddmTemplate = _addWidgetTemplate(script);

		for (Class<?> clazz : new Class<?>[] {BlogsEntry.class, Layout.class}) {
			LayoutTestUtil.addPortletToLayout(
				LayoutTestUtil.addTypePortletLayout(_group),
				AssetPublisherPortletKeys.ASSET_PUBLISHER,
				HashMapBuilder.put(
					"anyAssetType",
					new String[] {String.valueOf(_portal.getClassNameId(clazz))}
				).put(
					"displayStyle",
					new String[] {
						PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
							ddmTemplate.getTemplateKey()
					}
				).put(
					"displayStyleGroupId",
					new String[] {String.valueOf(_group.getGroupId())}
				).put(
					"selectionStyle", new String[] {"dynamic"}
				).build());
		}

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"which was copied for the migrated blog entries as "));

		DDMTemplate migratedDDMTemplate = _getMigratedWidgetTemplate(
			ddmTemplate);

		Assert.assertNotEquals(script, migratedDDMTemplate.getScript());

		ddmTemplate = _ddmTemplateLocalService.getTemplate(
			ddmTemplate.getTemplateId());

		Assert.assertEquals(script, ddmTemplate.getScript());
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplateWithServiceLocator()
		throws Exception {

		String title = RandomTestUtil.randomString();

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, title,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			LocaleUtil.getSiteDefault(), false, true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		DDMTemplate ddmTemplate = _addWidgetTemplate(
			StringBundler.concat(
				"<#assign journalArticleLocalService = ",
				"serviceLocator.findService(\"com.liferay.journal.service.",
				"JournalArticleLocalService\") /><#list entries as curEntry>",
				"<#assign article = journalArticleLocalService.",
				"fetchLatestArticle(curEntry.getClassPK()) />",
				"${article.getTitle(locale)}</#list>"));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(JournalArticle.class))
				}
			).put(
				"anyClassTypeJournalArticleAssetRendererFactory",
				new String[] {
					String.valueOf(journalArticle.getDDMStructureId())
				}
			).put(
				"displayStyle",
				new String[] {
					PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
						ddmTemplate.getTemplateKey()
				}
			).put(
				"displayStyleGroupId",
				new String[] {String.valueOf(_group.getGroupId())}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		_assertNoWidgetTemplateWarning(
			backgroundTaskResult.getStatusMessage(), "must be adapted");

		ddmTemplate = _getMigratedWidgetTemplate(ddmTemplate);

		Assert.assertEquals(
			StringBundler.concat(
				"<#list entries as curEntry><#assign objectEntry = ",
				"curEntry.getAssetRenderer().getAssetObject() />",
				"${objectEntry.getTitleValue(locale.toString())}</#list>"),
			ddmTemplate.getScript());

		Assert.assertEquals(
			title,
			_renderAssetPublisherWidgetTemplate(
				layout, _getObjectEntry(journalArticle),
				ddmTemplate.getTemplateKey()));
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplateWithUnsupportedMethod()
		throws Exception {

		_blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		DDMTemplate ddmTemplate = _addWidgetTemplate(
			StringBundler.concat(
				"<#list entries as curEntry><#assign blogsEntry = ",
				"curEntry.getAssetRenderer().getAssetObject() />",
				"${blogsEntry.getCoverImageURL(themeDisplay)}</#list>"));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(BlogsEntry.class))
				}
			).put(
				"displayStyle",
				new String[] {
					PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
						ddmTemplate.getTemplateKey()
				}
			).put(
				"displayStyleGroupId",
				new String[] {String.valueOf(_group.getGroupId())}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"uses the widget template ",
					ddmTemplate.getName(LocaleUtil.getSiteDefault()), " (ID ",
					ddmTemplate.getTemplateId(), ", key ",
					ddmTemplate.getTemplateKey(),
					"), which calls getCoverImageURL on blog entries")));
	}

	@Test
	public void testExecuteWithRewritePagesAndAssetPublisherWidgetTemplateWithUnsupportedServiceCall()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		String serviceScript = StringBundler.concat(
			"<#assign journalArticleLocalServiceUtil = ",
			"staticUtil[\"com.liferay.journal.service.",
			"JournalArticleLocalServiceUtil\"] />");

		DDMTemplate ddmTemplate = _addWidgetTemplate(
			StringBundler.concat(
				serviceScript, "<#list entries as curEntry><#assign article = ",
				"journalArticleLocalServiceUtil.getLatestArticle(curEntry.",
				"classPK) />${journalArticleLocalServiceUtil.",
				"getArticlesCount(curEntry.getGroupId())}</#list>"));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {
					String.valueOf(_portal.getClassNameId(JournalArticle.class))
				}
			).put(
				"anyClassTypeJournalArticleAssetRendererFactory",
				new String[] {
					String.valueOf(journalArticle.getDDMStructureId())
				}
			).put(
				"displayStyle",
				new String[] {
					PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
						ddmTemplate.getTemplateKey()
				}
			).put(
				"displayStyleGroupId",
				new String[] {String.valueOf(_group.getGroupId())}
			).put(
				"selectionStyle", new String[] {"dynamic"}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"uses the widget template ",
					ddmTemplate.getName(LocaleUtil.getSiteDefault()), " (ID ",
					ddmTemplate.getTemplateId(), ", key ",
					ddmTemplate.getTemplateKey(),
					"), which calls JournalArticleLocalService.",
					"getArticlesCount, which has no replacement for object ",
					"entries")));

		ddmTemplate = _getMigratedWidgetTemplate(ddmTemplate);

		Assert.assertEquals(
			StringBundler.concat(
				serviceScript, "<#list entries as curEntry><#assign ",
				"objectEntry = curEntry.getAssetRenderer().getAssetObject() />",
				"${journalArticleLocalServiceUtil.getArticlesCount(",
				"curEntry.getGroupId())}</#list>"),
			ddmTemplate.getScript());
	}

	@Test
	public void testExecuteWithRewritePagesAndBlogsWidgets() throws Exception {
		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			_getContent(530),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Layout readingTimeDisabledLayout = LayoutTestUtil.addTypePortletLayout(
			_group);

		LayoutTestUtil.addPortletToLayout(
			readingTimeDisabledLayout, BlogsPortletKeys.BLOGS,
			HashMapBuilder.put(
				"enableReadingTime", new String[] {"false"}
			).build());

		Layout readingTimeUnsetLayout = LayoutTestUtil.addTypePortletLayout(
			_group);

		LayoutTestUtil.addPortletToLayout(
			readingTimeUnsetLayout, BlogsPortletKeys.BLOGS,
			HashMapBuilder.put(
				"pageDelta",
				new String[] {String.valueOf(RandomTestUtil.randomInt())}
			).build());

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					_PID_BLOGS_PORTLET_INSTANCE_CONFIGURATION,
					HashMapDictionaryBuilder.<String, Object>put(
						"enableReadingTime", true
					).build())) {

			_assertSuccessful(_execute(_group.getGroupId(), true));
		}

		Assert.assertEquals(
			"false",
			_getAssetPublisherPreferenceValue(
				readingTimeDisabledLayout, "enableReadingTime"));
		Assert.assertEquals(
			"true",
			_getAssetPublisherPreferenceValue(
				readingTimeUnsetLayout, "enableReadingTime"));

		String content = _renderAssetPublisherWidgetTemplate(
			blogsEntry, readingTimeDisabledLayout);

		Assert.assertFalse(content.contains("2 Minute Read"));

		content = _renderAssetPublisherWidgetTemplate(
			blogsEntry, readingTimeUnsetLayout);

		Assert.assertTrue(content.contains("2 Minute Read"));
	}

	@Test
	public void testExecuteWithRewritePagesAndBlogsWidgetsWhenSiteReadingTimeIsEnabled()
		throws Exception {

		_blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			_getContent(530),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, BlogsPortletKeys.BLOGS,
			HashMapBuilder.put(
				"pageDelta",
				new String[] {String.valueOf(RandomTestUtil.randomInt())}
			).build());

		String pid = ConfigurationTestUtil.createFactoryConfiguration(
			_PID_BLOGS_PORTLET_INSTANCE_CONFIGURATION + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", _group.getCompanyId()
			).put(
				"enableReadingTime", true
			).put(
				"groupId", _group.getGroupId()
			).build());

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					_PID_BLOGS_PORTLET_INSTANCE_CONFIGURATION,
					HashMapDictionaryBuilder.<String, Object>put(
						"enableReadingTime", false
					).build())) {

			_assertSuccessful(_execute(_group.getGroupId(), true));
		}
		finally {
			ConfigurationTestUtil.deleteFactoryConfiguration(
				pid, _PID_BLOGS_PORTLET_INSTANCE_CONFIGURATION + ".scoped");
		}

		Assert.assertEquals(
			"true",
			_getAssetPublisherPreferenceValue(layout, "enableReadingTime"));
	}

	@Test
	public void testExecuteWithRewritePagesAndCustomFacet() throws Exception {
		String optionValue = RandomTestUtil.randomString();

		DDMStructure ddmStructure = _addSelectDDMStructure(optionValue);

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			DDMStructureTestUtil.getSampleStructuredContent(
				"choice", "[\"" + optionValue + "\"]"),
			ddmStructure.getStructureKey(), null);

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String aggregationField = StringBundler.concat(
			"ddm__keyword__", ddmStructure.getStructureId(), "__choice_",
			LocaleUtil.toLanguageId(LocaleUtil.US));

		String portletId = LayoutTestUtil.addPortletToLayout(
			layout,
			"com_liferay_portal_search_web_custom_facet_portlet_" +
				"CustomFacetPortlet",
			HashMapBuilder.put(
				"aggregationField", new String[] {aggregationField}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);

		Assert.assertEquals(
			"nestedFieldArray.choice.value_keyword_lowercase",
			portletPreferences.getValue("aggregationField", null));

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"aggregates the migrated content instead of the structure " +
					"field " + aggregationField));
	}

	@Test
	public void testExecuteWithRewritePagesAndDisplayPageTemplateWithFileLink()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), 0, null,
				_portal.getClassNameId(JournalArticle.class),
				ddmStructure.getStructureKey(), RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		String uuidURL = StringBundler.concat(
			"/documents/", fileEntry.getGroupId(), "/", fileEntry.getFolderId(),
			"/", fileEntry.getTitle(), "/", fileEntry.getUuid());

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			JSONUtil.put(
				"com.liferay.fragment.entry.processor.editable." +
					"EditableFragmentEntryProcessor",
				JSONUtil.put(
					"element-text",
					JSONUtil.put(
						"defaultValue",
						StringBundler.concat(
							"<a href=\"", uuidURL, "\">", fileEntry.getTitle(),
							"</a>")))
			).toString(),
			layout,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		ObjectEntry fileObjectEntry = _getObjectEntry(fileEntry);

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				_depotEntry.getGroupId(),
				fileObjectEntry.getObjectDefinitionId()));

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		JSONObject countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(1, countsJSONObject.getLong("file-entries"));

		LayoutPageTemplateEntry newLayoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				getLayoutPageTemplateEntryByExternalReferenceCode(
					"CMS_MIGRATION_LAYOUT_PAGE_TEMPLATE_ENTRY_" +
						layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
					_group.getGroupId());

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_group.getGroupId(), newLayoutPageTemplateEntry.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());

		FragmentEntryLink fragmentEntryLink = fragmentEntryLinks.get(0);

		JSONObject editableValuesJSONObject = JSONFactoryUtil.createJSONObject(
			fragmentEntryLink.getEditableValues());

		String defaultValue = editableValuesJSONObject.getJSONObject(
			"com.liferay.fragment.entry.processor.editable." +
				"EditableFragmentEntryProcessor"
		).getJSONObject(
			"element-text"
		).getString(
			"defaultValue"
		);

		FileEntry attachmentFileEntry = _getAttachmentFileEntry(fileEntry);

		Assert.assertTrue(
			defaultValue,
			defaultValue.contains(
				_dlURLHelper.getPreviewURL(
					attachmentFileEntry, attachmentFileEntry.getFileVersion(),
					null, StringPool.BLANK, false, false)));

		Assert.assertFalse(defaultValue, defaultValue.contains(uuidURL));
	}

	@Test
	public void testExecuteWithRewritePagesAndDisplayPageTemplateWithoutContent()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), _portal.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			RandomTestUtil.randomString(), TemplateConstants.LANG_TYPE_FTL,
			"${.vars['reserved-article-title'].data}",
			LocaleUtil.getSiteDefault());

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(), 0, null,
				_portal.getClassNameId(JournalArticle.class),
				ddmStructure.getStructureKey(), RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			JSONUtil.put(
				"com.liferay.fragment.entry.processor.editable." +
					"EditableFragmentEntryProcessor",
				JSONUtil.put(
					"element-html",
					JSONUtil.put(
						"defaultValue", RandomTestUtil.randomString()
					).put(
						"mappedField",
						"ddmTemplate_" + ddmTemplate.getTemplateKey()
					))
			).toString(),
			layout,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		_assertSuccessful(_execute(_group.getGroupId(), true));

		LayoutPageTemplateEntry newLayoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				getLayoutPageTemplateEntryByExternalReferenceCode(
					"CMS_MIGRATION_LAYOUT_PAGE_TEMPLATE_ENTRY_" +
						layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
					_group.getGroupId());

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_group.getGroupId(), newLayoutPageTemplateEntry.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());

		FragmentEntryLink fragmentEntryLink = fragmentEntryLinks.get(0);

		JSONObject editableValuesJSONObject = JSONFactoryUtil.createJSONObject(
			fragmentEntryLink.getEditableValues());

		TemplateEntry templateEntry =
			_templateEntryLocalService.
				fetchTemplateEntryByExternalReferenceCode(
					"CMS_MIGRATION_DDM_TEMPLATE_" + ddmTemplate.getTemplateId(),
					_group.getGroupId());

		Assert.assertEquals(
			"ddmTemplate__ddmTemplate_" + templateEntry.getTemplateEntryId(),
			editableValuesJSONObject.getJSONObject(
				"com.liferay.fragment.entry.processor.editable." +
					"EditableFragmentEntryProcessor"
			).getJSONObject(
				"element-html"
			).getString(
				"mappedField"
			));
	}

	@Test
	public void testExecuteWithRewritePagesAndDisplayPageURL()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		FragmentEntryLink fragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				JSONUtil.put(
					"com.liferay.fragment.entry.processor.editable." +
						"EditableFragmentEntryProcessor",
					JSONUtil.put(
						"element-link",
						JSONUtil.put(
							"config",
							JSONUtil.put(
								"classNameId",
								String.valueOf(
									_portal.getClassNameId(
										JournalArticle.class))
							).put(
								"classPK",
								String.valueOf(
									journalArticle.getResourcePrimKey())
							).put(
								"fieldId", "JournalArticle_displayPageURL"
							)
						).put(
							"defaultValue", RandomTestUtil.randomString()
						))
				).toString(),
				layout,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()));

		_assertSuccessful(_execute(_group.getGroupId(), true));

		fragmentEntryLink = _fragmentEntryLinkLocalService.getFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		JSONObject editableValuesJSONObject = JSONFactoryUtil.createJSONObject(
			fragmentEntryLink.getEditableValues());

		JSONObject configJSONObject = editableValuesJSONObject.getJSONObject(
			"com.liferay.fragment.entry.processor.editable." +
				"EditableFragmentEntryProcessor"
		).getJSONObject(
			"element-link"
		).getJSONObject(
			"config"
		);

		Assert.assertEquals(
			"ObjectEntry_displayPageURL",
			configJSONObject.getString("fieldId"));
	}

	@Test
	public void testExecuteWithRewritePagesAndDraftLayout() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		String instanceId = RandomTestUtil.randomString();

		String portletId = PortletIdCodec.encode(
			JournalContentPortletKeys.JOURNAL_CONTENT, instanceId);

		Map<Long, Long> fragmentEntryLinkIds = new HashMap<>();

		for (Layout curLayout : new Layout[] {layout, draftLayout}) {
			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.addFragmentEntryLink(
					null, TestPropsValues.getUserId(), _group.getGroupId(),
					null, null, null,
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(curLayout.getPlid()),
					curLayout.getPlid(), StringPool.BLANK, StringPool.BLANK,
					StringPool.BLANK, StringPool.BLANK,
					JSONUtil.put(
						"instanceId", instanceId
					).put(
						"portletId", JournalContentPortletKeys.JOURNAL_CONTENT
					).toString(),
					instanceId, 0, null, FragmentConstants.TYPE_PORTLET,
					ServiceContextTestUtil.getServiceContext(
						_group.getGroupId()));

			fragmentEntryLinkIds.put(
				curLayout.getPlid(),
				fragmentEntryLink.getFragmentEntryLinkId());

			PortletPreferences portletPreferences =
				LayoutTestUtil.getPortletPreferences(curLayout, portletId);

			portletPreferences.setValue(
				"articleId", journalArticle.getArticleId());
			portletPreferences.setValue(
				"groupId", String.valueOf(journalArticle.getGroupId()));

			portletPreferences.store();
		}

		_layoutLocalService.updateStatus(
			TestPropsValues.getUserId(), draftLayout.getPlid(),
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);
		Role siteMemberRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.SITE_MEMBER);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), JournalContentPortletKeys.JOURNAL_CONTENT,
			ResourceConstants.SCOPE_INDIVIDUAL,
			PortletPermissionUtil.getPrimaryKey(layout.getPlid(), portletId),
			HashMapBuilder.put(
				guestRole.getRoleId(), new String[0]
			).put(
				siteMemberRole.getRoleId(), new String[] {ActionKeys.VIEW}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"The Web Content Display widget on ",
					layout.getFriendlyURL(), " (site ",
					_group.getDescriptiveName(), ", PLID ", layout.getPlid(),
					") restricted who can view it")));
		Assert.assertFalse(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"The Web Content Display widget on ",
					layout.getFriendlyURL(), " (site ",
					_group.getDescriptiveName(), ", PLID ",
					draftLayout.getPlid(),
					", draft) restricted who can view it")));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		for (Layout curLayout : new Layout[] {layout, draftLayout}) {
			Assert.assertNull(
				_portletPreferencesLocalService.fetchPortletPreferences(
					PortletKeys.PREFS_OWNER_ID_DEFAULT,
					PortletKeys.PREFS_OWNER_TYPE_LAYOUT, curLayout.getPlid(),
					portletId));

			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.getFragmentEntryLink(
					fragmentEntryLinkIds.get(curLayout.getPlid()));

			Assert.assertEquals(
				"com.liferay.fragment.internal.renderer." +
					"ContentObjectFragmentRenderer",
				fragmentEntryLink.getRendererKey());
			Assert.assertEquals(
				FragmentConstants.TYPE_COMPONENT, fragmentEntryLink.getType());

			JSONObject itemSelectorJSONObject =
				JSONFactoryUtil.createJSONObject(
					fragmentEntryLink.getEditableValues()
				).getJSONObject(
					"com.liferay.fragment.entry.processor.freemarker." +
						"FreeMarkerFragmentEntryProcessor"
				).getJSONObject(
					"itemSelector"
				);

			Assert.assertEquals(
				objectDefinition.getClassName(),
				itemSelectorJSONObject.getString("className"));
			Assert.assertEquals(
				String.valueOf(objectEntry.getObjectEntryId()),
				itemSelectorJSONObject.getString("classPK"));

			JSONObject templateJSONObject =
				itemSelectorJSONObject.getJSONObject("template");

			Assert.assertEquals(
				"com.liferay.template.internal.info.item.renderer." +
					"TemplateInfoItemTemplatedRenderer",
				templateJSONObject.getString("infoItemRendererKey"));
			Assert.assertTrue(templateJSONObject.getLong("templateKey") > 0);
		}

		draftLayout = _layoutLocalService.getLayout(draftLayout.getPlid());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, draftLayout.getStatus());
	}

	@Test
	public void testExecuteWithRewritePagesAndDraftLayoutWarning()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(
				draftLayout,
				PortletIdCodec.encode(
					PortletKeys.DOCUMENT_LIBRARY,
					RandomTestUtil.randomString()));

		portletPreferences.setValue(
			"selectedGroupExternalReferenceCode",
			_group.getExternalReferenceCode());

		portletPreferences.store();

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"The Documents and Media widget on the page ",
					layout.getFriendlyURL(), " (site ",
					_group.getDescriptiveName(), ", PLID ",
					draftLayout.getPlid(), ", draft)")));
	}

	@Test
	public void testExecuteWithRewritePagesAndImageCustomCSS()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		String instanceId = RandomTestUtil.randomString();

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid());

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				null, null, segmentsExperienceId, layout.getPlid(),
				StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
				StringPool.BLANK,
				JSONUtil.put(
					"instanceId", instanceId
				).put(
					"portletId", JournalContentPortletKeys.JOURNAL_CONTENT
				).toString(),
				instanceId, 0, null, FragmentConstants.TYPE_PORTLET,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			fragmentEntryLink, layout, null, 0, segmentsExperienceId);

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(
				layout,
				PortletIdCodec.encode(
					JournalContentPortletKeys.JOURNAL_CONTENT, instanceId));

		portletPreferences.setValue("articleId", journalArticle.getArticleId());
		portletPreferences.setValue(
			"groupId", String.valueOf(journalArticle.getGroupId()));

		portletPreferences.store();

		_assertSuccessful(_execute(_group.getGroupId(), true));

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					_group.getGroupId(), layout.getPlid());

		LayoutStructure layoutStructure = LayoutStructure.of(
			layoutPageTemplateStructure.getData(segmentsExperienceId));

		StyledLayoutStructureItem styledLayoutStructureItem =
			(StyledLayoutStructureItem)
				layoutStructure.getLayoutStructureItemByFragmentEntryLinkId(
					fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertEquals(
			".[$FRAGMENT_CLASS$] img {\n\tmax-width: 100%;\n}\n",
			styledLayoutStructureItem.getCustomCSS());
	}

	@Test
	public void testExecuteWithRewritePagesAndInformationTemplate()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		long templateEntryClassNameId = _portal.getClassNameId(
			TemplateEntry.class);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.addTemplate(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_group.getGroupId(), templateEntryClassNameId, 0,
			templateEntryClassNameId,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			null, DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
			TemplateConstants.LANG_TYPE_FTL,
			"<h1>${JournalArticle_title.getData()}</h1>" +
				"${.vars[\"DDMStructure_name\"].getData()}",
			serviceContext);

		TemplateEntry templateEntry =
			_templateEntryLocalService.addTemplateEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), ddmTemplate.getTemplateId(),
				JournalArticle.class.getName(),
				String.valueOf(journalArticle.getDDMStructureId()),
				serviceContext);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		FragmentEntryLink fragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				JSONUtil.put(
					"com.liferay.fragment.entry.processor.editable." +
						"EditableFragmentEntryProcessor",
					JSONUtil.put(
						"element-html",
						JSONUtil.put(
							"classNameId",
							String.valueOf(
								_portal.getClassNameId(JournalArticle.class))
						).put(
							"classPK",
							String.valueOf(journalArticle.getResourcePrimKey())
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId",
							"ddmTemplate__ddmTemplate_" +
								templateEntry.getTemplateEntryId()
						))
				).toString(),
				layout,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()));

		_assertSuccessful(_execute(_group.getGroupId(), true));

		TemplateEntry migratedTemplateEntry =
			_templateEntryLocalService.getTemplateEntryByExternalReferenceCode(
				"CMS_MIGRATION_DDM_TEMPLATE_" + ddmTemplate.getTemplateId(),
				_group.getGroupId());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"CMS_MIGRATION_DDM_STRUCTURE_" +
						journalArticle.getDDMStructureId(),
					_group.getCompanyId());

		Assert.assertEquals(
			objectDefinition.getClassName(),
			migratedTemplateEntry.getInfoItemClassName());

		DDMTemplate migratedDDMTemplate = _ddmTemplateLocalService.getTemplate(
			migratedTemplateEntry.getDDMTemplateId());

		String script = migratedDDMTemplate.getScript();

		Assert.assertTrue(script, script.contains("ObjectField_title"));
		Assert.assertTrue(
			script, script.contains(".vars[\"ObjectField_name\"]"));
		Assert.assertFalse(script, script.contains("DDMStructure_"));
		Assert.assertFalse(script, script.contains("JournalArticle_"));

		fragmentEntryLink = _fragmentEntryLinkLocalService.getFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		JSONObject editableValuesJSONObject = JSONFactoryUtil.createJSONObject(
			fragmentEntryLink.getEditableValues());

		JSONObject elementHTMLJSONObject =
			editableValuesJSONObject.getJSONObject(
				"com.liferay.fragment.entry.processor.editable." +
					"EditableFragmentEntryProcessor"
			).getJSONObject(
				"element-html"
			);

		Assert.assertEquals(
			"ddmTemplate__ddmTemplate_" +
				migratedTemplateEntry.getTemplateEntryId(),
			elementHTMLJSONObject.getString("fieldId"));
	}

	@Test
	public void testExecuteWithRewritePagesAndPhaseStatusMessages()
		throws Exception {

		Bundle bundle = FrameworkUtil.getBundle(
			CMSMigrationBackgroundTaskExecutorTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		List<String> phases = new ArrayList<>();

		ServiceRegistration<MessageBusInterceptor> serviceRegistration =
			bundleContext.registerService(
				MessageBusInterceptor.class,
				(messageBus, destinationName, message) -> {
					if (Objects.equals(
							destinationName,
							DestinationNames.BACKGROUND_TASK_STATUS) &&
						Objects.equals(
							message.getString("messageType"), "phase")) {

						phases.add(message.getString("phase"));
					}

					return false;
				},
				null);

		try (SafeCloseable safeCloseable =
				BackgroundTaskThreadLocal.setBackgroundTaskIdWithSafeCloseable(
					RandomTestUtil.randomLong())) {

			_assertSuccessful(_execute(_group.getGroupId(), true));
		}
		finally {
			serviceRegistration.unregister();
		}

		Assert.assertEquals(
			Arrays.asList(
				"folders", "file-entries", "journal-articles", "templates",
				"blogs-entries", "url-mappings", "display-page-templates",
				"pages", "navigation-menu-items", "templates",
				"widget-templates", "cleanup"),
			phases);
	}

	@Test
	public void testExecuteWithRewritePagesAndPortletPermissions()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Layout customPermissionsLayout = LayoutTestUtil.addTypePortletLayout(
			_group);

		String customPermissionsPortletId = _addJournalContentPortlet(
			customPermissionsLayout, journalArticle);

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);
		Role siteMemberRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.SITE_MEMBER);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), JournalContentPortletKeys.JOURNAL_CONTENT,
			ResourceConstants.SCOPE_INDIVIDUAL,
			PortletPermissionUtil.getPrimaryKey(
				customPermissionsLayout.getPlid(), customPermissionsPortletId),
			HashMapBuilder.put(
				guestRole.getRoleId(), new String[0]
			).put(
				siteMemberRole.getRoleId(), new String[] {ActionKeys.VIEW}
			).build());

		Layout defaultPermissionsLayout = LayoutTestUtil.addTypePortletLayout(
			_group);

		String defaultPermissionsPortletId = _addJournalContentPortlet(
			defaultPermissionsLayout, journalArticle);

		_assertSuccessful(_execute(_group.getGroupId(), true));

		_assertPortletPermissions(
			guestRole, false, customPermissionsLayout,
			customPermissionsPortletId, siteMemberRole, true);
		_assertPortletPermissions(
			guestRole, true, defaultPermissionsLayout,
			defaultPermissionsPortletId, siteMemberRole, true);
	}

	@Test
	public void testExecuteWithRewritePagesAndWebContentWithoutTemplate()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(),
			DDMFormTestUtil.createDDMForm("name"));

		String name = RandomTestUtil.randomString();

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringBundler.concat(
					"<root available-locales=\"en_US\" ",
					"default-locale=\"en_US\">",
					_getDynamicElement(
						name, "name", DDMFormFieldTypeConstants.TEXT),
					"</root>"),
				ddmStructure.getStructureKey(), null);

		Assert.assertTrue(Validator.isNull(journalArticle.getDDMTemplateKey()));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String portletId = _addJournalContentPortlet(layout, journalArticle);

		_assertSuccessful(_execute(_group.getGroupId(), true));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				PortletIdCodec.encode(
					AssetPublisherPortletKeys.ASSET_PUBLISHER,
					PortletIdCodec.decodeInstanceId(portletId)));

		_assertContentDisplayAssetPublisher(objectEntry, portletPreferences);

		TemplateEntry templateEntry =
			_templateEntryLocalService.getTemplateEntryByExternalReferenceCode(
				"CMS_MIGRATION_DEFAULT_DDM_TEMPLATE_" +
					ddmStructure.getStructureId(),
				_group.getGroupId());

		Assert.assertEquals(
			String.valueOf(templateEntry.getTemplateEntryId()),
			portletPreferences.getValue("templateEntryId", StringPool.BLANK));

		DDMTemplate ddmTemplate = _ddmTemplateLocalService.getDDMTemplate(
			templateEntry.getDDMTemplateId());

		String script = ddmTemplate.getScript();

		Assert.assertFalse(
			script, script.contains("cmsMigrationTemplateContextHelper"));

		String content = _renderAssetPublisherWidgetTemplate(
			layout, objectEntry, "CMS-MIGRATION-CONTENT-DISPLAY");

		Assert.assertTrue(
			content, content.contains("class=\"journal-content-article\""));
		Assert.assertTrue(content, content.contains(name));
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinition() throws Exception {
		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		String title = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), objectFieldName, title);

		_assertSuccessful(_executeWithObjectEntries(false, objectFieldName));
		_assertSuccessful(_executeWithObjectEntries(false, objectFieldName));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			ObjectDefinitionConstants.SCOPE_DEPOT, objectDefinition.getScope());

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(_depotEntry.getGroupId(), objectEntry.getGroupId());
		Assert.assertNotEquals(
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			objectEntry.getObjectEntryFolderId());

		_assertTitle(title, objectEntry);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		Assert.assertEquals(_depotEntry.getGroupId(), assetEntry.getGroupId());
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndAssetCategories()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		AssetVocabulary siteAssetVocabulary = _addAssetVocabulary(
			_group.getGroupId());

		AssetCategory siteAssetCategory = _addAssetCategory(
			siteAssetVocabulary);

		AssetVocabulary systemAssetVocabulary = _addAssetVocabulary(
			_group.getGroupId());

		AssetCategory systemAssetCategory = _addAssetCategory(
			systemAssetVocabulary);

		_makeSystem(systemAssetVocabulary);

		ObjectEntry objectEntry = _addObjectEntry(
			new long[] {
				siteAssetCategory.getCategoryId(),
				systemAssetCategory.getCategoryId()
			},
			_group.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		BackgroundTaskResult backgroundTaskResult = _executeWithObjectEntries(
			false, objectFieldName);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"Skipped the category ", systemAssetCategory.getName(),
					" of the entry ", objectEntry.getExternalReferenceCode())));

		_assertAssetCategoryIds(objectEntry, siteAssetCategory.getCategoryId());
		_assertAssetVocabularyGroupRelGroupIds(
			siteAssetVocabulary, _depotEntry.getGroupId());
		_assertAssetVocabularyGroupRelGroupIds(systemAssetVocabulary);
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndAttachmentObjectField()
		throws Exception {

		_objectDefinition = _publishSiteScopedObjectDefinition(
			new AttachmentObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"attachment"
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.
							NAME_ACCEPTED_FILE_EXTENSIONS
					).value(
						"txt"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_FILE_SOURCE
					).value(
						ObjectFieldSettingConstants.VALUE_DOCS_AND_MEDIA
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
					).value(
						"100"
					).build())
			).build());

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), "attachment", fileEntry.getFileEntryId());

		_assertSuccessful(_executeWithObjectEntries(true, StringPool.BLANK));

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Map<String, Serializable> values = objectEntry.getValues();

		ObjectEntry fileEntryObjectEntry = _getObjectEntry(fileEntry);

		Map<String, Serializable> fileEntryValues =
			fileEntryObjectEntry.getValues();

		Assert.assertEquals(
			fileEntryValues.get("file"), values.get("attachment"));

		FileEntry attachmentFileEntry = _dlAppLocalService.getFileEntry(
			GetterUtil.getLong(values.get("attachment")));

		Assert.assertEquals(
			_depotEntry.getGroupId(), attachmentFileEntry.getGroupId());
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndObjectRelationship()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		_addObjectEntry(
			_group.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		_relatedObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _objectDefinition,
				_relatedObjectDefinition);

		BackgroundTaskResult backgroundTaskResult = _executeWithObjectEntries(
			false, StringPool.BLANK);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					objectRelationship.getName(),
					" points to the object definition ",
					_relatedObjectDefinition.getName(),
					", which is not migrated")));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			ObjectDefinitionConstants.SCOPE_SITE, objectDefinition.getScope());
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndObjectRelationshipFromCompanyScopedObjectDefinition()
		throws Exception {

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField("a" + RandomTestUtil.randomString()));

		String relatedObjectFieldName = "a" + RandomTestUtil.randomString();

		_relatedObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					_getTextObjectField(relatedObjectFieldName)));

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _relatedObjectDefinition,
				_objectDefinition);

		ObjectEntry relatedObjectEntry =
			_objectEntryLocalService.addObjectEntry(
				0, TestPropsValues.getUserId(),
				_relatedObjectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					relatedObjectFieldName, RandomTestUtil.randomString()
				).build(),
				ServiceContextTestUtil.getServiceContext());

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), objectField.getName(),
			relatedObjectEntry.getObjectEntryId());

		BackgroundTaskResult backgroundTaskResult = _executeWithObjectEntries(
			false, StringPool.BLANK);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"Replaced the relationship " + objectRelationship.getName()));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			ObjectDefinitionConstants.SCOPE_DEPOT, objectDefinition.getScope());

		Assert.assertNull(
			_objectRelationshipLocalService.fetchObjectRelationship(
				objectRelationship.getObjectRelationshipId()));

		objectField = _objectFieldLocalService.getObjectField(
			_objectDefinition.getObjectDefinitionId(),
			objectRelationship.getName() + "Id");

		Assert.assertEquals(
			ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER,
			objectField.getBusinessType());

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(_depotEntry.getGroupId(), objectEntry.getGroupId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			relatedObjectEntry.getObjectEntryId(),
			values.get(objectField.getName()));
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndObjectRelationshipObjectField()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition(
			"B" + RandomTestUtil.randomString(),
			Collections.singletonList(_getTextObjectField(objectFieldName)),
			ObjectDefinitionConstants.SCOPE_SITE);

		_relatedObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"A" + RandomTestUtil.randomString(),
				Collections.singletonList(
					_getTextObjectField("a" + RandomTestUtil.randomString())),
				ObjectDefinitionConstants.SCOPE_SITE);

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _objectDefinition,
				_relatedObjectDefinition);

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		ObjectEntry relatedObjectEntry =
			_objectEntryLocalService.addObjectEntry(
				_group.getGroupId(), TestPropsValues.getUserId(),
				_relatedObjectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					objectField.getName(), objectEntry.getObjectEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertSuccessful(_executeWithObjectEntries(false, StringPool.BLANK));

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(_depotEntry.getGroupId(), objectEntry.getGroupId());

		relatedObjectEntry = _objectEntryLocalService.getObjectEntry(
			relatedObjectEntry.getObjectEntryId());

		Assert.assertEquals(
			_depotEntry.getGroupId(), relatedObjectEntry.getGroupId());
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndObjectRelationshipToSkippedObjectDefinition()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		_addObjectEntry(
			_group.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		ObjectRelationshipTestUtil.addObjectRelationship(
			_objectRelationshipLocalService, _objectDefinition,
			ObjectDefinitionTestUtil.publishObjectDefinition());

		String relatedObjectFieldName = "a" + RandomTestUtil.randomString();

		_relatedObjectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(relatedObjectFieldName));

		_objectEntryLocalService.addObjectEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			_relatedObjectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				relatedObjectFieldName, RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _objectDefinition,
				_relatedObjectDefinition);

		BackgroundTaskResult backgroundTaskResult = _executeWithObjectEntries(
			false, StringPool.BLANK);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					objectRelationship.getName(),
					" points to the object definition ",
					_objectDefinition.getName(), ", which was skipped")));

		ObjectDefinition relatedObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_relatedObjectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			ObjectDefinitionConstants.SCOPE_SITE,
			relatedObjectDefinition.getScope());
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndObjectRelationshipWithoutObjectEntries()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		_relatedObjectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField("a" + RandomTestUtil.randomString()));

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _objectDefinition,
				_relatedObjectDefinition);

		BackgroundTaskResult backgroundTaskResult = _executeWithObjectEntries(
			false, StringPool.BLANK);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertFalse(
			statusMessage,
			statusMessage.contains(objectRelationship.getName()));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			ObjectDefinitionConstants.SCOPE_DEPOT, objectDefinition.getScope());

		ObjectDefinition relatedObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_relatedObjectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			ObjectDefinitionConstants.SCOPE_DEPOT,
			relatedObjectDefinition.getScope());

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(_depotEntry.getGroupId(), objectEntry.getGroupId());
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndObjectValidationRule()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		String errorLabel = RandomTestUtil.randomString();

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			_objectDefinition.getObjectDefinitionId(), objectFieldName);

		_objectValidationRuleLocalService.addObjectValidationRule(
			StringPool.BLANK, TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), true,
			ObjectValidationRuleConstants.ENGINE_TYPE_DDM,
			Collections.singletonMap(LocaleUtil.US, errorLabel),
			Collections.singletonMap(
				LocaleUtil.US, RandomTestUtil.randomString()),
			ObjectValidationRuleConstants.OUTPUT_TYPE_PARTIAL_VALIDATION,
			"match(" + objectFieldName + ", \"^$\")", false,
			Collections.singletonList(
				new ObjectValidationRuleSettingBuilder(
				).name(
					ObjectValidationRuleSettingConstants.
						NAME_OUTPUT_OBJECT_FIELD_ID
				).value(
					String.valueOf(objectField.getObjectFieldId())
				).build()));

		BackgroundTaskResult backgroundTaskResult = _executeWithObjectEntries(
			false, StringPool.BLANK);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"Cleared the object field ", objectFieldName,
					" of the object entry ",
					objectEntry.getExternalReferenceCode())));
		Assert.assertTrue(statusMessage, statusMessage.contains(errorLabel));

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(_depotEntry.getGroupId(), objectEntry.getGroupId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertTrue(Validator.isNull(values.get(objectFieldName)));
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionAndTitleObjectField()
		throws Exception {

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField("title"));

		String title = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), "title", title);

		_assertSuccessful(_executeWithObjectEntries(false, StringPool.BLANK));

		ObjectField legacyTitleObjectField =
			_objectFieldLocalService.getObjectField(
				_objectDefinition.getObjectDefinitionId(), "legacyTitle");

		Assert.assertFalse(legacyTitleObjectField.isLocalized());

		ObjectField titleObjectField = _objectFieldLocalService.getObjectField(
			_objectDefinition.getObjectDefinitionId(), "title");

		Assert.assertTrue(titleObjectField.isLocalized());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			titleObjectField.getObjectFieldId(),
			objectDefinition.getTitleObjectFieldId());

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(title, values.get("legacyTitle"));

		_assertTitle(title, objectEntry);
	}

	@Test
	public void testExecuteWithSiteScopedObjectDefinitionUsedByAnotherSite()
		throws Exception {

		String objectFieldName = "a" + RandomTestUtil.randomString();

		_objectDefinition = _publishSiteScopedObjectDefinition(
			_getTextObjectField(objectFieldName));

		ObjectEntry objectEntry = _addObjectEntry(
			_group.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		_anotherGroup = GroupTestUtil.addGroup();

		_addObjectEntry(
			_anotherGroup.getGroupId(), objectFieldName,
			RandomTestUtil.randomString());

		BackgroundTaskResult backgroundTaskResult = _executeWithObjectEntries(
			false, StringPool.BLANK);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage, statusMessage.contains(_objectDefinition.getName()));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				_objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			ObjectDefinitionConstants.SCOPE_SITE, objectDefinition.getScope());

		objectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(_group.getGroupId(), objectEntry.getGroupId());
	}

	@Test
	public void testExecuteWithSmallImageAttachmentWithDisallowedFileExtension()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		journalArticle.setSmallImageId(fileEntry.getFileEntryId());
		journalArticle.setSmallImageSource(
			JournalArticleConstants.SMALL_IMAGE_SOURCE_DOCUMENTS_AND_MEDIA);

		journalArticle = _journalArticleLocalService.updateJournalArticle(
			journalArticle);

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					_PID_DL_CONFIGURATION,
					HashMapDictionaryBuilder.<String, Object>put(
						"fileExtensions", new String[] {".pdf"}
					).build())) {

			_assertSuccessful(_execute(_group.getGroupId(), false));
		}

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Map<String, Serializable> values = objectEntry.getValues();

		FileEntry attachmentFileEntry = _dlAppLocalService.getFileEntry(
			GetterUtil.getLong(values.get("smallImage")));

		Assert.assertEquals(
			fileEntry.getExtension(), attachmentFileEntry.getExtension());
	}

	@Test
	public void testExecuteWithStagingSourceGroupAndDocumentLibraryWidget()
		throws Exception {

		_anotherGroup = GroupTestUtil.addGroup();

		GroupTestUtil.enableLocalStaging(_anotherGroup);

		ServiceContextThreadLocal.popServiceContext();

		Group stagingGroup = _anotherGroup.getStagingGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(stagingGroup);

		LayoutTestUtil.addPortletToLayout(
			layout, PortletKeys.DOCUMENT_LIBRARY,
			HashMapBuilder.put(
				"selectedGroupExternalReferenceCode",
				new String[] {stagingGroup.getExternalReferenceCode()}
			).build());

		BackgroundTaskResult backgroundTaskResult = _execute(
			stagingGroup.getGroupId(), true);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(_getDocumentLibraryWidgetWarning(layout)));
	}

	@Test
	public void testExecuteWithSystemAssetCategory() throws Exception {
		AssetVocabulary systemAssetVocabulary = _addAssetVocabulary(
			_group.getGroupId());

		AssetCategory systemAssetCategory = _addAssetCategory(
			systemAssetVocabulary);

		_makeSystem(systemAssetVocabulary);

		AssetVocabulary allSpacesSystemAssetVocabulary = _addAssetVocabulary(
			_group.getGroupId());

		AssetCategory allSpacesSystemAssetCategory = _addAssetCategory(
			allSpacesSystemAssetVocabulary);

		_makeSystem(allSpacesSystemAssetVocabulary);

		_assetVocabularyGroupRelLocalService.setAssetVocabularyGroupRels(
			allSpacesSystemAssetVocabulary.getVocabularyId(),
			new long[] {GroupConstants.GROUP_ID_ALL},
			DepotConstants.TYPE_SPACE);

		AssetCategory siteAssetCategory = _addAssetCategory(
			_addAssetVocabulary(_group.getGroupId()));

		JournalArticle journalArticle = _addJournalArticle(
			allSpacesSystemAssetCategory.getCategoryId(),
			siteAssetCategory.getCategoryId(),
			systemAssetCategory.getCategoryId());

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				StringBundler.concat(
					"Skipped the category ", systemAssetCategory.getName(),
					" of the entry CMS_MIGRATION_JOURNAL_ARTICLE_",
					journalArticle.getResourcePrimKey())));

		Assert.assertArrayEquals(
			ArrayUtil.sortedUnique(
				new long[] {
					allSpacesSystemAssetCategory.getCategoryId(),
					siteAssetCategory.getCategoryId()
				}),
			ArrayUtil.sortedUnique(_getAssetCategoryIds(journalArticle)));

		_assertAssetVocabularyGroupRelGroupIds(
			allSpacesSystemAssetVocabulary, GroupConstants.GROUP_ID_ALL);
		_assertAssetVocabularyGroupRelGroupIds(systemAssetVocabulary);
	}

	@Test
	public void testExecuteWithURLMappings() throws Exception {
		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			"<p>" + RandomTestUtil.randomString() + "</p>",
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		List<JSONObject> urlMappingJSONObjects = _getURLMappingJSONObjects(
			backgroundTaskResult);

		String groupURL =
			_portal.getPathFriendlyURLPublic() + _group.getFriendlyURL();

		ObjectEntry blogsEntryObjectEntry = _getObjectEntry(
			"CMS_MIGRATION_BLOGS_ENTRY",
			"CMS_MIGRATION_BLOGS_ENTRY_" + blogsEntry.getEntryId());

		_assertURLMapping(
			urlMappingJSONObjects,
			groupURL + _getObjectEntryPath(blogsEntryObjectEntry),
			StringBundler.concat(groupURL, "/b/", blogsEntry.getUrlTitle()),
			"update-manually", "blogs-entries");

		ObjectEntry journalArticleObjectEntry = _getObjectEntry(journalArticle);

		_assertURLMapping(
			urlMappingJSONObjects,
			groupURL + _getObjectEntryPath(journalArticleObjectEntry),
			StringBundler.concat(
				groupURL, "/w/",
				journalArticle.getUrlTitle(LocaleUtil.getSiteDefault())),
			"update-manually", "journal-articles");

		FileEntry attachmentFileEntry = _getAttachmentFileEntry(fileEntry);

		FriendlyURLEntry friendlyURLEntry =
			_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
				_portal.getClassNameId(FileEntry.class),
				fileEntry.getFileEntryId());

		_assertURLMapping(
			urlMappingJSONObjects,
			_dlURLHelper.getPreviewURL(
				attachmentFileEntry, attachmentFileEntry.getFileVersion(), null,
				StringPool.BLANK, false, false),
			StringBundler.concat(
				_portal.getPathContext(), "/documents/d",
				_group.getFriendlyURL(), StringPool.SLASH,
				friendlyURLEntry.getUrlTitle()),
			"update-manually", "file-entries");
	}

	@Test
	public void testExecuteWithURLMappingsAndGlobalSourceGroup()
		throws Exception {

		Group companyGroup = _groupLocalService.getCompanyGroup(
			_group.getCompanyId());

		String title = RandomTestUtil.randomString();

		JournalArticle globalJournalArticle = JournalTestUtil.addArticle(
			companyGroup.getGroupId(), title, RandomTestUtil.randomString());

		JournalTestUtil.addArticle(
			_group.getGroupId(), title, RandomTestUtil.randomString());

		JournalArticle otherGlobalJournalArticle = JournalTestUtil.addArticle(
			companyGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		try {
			BackgroundTaskResult backgroundTaskResult = _execute(
				companyGroup.getGroupId(), false);

			_assertSuccessful(backgroundTaskResult);

			List<JSONObject> urlMappingJSONObjects = _getURLMappingJSONObjects(
				backgroundTaskResult);

			String groupURL =
				_portal.getPathFriendlyURLPublic() + _group.getFriendlyURL();

			ObjectEntry globalJournalArticleObjectEntry = _getObjectEntry(
				globalJournalArticle);

			_assertURLMapping(
				urlMappingJSONObjects,
				groupURL + _getObjectEntryPath(globalJournalArticleObjectEntry),
				StringBundler.concat(
					groupURL, "/w/",
					globalJournalArticle.getUrlTitle(
						LocaleUtil.getSiteDefault())),
				"site-content", "journal-articles");

			ObjectEntry otherGlobalJournalArticleObjectEntry = _getObjectEntry(
				otherGlobalJournalArticle);

			_assertURLMapping(
				urlMappingJSONObjects,
				groupURL +
					_getObjectEntryPath(otherGlobalJournalArticleObjectEntry),
				StringBundler.concat(
					groupURL, "/w/",
					otherGlobalJournalArticle.getUrlTitle(
						LocaleUtil.getSiteDefault())),
				"update-manually", "journal-articles");
		}
		finally {
			_journalArticleLocalService.deleteArticle(globalJournalArticle);
			_journalArticleLocalService.deleteArticle(
				otherGlobalJournalArticle);
		}
	}

	@Test
	public void testExecuteWithUnavailableDefaultLanguage() throws Exception {
		Map<Locale, String> contentMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();
		Map<Locale, String> descriptionMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();
		Map<Locale, String> titleMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		ObjectEntry objectEntry = _migrateWithUnavailableDefaultLanguage(
			contentMap, descriptionMap, titleMap);

		Assert.assertEquals("es_ES", objectEntry.getDefaultLanguageId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			HashMapBuilder.put(
				"es_ES", contentMap.get(LocaleUtil.US)
			).build(),
			values.get("content_i18n"));
		Assert.assertEquals(
			HashMapBuilder.put(
				"es_ES", descriptionMap.get(LocaleUtil.US)
			).build(),
			values.get("description_i18n"));

		Assert.assertEquals(
			titleMap.get(LocaleUtil.US), objectEntry.getTitleValue("es_ES"));
	}

	@Test
	public void testExecuteWithUnavailableDefaultLanguageAndTranslation()
		throws Exception {

		Map<Locale, String> contentMap = HashMapBuilder.put(
			LocaleUtil.SPAIN, RandomTestUtil.randomString()
		).put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();
		Map<Locale, String> descriptionMap = HashMapBuilder.put(
			LocaleUtil.SPAIN, RandomTestUtil.randomString()
		).put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();
		Map<Locale, String> titleMap = HashMapBuilder.put(
			LocaleUtil.SPAIN, RandomTestUtil.randomString()
		).put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		ObjectEntry objectEntry = _migrateWithUnavailableDefaultLanguage(
			contentMap, descriptionMap, titleMap);

		Assert.assertEquals("es_ES", objectEntry.getDefaultLanguageId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			HashMapBuilder.put(
				"es_ES", contentMap.get(LocaleUtil.SPAIN)
			).build(),
			values.get("content_i18n"));
		Assert.assertEquals(
			HashMapBuilder.put(
				"es_ES", descriptionMap.get(LocaleUtil.SPAIN)
			).build(),
			values.get("description_i18n"));

		Assert.assertEquals(
			titleMap.get(LocaleUtil.SPAIN), objectEntry.getTitleValue("es_ES"));
	}

	@Test
	public void testExecuteWithUnchangedEntries() throws Exception {
		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			"<p>" + RandomTestUtil.randomString() + "</p>",
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assertSuccessful(_execute(_group.getGroupId(), false, false, true));

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false, false, true);

		_assertSuccessful(backgroundTaskResult);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		JSONObject countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(
			countsJSONObject.toString(), 0,
			countsJSONObject.getLong("journal-articles"));
		Assert.assertEquals(
			countsJSONObject.toString(), 3,
			countsJSONObject.getLong("unchanged-entries"));

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			BlogsEntry.class.getName(), blogsEntry.getEntryId());

		assetEntry.setPriority(2.5);

		_assetEntryLocalService.updateAssetEntry(assetEntry);

		_objectEntryLocalService.moveObjectEntryToTrash(
			TestPropsValues.getUserId(), _getObjectEntry(fileEntry),
			ServiceContextTestUtil.getServiceContext(_depotEntry.getGroupId()));

		JournalTestUtil.updateArticle(journalArticle);

		backgroundTaskResult = _execute(
			_group.getGroupId(), false, false, true);

		_assertSuccessful(backgroundTaskResult);

		jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(
			countsJSONObject.toString(), 1,
			countsJSONObject.getLong("blogs-entries"));
		Assert.assertEquals(
			countsJSONObject.toString(), 1,
			countsJSONObject.getLong("file-entries"));
		Assert.assertEquals(
			countsJSONObject.toString(), 1,
			countsJSONObject.getLong("journal-articles"));
		Assert.assertEquals(
			countsJSONObject.toString(), 0,
			countsJSONObject.getLong("unchanged-entries"));

		ObjectEntry objectEntry = _getObjectEntry(fileEntry);

		Assert.assertFalse(objectEntry.isInTrash());

		backgroundTaskResult = _execute(_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(
			countsJSONObject.toString(), 1,
			countsJSONObject.getLong("file-entries"));
		Assert.assertEquals(
			countsJSONObject.toString(), 0,
			countsJSONObject.getLong("unchanged-entries"));
	}

	@Test
	public void testExecuteWithUnchangedEntriesAndSystemAssetCategory()
		throws Exception {

		AssetVocabulary systemAssetVocabulary = _addAssetVocabulary(
			_group.getGroupId());

		AssetCategory systemAssetCategory = _addAssetCategory(
			systemAssetVocabulary);

		_makeSystem(systemAssetVocabulary);

		JournalArticle journalArticle = _addJournalArticle(
			systemAssetCategory.getCategoryId());

		_assertSuccessful(_execute(_group.getGroupId(), false, false, true));

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false, false, true);

		_assertSuccessful(backgroundTaskResult);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		JSONObject countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(
			countsJSONObject.toString(), 0,
			countsJSONObject.getLong("journal-articles"));
		Assert.assertEquals(
			countsJSONObject.toString(), 1,
			countsJSONObject.getLong("unchanged-entries"));

		AssetCategory siteAssetCategory = _addAssetCategory(
			_addAssetVocabulary(_group.getGroupId()));

		_assetEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), _group.getGroupId(),
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			new long[] {
				siteAssetCategory.getCategoryId(),
				systemAssetCategory.getCategoryId()
			},
			new String[0]);

		backgroundTaskResult = _execute(
			_group.getGroupId(), false, false, true);

		_assertSuccessful(backgroundTaskResult);

		jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		countsJSONObject = jsonObject.getJSONObject("counts");

		Assert.assertEquals(
			countsJSONObject.toString(), 1,
			countsJSONObject.getLong("journal-articles"));
		Assert.assertEquals(
			countsJSONObject.toString(), 0,
			countsJSONObject.getLong("unchanged-entries"));

		Assert.assertArrayEquals(
			new long[] {siteAssetCategory.getCategoryId()},
			_getAssetCategoryIds(journalArticle));
	}

	@Test
	public void testExecuteWithUnrestorableTrashedEntry() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		objectEntry.setStatus(WorkflowConstants.STATUS_IN_TRASH);

		_objectEntryLocalService.updateObjectEntry(objectEntry);

		String title = RandomTestUtil.randomString();

		JournalTestUtil.updateArticle(journalArticle, title);

		BackgroundTaskResult backgroundTaskResult = _execute(
			_group.getGroupId(), false);

		_assertSuccessful(backgroundTaskResult);

		String statusMessage = backgroundTaskResult.getStatusMessage();

		Assert.assertTrue(
			statusMessage,
			statusMessage.contains(
				"in the recycle bin because it could not be restored"));

		objectEntry = _getObjectEntry(journalArticle);

		Assert.assertTrue(objectEntry.isInTrash());

		_assertTitle(title, objectEntry);
	}

	@Test
	public void testExecuteWithUntranslatedDDMStructureName() throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), null);

		_executeWithSiteDefaultLocale();

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"CMS_MIGRATION_DDM_STRUCTURE_" +
						ddmStructure.getStructureId(),
					_group.getCompanyId());

		Assert.assertEquals(
			ddmStructure.getName(LocaleUtil.US),
			objectDefinition.getLabel(LocaleUtil.SPAIN));
	}

	@Test
	public void testExecuteWithUntranslatedDDMStructureNameInDefaultLanguage()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		ddmStructure.setNameMap(ddmStructure.getNameMap(), LocaleUtil.SPAIN);

		ddmStructure = _ddmStructureLocalService.updateDDMStructure(
			ddmStructure);

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), null);

		_executeWithSiteDefaultLocale();

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"CMS_MIGRATION_DDM_STRUCTURE_" +
						ddmStructure.getStructureId(),
					_group.getCompanyId());

		Assert.assertEquals(
			ddmStructure.getName(LocaleUtil.US),
			objectDefinition.getLabel(LocaleUtil.SPAIN));
	}

	@Test
	public void testExecuteWithUntranslatedDDMTemplateNameAndDifferentDefaultLanguage()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL, RandomTestUtil.randomString(),
			LocaleUtil.US);

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey());

		_executeWithSiteDefaultLocale();

		DDMTemplate migratedDDMTemplate =
			_ddmTemplateLocalService.getDDMTemplateByExternalReferenceCode(
				"CMS_MIGRATION_DDM_TEMPLATE_" + ddmTemplate.getTemplateId(),
				_group.getGroupId());

		Assert.assertEquals(
			ddmTemplate.getName(LocaleUtil.US),
			migratedDDMTemplate.getName(LocaleUtil.SPAIN, false));
	}

	@Test
	public void testExecuteWithUntranslatedDDMTemplateNameInDefaultLanguage()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL, RandomTestUtil.randomString(),
			LocaleUtil.US);

		ddmTemplate.setNameMap(ddmTemplate.getNameMap(), LocaleUtil.SPAIN);

		ddmTemplate = _ddmTemplateLocalService.updateDDMTemplate(ddmTemplate);

		JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey());

		_executeWithSiteDefaultLocale();

		DDMTemplate migratedDDMTemplate =
			_ddmTemplateLocalService.getDDMTemplateByExternalReferenceCode(
				"CMS_MIGRATION_DDM_TEMPLATE_" + ddmTemplate.getTemplateId(),
				_group.getGroupId());

		Assert.assertEquals(
			ddmTemplate.getName(LocaleUtil.US),
			migratedDDMTemplate.getName(LocaleUtil.SPAIN, false));
	}

	@Test
	public void testExecuteWithUntranslatedDLFileEntryTypeName()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(StringPool.BLANK);

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeLocalService.getFileEntryType(
				DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT);

		String originalName = dlFileEntryType.getName();

		dlFileEntryType.setNameMap(
			HashMapBuilder.put(
				LocaleUtil.US, DLFileEntryTypeConstants.NAME_BASIC_DOCUMENT
			).build(),
			LocaleUtil.US);

		dlFileEntryType = _dlFileEntryTypeLocalService.updateDLFileEntryType(
			dlFileEntryType);

		try {
			_executeWithSiteDefaultLocale();
		}
		finally {
			dlFileEntryType.setName(originalName);

			_dlFileEntryTypeLocalService.updateDLFileEntryType(dlFileEntryType);
		}

		ObjectEntry objectEntry = _getObjectEntry(fileEntry);

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertTrue(GetterUtil.getLong(values.get("file")) > 0);
	}

	private AssetCategory _addAssetCategory(AssetVocabulary assetVocabulary)
		throws Exception {

		return _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), assetVocabulary.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			ServiceContextTestUtil.getServiceContext(
				assetVocabulary.getGroupId()));
	}

	private AssetVocabulary _addAssetVocabulary(long groupId) throws Exception {
		return _assetVocabularyLocalService.addVocabulary(
			TestPropsValues.getUserId(), groupId, RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private void _addDynamicElement(
		Element rootElement, String data, String languageId, String name,
		String type) {

		Element dynamicElementElement = rootElement.addElement(
			"dynamic-element");

		dynamicElementElement.addAttribute("index-type", "text");
		dynamicElementElement.addAttribute("name", name);
		dynamicElementElement.addAttribute("type", type);

		Element dynamicContentElement = dynamicElementElement.addElement(
			"dynamic-content");

		dynamicContentElement.addAttribute("language-id", languageId);
		dynamicContentElement.addCDATA(data);
	}

	private LayoutPageTemplateEntry _addEditLayoutPageTemplateEntry(
			boolean autogenerated, long classNameId, Group group)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(), 0, null,
				classNameId, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0, true, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		Layout draftLayout = layout.fetchDraftLayout();

		UnicodeProperties typeSettingsUnicodeProperties =
			draftLayout.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.put(
			LayoutTypeSettingsConstants.KEY_AUTOGENERATED,
			String.valueOf(autogenerated));

		_layoutLocalService.updateTypeSettings(
			draftLayout, typeSettingsUnicodeProperties.toString());

		return layoutPageTemplateEntry;
	}

	private FileEntry _addFileEntry(String description) throws Exception {
		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".txt", ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomString(), null, description, null,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private JournalArticle _addJournalArticle(long... assetCategoryIds)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_assetEntryLocalService.updateEntry(
			TestPropsValues.getUserId(), _group.getGroupId(),
			JournalArticle.class.getName(), journalArticle.getResourcePrimKey(),
			assetCategoryIds, new String[0]);

		return journalArticle;
	}

	private JournalArticle _addJournalArticleWithImage(
			String alternativeText, FileEntry fileEntry, Locale locale)
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm("name");

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"image", "image", DDMFormFieldTypeConstants.IMAGE, "image",
				true, false, false));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		String languageId = LocaleUtil.toLanguageId(locale);

		rootElement.addAttribute("available-locales", languageId);
		rootElement.addAttribute("default-locale", languageId);

		_addDynamicElement(
			rootElement, RandomTestUtil.randomString(), languageId, "name",
			"text");
		_addDynamicElement(
			rootElement,
			JSONUtil.put(
				"alt", alternativeText
			).put(
				"fileEntryId", fileEntry.getFileEntryId()
			).put(
				"groupId", fileEntry.getGroupId()
			).put(
				"name", fileEntry.getFileName()
			).put(
				"title", fileEntry.getTitle()
			).put(
				"type", "document"
			).put(
				"uuid", fileEntry.getUuid()
			).toString(),
			languageId, "image", "image");

		return JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, document.asXML(),
			ddmStructure.getStructureKey(), null, locale);
	}

	private JournalArticle _addJournalArticleWithSmallImageURL(
			DDMStructure ddmStructure, String smallImageURL)
		throws Exception {

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				DDMStructureTestUtil.getSampleStructuredContent(),
				ddmStructure.getStructureKey(), null);

		journalArticle.setSmallImageSource(
			JournalArticleConstants.SMALL_IMAGE_SOURCE_URL);
		journalArticle.setSmallImageURL(smallImageURL);

		return _journalArticleLocalService.updateJournalArticle(journalArticle);
	}

	private String _addJournalContentPortlet(
			Layout layout, JournalArticle journalArticle)
		throws Exception {

		return LayoutTestUtil.addPortletToLayout(
			layout, JournalContentPortletKeys.JOURNAL_CONTENT,
			HashMapBuilder.put(
				"articleId", new String[] {journalArticle.getArticleId()}
			).put(
				"groupId",
				new String[] {String.valueOf(journalArticle.getGroupId())}
			).build());
	}

	private void _addLayoutPageTemplateEntry(
			long classNameId, Group group, String layoutPageTemplateEntryKey)
		throws Exception {

		_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(), 0,
			layoutPageTemplateEntryKey, classNameId, null,
			RandomTestUtil.randomString(),
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0, false, 0, 0,
			0, WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private ObjectEntry _addObjectEntry(
			long groupId, String objectFieldName, Serializable value)
		throws Exception {

		return _addObjectEntry(new long[0], groupId, objectFieldName, value);
	}

	private ObjectEntry _addObjectEntry(
			long[] assetCategoryIds, long groupId, String objectFieldName,
			Serializable value)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(groupId);

		serviceContext.setAssetCategoryIds(assetCategoryIds);

		return _objectEntryLocalService.addObjectEntry(
			groupId, TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				objectFieldName, value
			).build(),
			serviceContext);
	}

	private DDMStructure _addSelectDDMStructure(String... optionValues)
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm("name");

		DDMFormField ddmFormField = DDMFormTestUtil.createDDMFormField(
			"choice", "choice", DDMFormFieldTypeConstants.SELECT, "string",
			false, false, false);

		DDMFormFieldOptions ddmFormFieldOptions =
			ddmFormField.getDDMFormFieldOptions();

		for (String optionValue : optionValues) {
			ddmFormFieldOptions.addOptionLabel(
				optionValue, LocaleUtil.US, optionValue);
		}

		ddmForm.addDDMFormField(ddmFormField);

		return DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);
	}

	private DDMTemplate _addWidgetTemplate(long groupId, String script)
		throws Exception {

		return _ddmTemplateLocalService.addTemplate(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(), groupId,
			_portal.getClassNameId(AssetEntry.class), 0,
			_portal.getClassNameId(PortletDisplayTemplate.class),
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			null, DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, StringPool.BLANK,
			TemplateConstants.LANG_TYPE_FTL, script,
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private DDMTemplate _addWidgetTemplate(String script) throws Exception {
		return _addWidgetTemplate(_group.getGroupId(), script);
	}

	private void _assertAssetCategoryIds(
		ObjectEntry objectEntry, long... assetCategoryIds) {

		AssetEntry assetEntry = _assetEntryLocalService.fetchEntry(
			_objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		Assert.assertArrayEquals(assetCategoryIds, assetEntry.getCategoryIds());
	}

	private void _assertAssetVocabularyGroupRelGroupIds(
		AssetVocabulary assetVocabulary, long... groupIds) {

		List<AssetVocabularyGroupRel> assetVocabularyGroupRels =
			_assetVocabularyGroupRelLocalService.
				getAssetVocabularyGroupRelsByVocabularyId(
					assetVocabulary.getVocabularyId());

		long[] assetVocabularyGroupRelGroupIds =
			TransformUtil.transformToLongArray(
				assetVocabularyGroupRels, AssetVocabularyGroupRel::getGroupId);

		Arrays.sort(assetVocabularyGroupRelGroupIds);

		Arrays.sort(groupIds);

		Assert.assertArrayEquals(groupIds, assetVocabularyGroupRelGroupIds);

		for (AssetVocabularyGroupRel assetVocabularyGroupRel :
				assetVocabularyGroupRels) {

			Assert.assertEquals(
				DepotConstants.TYPE_SPACE,
				assetVocabularyGroupRel.getDepotEntryType());
		}
	}

	private void _assertContentDisplayAssetPublisher(
		ObjectEntry objectEntry, PortletPreferences portletPreferences) {

		String assetEntryXml = portletPreferences.getValue(
			"assetEntryXml", StringPool.BLANK);

		Assert.assertTrue(
			assetEntryXml, assetEntryXml.contains(objectEntry.getUuid()));

		Assert.assertEquals(
			PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
				"CMS-MIGRATION-CONTENT-DISPLAY",
			portletPreferences.getValue("displayStyle", StringPool.BLANK));
		Assert.assertEquals(
			"manual",
			portletPreferences.getValue("selectionStyle", StringPool.BLANK));

		long templateEntryId = GetterUtil.getLong(
			portletPreferences.getValue("templateEntryId", null));

		Assert.assertTrue(templateEntryId > 0);
	}

	private void _assertNoWidgetTemplateWarning(
			String statusMessage, String text)
		throws Exception {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(statusMessage);

		JSONArray warningsJSONArray = jsonObject.getJSONArray("warnings");

		for (int i = 0; i < warningsJSONArray.length(); i++) {
			String warning = warningsJSONArray.getString(i);

			Assert.assertFalse(
				warning,
				warning.contains("widget template") && warning.contains(text));
		}
	}

	private void _assertNotSearchable(ObjectEntry objectEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		_assertNotSearchable(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId(),
			objectEntry.getGroupId());
	}

	private void _assertNotSearchable(
			String className, long classPK, long groupId)
		throws Exception {

		SearchContext searchContext = new SearchContext();

		searchContext.setCompanyId(_group.getCompanyId());
		searchContext.setEnd(QueryUtil.ALL_POS);
		searchContext.setEntryClassNames(new String[] {className});
		searchContext.setGroupIds(new long[] {groupId});
		searchContext.setStart(QueryUtil.ALL_POS);
		searchContext.setUserId(TestPropsValues.getUserId());

		Indexer<?> indexer = IndexerRegistryUtil.nullSafeGetIndexer(className);

		Hits hits = indexer.search(searchContext);

		List<Long> classPKs = new ArrayList<>();

		for (com.liferay.portal.kernel.search.Document document :
				hits.getDocs()) {

			classPKs.add(
				GetterUtil.getLong(document.get(Field.ENTRY_CLASS_PK)));
		}

		Assert.assertFalse(classPKs.toString(), classPKs.contains(classPK));
	}

	private void _assertPortletPermissions(
			Role guestRole, boolean guestRoleView, Layout layout,
			String oldPortletId, Role siteMemberRole,
			boolean siteMemberRoleView)
		throws Exception {

		Assert.assertEquals(
			0,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				layout.getCompanyId(),
				JournalContentPortletKeys.JOURNAL_CONTENT,
				ResourceConstants.SCOPE_INDIVIDUAL,
				PortletPermissionUtil.getPrimaryKey(
					layout.getPlid(), oldPortletId)));

		String newPrimKey = PortletPermissionUtil.getPrimaryKey(
			layout.getPlid(),
			PortletIdCodec.encode(
				AssetPublisherPortletKeys.ASSET_PUBLISHER,
				PortletIdCodec.decodeInstanceId(oldPortletId)));

		Assert.assertEquals(
			guestRoleView,
			_resourcePermissionLocalService.hasResourcePermission(
				layout.getCompanyId(),
				AssetPublisherPortletKeys.ASSET_PUBLISHER,
				ResourceConstants.SCOPE_INDIVIDUAL, newPrimKey,
				guestRole.getRoleId(), ActionKeys.VIEW));
		Assert.assertEquals(
			siteMemberRoleView,
			_resourcePermissionLocalService.hasResourcePermission(
				layout.getCompanyId(),
				AssetPublisherPortletKeys.ASSET_PUBLISHER,
				ResourceConstants.SCOPE_INDIVIDUAL, newPrimKey,
				siteMemberRole.getRoleId(), ActionKeys.VIEW));
	}

	private void _assertSuccessful(BackgroundTaskResult backgroundTaskResult) {
		Assert.assertEquals(
			backgroundTaskResult.getStatusMessage(),
			BackgroundTaskConstants.STATUS_SUCCESSFUL,
			backgroundTaskResult.getStatus());
	}

	private void _assertTitle(String title, ObjectEntry objectEntry) {
		Map<String, Serializable> values = objectEntry.getValues();

		Map<String, String> localizedValues = (Map<String, String>)values.get(
			"title_i18n");

		Assert.assertTrue(
			localizedValues.toString(), localizedValues.containsValue(title));
	}

	private void _assertURLMapping(
			List<JSONObject> urlMappingJSONObjects, String newURL,
			String oldURL, String status, String type)
		throws Exception {

		JSONObject urlMappingJSONObject = _getURLMappingJSONObject(
			oldURL, urlMappingJSONObjects);

		Assert.assertEquals(newURL, urlMappingJSONObject.getString("newURL"));
		Assert.assertEquals(status, urlMappingJSONObject.getString("status"));
		Assert.assertEquals(type, urlMappingJSONObject.getString("type"));
	}

	private void _deleteDepotEntry(DepotEntry depotEntry) throws Exception {
		for (DepotEntryGroupRel depotEntryGroupRel :
				_depotEntryGroupRelLocalService.getDepotEntryGroupRels(
					depotEntry)) {

			_depotEntryGroupRelLocalService.deleteDepotEntryGroupRel(
				depotEntryGroupRel);
		}

		_depotEntryLocalService.deleteDepotEntry(depotEntry);
	}

	private void _deleteObjectDefinition(ObjectDefinition objectDefinition)
		throws Exception {

		List<ObjectRelationship> objectRelationships =
			_objectRelationshipLocalService.getObjectRelationships(
				objectDefinition.getObjectDefinitionId());

		for (ObjectRelationship objectRelationship : objectRelationships) {
			if (!objectRelationship.isEdge()) {
				continue;
			}

			_objectRelationshipLocalService.updateObjectRelationship(
				objectRelationship.getExternalReferenceCode(),
				objectRelationship.getObjectRelationshipId(),
				objectRelationship.getParameterObjectFieldId(),
				objectRelationship.getDeletionType(),
				objectRelationship.getDescriptionMap(), false,
				objectRelationship.getLabelMap(), null);
		}

		_objectDefinitionLocalService.deleteObjectDefinition(
			objectDefinition.getObjectDefinitionId());

		for (ObjectRelationship objectRelationship : objectRelationships) {
			ObjectDefinition repeatableGroupObjectDefinition =
				_objectDefinitionLocalService.fetchObjectDefinition(
					objectRelationship.getObjectDefinitionId2());

			if (repeatableGroupObjectDefinition != null) {
				_deleteObjectDefinition(repeatableGroupObjectDefinition);
			}
		}
	}

	private void _deleteResourcePermissions(
			String className, long classPK, Role role)
		throws Exception {

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), className,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(classPK),
			role.getRoleId(), new String[0]);
	}

	private BackgroundTaskResult _execute(
			long sourceGroupId, boolean rewritePages)
		throws Exception {

		return _execute(sourceGroupId, false, rewritePages);
	}

	private BackgroundTaskResult _execute(
			long sourceGroupId, boolean migrateRepeatableFields,
			boolean rewritePages)
		throws Exception {

		return _execute(
			sourceGroupId, migrateRepeatableFields, rewritePages, false);
	}

	private BackgroundTaskResult _execute(
			long sourceGroupId, boolean migrateRepeatableFields,
			boolean rewritePages, boolean skipUnchangedEntries)
		throws Exception {

		return _execute(
			HashMapBuilder.<String, Serializable>put(
				"depotEntryId", _depotEntry.getDepotEntryId()
			).put(
				"migrateBlogsEntries", true
			).put(
				"migrateFileEntries", true
			).put(
				"migrateJournalArticles", true
			).put(
				"migrateRepeatableFields", migrateRepeatableFields
			).put(
				"rewritePages", rewritePages
			).put(
				"skipUnchangedEntries", skipUnchangedEntries
			).put(
				"sourceGroupId", sourceGroupId
			).build());
	}

	private BackgroundTaskResult _execute(
			Map<String, Serializable> taskContextMap)
		throws Exception {

		// Add the background task without queueing it, so that the attachments
		// of the migration have a background task

		com.liferay.portal.background.task.model.BackgroundTask
			backgroundTaskModel =
				_backgroundTaskLocalService.createBackgroundTask(
					_counterLocalService.increment());

		backgroundTaskModel.setGroupId(_group.getGroupId());
		backgroundTaskModel.setCompanyId(_group.getCompanyId());
		backgroundTaskModel.setUserId(TestPropsValues.getUserId());
		backgroundTaskModel.setName(RandomTestUtil.randomString());
		backgroundTaskModel.setTaskExecutorClassName(
			"com.liferay.cms.migration.web.internal.background.task." +
				"CMSMigrationBackgroundTaskExecutor");

		backgroundTaskModel = _backgroundTaskLocalService.addBackgroundTask(
			backgroundTaskModel);

		_backgroundTaskIds.add(backgroundTaskModel.getBackgroundTaskId());

		BackgroundTask backgroundTask =
			_backgroundTaskManager.getBackgroundTask(
				backgroundTaskModel.getBackgroundTaskId());

		return _backgroundTaskExecutor.execute(
			(BackgroundTask)ProxyUtil.newProxyInstance(
				BackgroundTask.class.getClassLoader(),
				new Class<?>[] {BackgroundTask.class},
				(proxy, method, arguments) -> {
					if (Objects.equals(method.getName(), "getTaskContextMap")) {
						return taskContextMap;
					}

					return method.invoke(backgroundTask, arguments);
				}));
	}

	private BackgroundTaskResult _executeWithObjectEntries(
			boolean migrateFileEntries, String titleObjectFieldNames)
		throws Exception {

		return _execute(
			HashMapBuilder.<String, Serializable>put(
				"depotEntryId", _depotEntry.getDepotEntryId()
			).put(
				"migrateFileEntries", migrateFileEntries
			).put(
				"migrateObjectEntries", true
			).put(
				"sourceGroupId", _group.getGroupId()
			).put(
				"titleObjectFieldNames", titleObjectFieldNames
			).build());
	}

	private void _executeWithSiteDefaultLocale() throws Exception {
		Locale originalDefaultLocale = LocaleThreadLocal.getDefaultLocale();
		Locale originalSiteDefaultLocale =
			LocaleThreadLocal.getSiteDefaultLocale();

		try {
			LocaleThreadLocal.setDefaultLocale(LocaleUtil.SPAIN);
			LocaleThreadLocal.setSiteDefaultLocale(LocaleUtil.SPAIN);

			_assertSuccessful(_execute(_group.getGroupId(), false));
		}
		finally {
			LocaleThreadLocal.setDefaultLocale(originalDefaultLocale);
			LocaleThreadLocal.setSiteDefaultLocale(originalSiteDefaultLocale);
		}
	}

	private long[] _getAssetCategoryIds(JournalArticle journalArticle)
		throws Exception {

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		return assetEntry.getCategoryIds();
	}

	private PortletPreferences _getAssetPublisherPortletPreferences(
			Layout layout)
		throws Exception {

		layout = _layoutLocalService.getLayout(layout.getPlid());

		LayoutTypePortlet layoutTypePortlet =
			(LayoutTypePortlet)layout.getLayoutType();

		for (String portletId : layoutTypePortlet.getPortletIds()) {
			if (!Objects.equals(
					PortletIdCodec.decodePortletName(portletId),
					AssetPublisherPortletKeys.ASSET_PUBLISHER)) {

				continue;
			}

			return _portletPreferencesLocalService.getPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);
		}

		throw new AssertionError(
			"Layout " + layout.getPlid() + " has no Asset Publisher");
	}

	private String _getAssetPublisherPreferenceValue(Layout layout, String name)
		throws Exception {

		PortletPreferences portletPreferences =
			_getAssetPublisherPortletPreferences(layout);

		return portletPreferences.getValue(name, null);
	}

	private FileEntry _getAttachmentFileEntry(FileEntry fileEntry)
		throws Exception {

		ObjectEntry objectEntry = _getObjectEntry(fileEntry);

		Map<String, Serializable> values = objectEntry.getValues();

		return _dlAppLocalService.getFileEntry(
			GetterUtil.getLong(values.get("file")));
	}

	private String _getContent(int wordCount) {
		StringBundler sb = new StringBundler((wordCount * 2) + 2);

		sb.append("<p>");

		for (int i = 0; i < wordCount; i++) {
			sb.append(RandomTestUtil.randomString());
			sb.append(StringPool.SPACE);
		}

		sb.append("</p>");

		return sb.toString();
	}

	private String _getDocumentLibraryWidgetWarning(Layout layout)
		throws Exception {

		Group group = layout.getGroup();

		return StringBundler.concat(
			"The Documents and Media widget on the page ",
			layout.getFriendlyURL(), " (site ", group.getDescriptiveName(),
			", PLID ", layout.getPlid(), ")");
	}

	private String _getDynamicElement(
		String data, String name, String type,
		String... nestedDynamicElements) {

		StringBundler sb = new StringBundler();

		sb.append("<dynamic-element field-reference=\"");
		sb.append(name);
		sb.append("\" index-type=\"text\" instance-id=\"");
		sb.append(RandomTestUtil.randomString(8));
		sb.append("\" name=\"");
		sb.append(name);
		sb.append("\" type=\"");
		sb.append(type);
		sb.append("\">");

		if (data != null) {
			sb.append("<dynamic-content language-id=\"en_US\"><![CDATA[");
			sb.append(data);
			sb.append("]]></dynamic-content>");
		}

		for (String nestedDynamicElement : nestedDynamicElements) {
			sb.append(nestedDynamicElement);
		}

		sb.append("</dynamic-element>");

		return sb.toString();
	}

	private String _getFileEntryData(FileEntry fileEntry) {
		return JSONUtil.put(
			"alt", StringPool.BLANK
		).put(
			"fileEntryId", fileEntry.getFileEntryId()
		).put(
			"groupId", fileEntry.getGroupId()
		).put(
			"name", fileEntry.getFileName()
		).put(
			"title", fileEntry.getTitle()
		).put(
			"type", "document"
		).put(
			"uuid", fileEntry.getUuid()
		).toString();
	}

	private List<ObjectEntry> _getItemObjectEntries(ObjectEntry objectEntry)
		throws Exception {

		List<ObjectEntry> itemObjectEntries = new ArrayList<>();

		for (ObjectRelationship objectRelationship :
				_objectRelationshipLocalService.getObjectRelationships(
					objectEntry.getObjectDefinitionId())) {

			itemObjectEntries.addAll(
				_objectEntryLocalService.getOneToManyObjectEntries(
					objectEntry.getGroupId(),
					objectRelationship.getObjectRelationshipId(), null, true,
					objectEntry.getObjectEntryId(), true, null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
		}

		itemObjectEntries.sort(
			Comparator.comparingInt(
				itemObjectEntry -> GetterUtil.getInteger(
					StringUtil.extractLast(
						itemObjectEntry.getExternalReferenceCode(),
						StringPool.UNDERLINE))));

		return itemObjectEntries;
	}

	private DDMTemplate _getMigratedWidgetTemplate(DDMTemplate ddmTemplate)
		throws Exception {

		return _ddmTemplateLocalService.getDDMTemplateByExternalReferenceCode(
			"CMS_MIGRATION_WIDGET_TEMPLATE_" + ddmTemplate.getTemplateId(),
			_group.getGroupId());
	}

	private MockHttpServletRequest _getMockHttpServletRequest(Layout layout)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			"org.apache.catalina.core.DISPATCHER_TYPE", DispatcherType.REQUEST);
		mockHttpServletRequest.setMethod(HttpMethods.GET);

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(_group.getCompanyId()), _group,
			layout);

		themeDisplay.setRequest(mockHttpServletRequest);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockHttpServletRequest;
	}

	private Set<Long> _getObjectDefinitionIds() {
		DynamicQuery dynamicQuery =
			_objectDefinitionLocalService.dynamicQuery();

		dynamicQuery.add(
			RestrictionsFactoryUtil.eq("companyId", _group.getCompanyId()));
		dynamicQuery.add(
			RestrictionsFactoryUtil.like(
				"externalReferenceCode", "CMS_MIGRATION_%"));
		dynamicQuery.setProjection(
			ProjectionFactoryUtil.property("objectDefinitionId"));

		return new TreeSet<>(
			_objectDefinitionLocalService.dynamicQuery(dynamicQuery));
	}

	private ObjectEntry _getObjectEntry(FileEntry fileEntry) throws Exception {
		return _getObjectEntry(
			"CMS_MIGRATION_DL_FILE_ENTRY_TYPE_0",
			"CMS_MIGRATION_FILE_ENTRY_" + fileEntry.getFileEntryId());
	}

	private ObjectEntry _getObjectEntry(JournalArticle journalArticle)
		throws Exception {

		return _getObjectEntry(
			"CMS_MIGRATION_DDM_STRUCTURE_" + journalArticle.getDDMStructureId(),
			"CMS_MIGRATION_JOURNAL_ARTICLE_" +
				journalArticle.getResourcePrimKey());
	}

	private ObjectEntry _getObjectEntry(
			String objectDefinitionExternalReferenceCode,
			String objectEntryExternalReferenceCode)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinitionExternalReferenceCode,
					_group.getCompanyId());

		return _objectEntryLocalService.getObjectEntry(
			objectEntryExternalReferenceCode, _depotEntry.getGroupId(),
			objectDefinition.getObjectDefinitionId());
	}

	private String _getObjectEntryPath(ObjectEntry objectEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		FriendlyURLEntry friendlyURLEntry =
			_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
				_portal.getClassNameId(objectDefinition.getClassName()),
				objectEntry.getObjectEntryId());

		Group depotGroup = _depotEntry.getGroup();

		return StringBundler.concat(
			StringPool.SLASH, objectDefinition.getFriendlyURLSeparator(),
			depotGroup.getFriendlyURL(), StringPool.SLASH,
			friendlyURLEntry.getUrlTitle());
	}

	private ObjectField _getTextObjectField(String name) {
		return new TextObjectFieldBuilder(
		).labelMap(
			RandomTestUtil.randomLocaleStringMap()
		).name(
			name
		).build();
	}

	private String _getTextsContent(String... texts) {
		StringBundler sb = new StringBundler();

		sb.append("<root available-locales=\"en_US\" ");
		sb.append("default-locale=\"en_US\">");

		for (String text : texts) {
			sb.append(
				_getDynamicElement(
					text, "text", DDMFormFieldTypeConstants.TEXT));
		}

		sb.append("</root>");

		return sb.toString();
	}

	private JSONObject _getURLMappingJSONObject(
		String oldURL, List<JSONObject> urlMappingJSONObjects) {

		for (JSONObject urlMappingJSONObject : urlMappingJSONObjects) {
			if (oldURL.equals(urlMappingJSONObject.getString("oldURL"))) {
				return urlMappingJSONObject;
			}
		}

		throw new AssertionError(
			StringBundler.concat(
				"No URL mapping for ", oldURL, " in ", urlMappingJSONObjects));
	}

	/**
	 * Returns the URL mappings that the last migration stored as an attachment
	 * of its background task, after asserting that its report only counts
	 * them.
	 */
	private List<JSONObject> _getURLMappingJSONObjects(
			BackgroundTaskResult backgroundTaskResult)
		throws Exception {

		BackgroundTask backgroundTask =
			_backgroundTaskManager.getBackgroundTask(
				_backgroundTaskIds.get(_backgroundTaskIds.size() - 1));

		List<FileEntry> fileEntries =
			backgroundTask.getAttachmentsFileEntries();

		Assert.assertEquals(fileEntries.toString(), 1, fileEntries.size());

		FileEntry fileEntry = fileEntries.get(0);

		Assert.assertEquals("url-mappings.jsonl.gz", fileEntry.getTitle());

		List<JSONObject> urlMappingJSONObjects = new ArrayList<>();

		try (BufferedReader bufferedReader = new BufferedReader(
				new InputStreamReader(
					new GZIPInputStream(fileEntry.getContentStream()),
					StandardCharsets.UTF_8))) {

			String line = null;

			while ((line = bufferedReader.readLine()) != null) {
				urlMappingJSONObjects.add(
					JSONFactoryUtil.createJSONObject(line));
			}
		}

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			backgroundTaskResult.getStatusMessage());

		JSONObject urlMappingsJSONObject = jsonObject.getJSONObject(
			"urlMappings");

		Assert.assertEquals(
			urlMappingsJSONObject.toString(), 2,
			urlMappingsJSONObject.length());
		Assert.assertEquals(
			ListUtil.count(
				urlMappingJSONObjects,
				urlMappingJSONObject -> Objects.equals(
					urlMappingJSONObject.getString("status"),
					"update-manually")),
			urlMappingsJSONObject.getLong("actionRequiredCount"));
		Assert.assertEquals(
			urlMappingJSONObjects.size(),
			urlMappingsJSONObject.getLong("count"));

		return urlMappingJSONObjects;
	}

	private boolean _hasViewResourcePermission(
			ObjectEntry objectEntry, Role role)
		throws Exception {

		return _resourcePermissionLocalService.hasResourcePermission(
			objectEntry.getCompanyId(), objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role.getRoleId(),
			ActionKeys.VIEW);
	}

	private void _makeSystem(AssetVocabulary assetVocabulary) {
		assetVocabulary.setSettings(
			UnicodePropertiesBuilder.fastLoad(
				assetVocabulary.getSettings()
			).put(
				"system", true
			).buildString());

		_assetVocabularyLocalService.updateAssetVocabulary(assetVocabulary);
	}

	private ObjectEntry _migrateWithUnavailableDefaultLanguage(
			Map<Locale, String> contentMap, Map<Locale, String> descriptionMap,
			Map<Locale, String> titleMap)
		throws Exception {

		DDMForm ddmForm = DDMFormTestUtil.createDDMForm(
			DDMFormTestUtil.createAvailableLocales(
				LocaleUtil.SPAIN, LocaleUtil.US),
			LocaleUtil.US);

		ddmForm.addDDMFormField(
			DDMFormTestUtil.createDDMFormField(
				"content", "content", DDMFormFieldTypeConstants.TEXT, "string",
				true, false, false, LocaleUtil.SPAIN, LocaleUtil.US));

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm,
			LocaleUtil.US);

		JournalArticle journalArticle = _journalArticleLocalService.addArticle(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, titleMap,
			descriptionMap,
			DDMStructureTestUtil.getSampleStructuredContent(
				"content", Collections.singletonList(contentMap),
				LocaleUtil.toLanguageId(LocaleUtil.US)),
			ddmStructure.getStructureId(), null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Set<Locale> availableLocales = LanguageUtil.getCompanyAvailableLocales(
			_group.getCompanyId());
		Locale defaultLocale = LocaleUtil.getDefault();
		Locale originalDefaultLocale = LocaleThreadLocal.getDefaultLocale();
		Locale originalSiteDefaultLocale =
			LocaleThreadLocal.getSiteDefaultLocale();

		try {
			CompanyTestUtil.resetCompanyLocales(
				_group.getCompanyId(),
				Collections.singletonList(LocaleUtil.SPAIN), LocaleUtil.SPAIN);

			LocaleThreadLocal.setDefaultLocale(LocaleUtil.SPAIN);
			LocaleThreadLocal.setSiteDefaultLocale(LocaleUtil.SPAIN);

			_assertSuccessful(_execute(_group.getGroupId(), false));
		}
		finally {
			LocaleThreadLocal.setDefaultLocale(originalDefaultLocale);
			LocaleThreadLocal.setSiteDefaultLocale(originalSiteDefaultLocale);

			CompanyTestUtil.resetCompanyLocales(
				_group.getCompanyId(), availableLocales, defaultLocale);
		}

		return _getObjectEntry(journalArticle);
	}

	private ObjectDefinition _publishSiteScopedObjectDefinition(
			ObjectField objectField)
		throws Exception {

		return ObjectDefinitionTestUtil.publishObjectDefinition(
			Collections.singletonList(objectField),
			ObjectDefinitionConstants.SCOPE_SITE);
	}

	private void _pushServiceContext(
			MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setRequest(mockHttpServletRequest);

		ServiceContextThreadLocal.pushServiceContext(serviceContext);
	}

	private String _render(DDMTemplate ddmTemplate, ObjectEntry objectEntry)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(
				LayoutTestUtil.addTypeContentLayout(_group));

		TemplateEntry templateEntry =
			_templateEntryLocalService.getTemplateEntryByExternalReferenceCode(
				"CMS_MIGRATION_DDM_TEMPLATE_" + ddmTemplate.getTemplateId(),
				_group.getGroupId());

		InfoItemTemplatedRenderer<ObjectEntry> infoItemTemplatedRenderer =
			(InfoItemTemplatedRenderer<ObjectEntry>)
				_infoItemRendererRegistry.getInfoItemRenderer(
					"com.liferay.template.internal.info.item.renderer." +
						"TemplateInfoItemTemplatedRenderer");

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_pushServiceContext(mockHttpServletRequest);

		try {
			infoItemTemplatedRenderer.render(
				objectEntry, String.valueOf(templateEntry.getTemplateEntryId()),
				mockHttpServletRequest, mockHttpServletResponse);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		return mockHttpServletResponse.getContentAsString();
	}

	private String _renderAssetPublisherWidgetTemplate(
			BlogsEntry blogsEntry, Layout layout)
		throws Exception {

		return _renderAssetPublisherWidgetTemplate(
			blogsEntry, layout, "CMS-MIGRATION-CONTENT-DISPLAY");
	}

	private String _renderAssetPublisherWidgetTemplate(
			BlogsEntry blogsEntry, Layout layout, String templateKey)
		throws Exception {

		return _renderAssetPublisherWidgetTemplate(
			layout,
			_getObjectEntry(
				"CMS_MIGRATION_BLOGS_ENTRY",
				"CMS_MIGRATION_BLOGS_ENTRY_" + blogsEntry.getEntryId()),
			templateKey);
	}

	private String _renderAssetPublisherWidgetTemplate(
			Layout layout, ObjectEntry objectEntry, String templateKey)
		throws Exception {

		Map<String, Object> contextObjects = new HashMap<>();

		PortletPreferences portletPreferences =
			_getAssetPublisherPortletPreferences(layout);

		Map<String, String[]> map = portletPreferences.getMap();

		for (Map.Entry<String, String[]> entry : map.entrySet()) {
			String[] values = entry.getValue();

			if (ArrayUtil.isEmpty(values)) {
				continue;
			}

			contextObjects.put(entry.getKey(), values[0]);
		}

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(layout);

		_pushServiceContext(mockHttpServletRequest);

		try {
			return _portletDisplayTemplateManager.renderDDMTemplate(
				_portal.getClassNameId(AssetEntry.class), contextObjects,
				templateKey,
				Collections.singletonList(
					_assetEntryLocalService.getEntry(
						objectEntry.getModelClassName(),
						objectEntry.getObjectEntryId())),
				_group.getGroupId(), mockHttpServletRequest,
				new MockHttpServletResponse(), false);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _setResourcePermissions(
			String className, long classPK, Role role, String... actionIds)
		throws Exception {

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), className,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(classPK),
			role.getRoleId(), actionIds);
	}

	private void _testExecuteWithJournalArticleDates(
			JournalArticle journalArticle)
		throws Exception {

		long time = (System.currentTimeMillis() / Time.SECOND) * Time.SECOND;

		Date createDate = new Date(time - (Time.YEAR * 3));

		journalArticle.setCreateDate(createDate);

		Date modifiedDate = new Date(time - Time.YEAR);

		journalArticle.setModifiedDate(modifiedDate);

		Date displayDate = new Date(time - (Time.YEAR * 2));

		journalArticle.setDisplayDate(displayDate);

		journalArticle = _journalArticleLocalService.updateJournalArticle(
			journalArticle);

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			JournalArticle.class.getName(),
			journalArticle.getResourcePrimKey());

		assetEntry.setPublishDate(displayDate);

		_assetEntryLocalService.updateAssetEntry(assetEntry);

		_assertSuccessful(_execute(_group.getGroupId(), false));

		ObjectEntry objectEntry = _getObjectEntry(journalArticle);

		Assert.assertEquals(createDate, objectEntry.getCreateDate());
		Assert.assertEquals(displayDate, objectEntry.getDisplayDate());
		Assert.assertEquals(modifiedDate, objectEntry.getModifiedDate());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				objectEntry.getObjectDefinitionId());

		assetEntry = _assetEntryLocalService.getEntry(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		Assert.assertEquals(createDate, assetEntry.getCreateDate());
		Assert.assertEquals(modifiedDate, assetEntry.getModifiedDate());
		Assert.assertEquals(displayDate, assetEntry.getPublishDate());
	}

	private void _withNewDepotEntry(UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		DepotEntry depotEntry = _depotEntry;

		_depotEntry = _addDepotEntry();

		try {
			unsafeRunnable.run();
		}
		finally {
			_deleteDepotEntry(_depotEntry);

			_depotEntry = depotEntry;
		}
	}

	private static final String _PID_BLOGS_PORTLET_INSTANCE_CONFIGURATION =
		"com.liferay.blogs.web.internal.configuration." +
			"BlogsPortletInstanceConfiguration";

	private static final String _PID_DL_CONFIGURATION =
		"com.liferay.document.library.configuration.DLConfiguration";

	@DeleteAfterTestRun
	private Group _anotherGroup;

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetVocabularyGroupRelLocalService
		_assetVocabularyGroupRelLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject(
		filter = "background.task.executor.class.name=com.liferay.cms.migration.web.internal.background.task.CMSMigrationBackgroundTaskExecutor"
	)
	private BackgroundTaskExecutor _backgroundTaskExecutor;

	private final List<Long> _backgroundTaskIds = new ArrayList<>();

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	@Inject
	private BackgroundTaskManager _backgroundTaskManager;

	@Inject
	private BlogsEntryLocalService _blogsEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private CounterLocalService _counterLocalService;

	@Inject
	private DDMStructureLocalService _ddmStructureLocalService;

	@Inject
	private DDMTemplateLocalService _ddmTemplateLocalService;

	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@Inject
	private DLURLHelper _dlURLHelper;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private InfoItemRendererRegistry _infoItemRendererRegistry;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectEntryService _objectEntryService;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Inject
	private ObjectValidationRuleLocalService _objectValidationRuleLocalService;

	private Set<Long> _originalObjectDefinitionIds;

	@Inject
	private Portal _portal;

	@Inject
	private PortletDisplayTemplateManager _portletDisplayTemplateManager;

	@Inject
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Inject
	private ReadingTimeEntryLocalService _readingTimeEntryLocalService;

	private ObjectDefinition _relatedObjectDefinition;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@DeleteAfterTestRun
	private Role _role;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject
	private TemplateEntryLocalService _templateEntryLocalService;

	@Inject
	private UserLocalService _userLocalService;

}