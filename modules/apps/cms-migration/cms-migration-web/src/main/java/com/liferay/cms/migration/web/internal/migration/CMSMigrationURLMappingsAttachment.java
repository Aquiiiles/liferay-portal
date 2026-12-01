/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration;

import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.string.CharPool;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.util.FileUtil;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Stores the URL mappings of a migration as an attachment of its background
 * task, so that reading the migration report does not load them. The
 * attachment is a gzipped file with one URL mapping in JSON per line, in the
 * order that the mappings are listed.
 *
 * @author Lino Alves
 */
public class CMSMigrationURLMappingsAttachment {

	public static final String FILE_NAME = "url-mappings.jsonl.gz";

	public static void add(
			BackgroundTaskManager backgroundTaskManager, long backgroundTaskId,
			List<CMSMigrationURLMapping> cmsMigrationURLMappings, long userId)
		throws Exception {

		File file = FileUtil.createTempFile("gz");

		try {
			try (Writer writer = new BufferedWriter(
					new OutputStreamWriter(
						new GZIPOutputStream(new FileOutputStream(file)),
						StandardCharsets.UTF_8))) {

				for (CMSMigrationURLMapping cmsMigrationURLMapping :
						cmsMigrationURLMappings) {

					writer.write(
						String.valueOf(cmsMigrationURLMapping.toJSONObject()));
					writer.write(CharPool.NEW_LINE);
				}
			}

			backgroundTaskManager.addBackgroundTaskAttachment(
				userId, backgroundTaskId, FILE_NAME, file);
		}
		finally {
			FileUtil.delete(file);
		}
	}

	/**
	 * Passes every URL mapping of the migration to the consumer, reading one
	 * line of the attachment at a time.
	 */
	public static void forEach(
			BackgroundTask backgroundTask,
			UnsafeConsumer<CMSMigrationURLMapping, Exception> unsafeConsumer)
		throws Exception {

		_read(backgroundTask, 0, Integer.MAX_VALUE, unsafeConsumer);
	}

	/**
	 * Returns the URL mappings of the migration from the start position
	 * (inclusive) to the end position (exclusive).
	 */
	public static List<CMSMigrationURLMapping> getCMSMigrationURLMappings(
			BackgroundTask backgroundTask, int start, int end)
		throws Exception {

		List<CMSMigrationURLMapping> cmsMigrationURLMappings =
			new ArrayList<>();

		_read(backgroundTask, start, end, cmsMigrationURLMappings::add);

		return cmsMigrationURLMappings;
	}

	private static FileEntry _fetchFileEntry(BackgroundTask backgroundTask)
		throws Exception {

		if (backgroundTask.getAttachmentsFileEntriesCount() == 0) {
			return null;
		}

		for (FileEntry fileEntry : backgroundTask.getAttachmentsFileEntries()) {
			if (Objects.equals(fileEntry.getTitle(), FILE_NAME)) {
				return fileEntry;
			}
		}

		return null;
	}

	private static void _read(
			BackgroundTask backgroundTask, int start, int end,
			UnsafeConsumer<CMSMigrationURLMapping, Exception> unsafeConsumer)
		throws Exception {

		FileEntry fileEntry = _fetchFileEntry(backgroundTask);

		if (fileEntry == null) {
			return;
		}

		try (BufferedReader bufferedReader = new BufferedReader(
				new InputStreamReader(
					new GZIPInputStream(fileEntry.getContentStream()),
					StandardCharsets.UTF_8))) {

			int index = 0;
			String line = null;

			while ((index < end) &&
				   ((line = bufferedReader.readLine()) != null)) {

				if (index >= start) {
					unsafeConsumer.accept(
						CMSMigrationURLMapping.of(
							JSONFactoryUtil.createJSONObject(line)));
				}

				index++;
			}
		}
	}

}