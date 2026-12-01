/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import Configuration from '../../../src/main/resources/META-INF/resources/js/components/configuration/Configuration';

const PORTLET_NAMESPACE = '_portletNamespace_';

const GROUPS = [
	{label: 'Site 1', value: '1'},
	{label: 'Site 2', value: '2'},
];

const SPACES = [
	{label: 'Space 1', value: '10'},
	{label: 'Space 2', value: '20'},
];

const SOURCE_SITE = /cms-migration-source-site/;

const TARGET_SPACE = 'cms-migration-target-space';

function renderConfiguration({
	groups = GROUPS,
	migrationIncomplete = false,
	spaces = SPACES,
} = {}) {
	return render(
		<Configuration
			groups={groups}
			migrationIncomplete={migrationIncomplete}
			portletNamespace={PORTLET_NAMESPACE}
			spaces={spaces}
			startCMSMigrationURL="http://localhost/start"
			title="CMS Migration"
		/>
	);
}

async function pick(field: RegExp | string, option: string) {
	await userEvent.click(screen.getByRole('combobox', {name: field}));
	await userEvent.click(screen.getByRole('option', {name: option}));
}

async function submitConfiguration() {
	const button = screen.getByRole<HTMLButtonElement>('button', {
		name: 'cms-migration-start',
	});

	const {form} = button;

	if (!form) {
		throw new Error('The start button is not inside a form');
	}

	const onSubmit = jest.fn((event: Event) => event.preventDefault());

	form.addEventListener('submit', onSubmit);

	await userEvent.click(button);

	return {button, form, onSubmit};
}

describe('Configuration', () => {
	afterEach(() => {
		window.sessionStorage.clear();
	});

	it('shows the title and the description of the migration', () => {
		renderConfiguration();

		expect(
			screen.getByRole('heading', {name: 'CMS Migration'})
		).toBeInTheDocument();
		expect(
			screen.getByText('cms-migration-description')
		).toBeInTheDocument();
	});

	it('posts the namespaced configuration to the start migration URL', async () => {
		renderConfiguration();

		const {form, onSubmit} = await submitConfiguration();

		expect(onSubmit).toHaveBeenCalledTimes(1);
		expect(form).toHaveAttribute('action', 'http://localhost/start');
		expect(form).toHaveAttribute('method', 'post');
		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}depotEntryId`]: '10',
			[`${PORTLET_NAMESPACE}migrateBlogsEntries`]: true,
			[`${PORTLET_NAMESPACE}migrateFileEntries`]: true,
			[`${PORTLET_NAMESPACE}migrateJournalArticles`]: true,
			[`${PORTLET_NAMESPACE}migrateObjectEntries`]: false,
			[`${PORTLET_NAMESPACE}migrateRepeatableFields`]: false,
			[`${PORTLET_NAMESPACE}rewritePages`]: true,
			[`${PORTLET_NAMESPACE}skipUnchangedEntries`]: false,
			[`${PORTLET_NAMESPACE}sourceGroupId`]: '1',
		});
	});

	it('posts the selected source site', async () => {
		renderConfiguration();

		await pick(SOURCE_SITE, 'Site 2');

		const {form, onSubmit} = await submitConfiguration();

		expect(onSubmit).toHaveBeenCalledTimes(1);
		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}sourceGroupId`]: '2',
		});
	});

	it('marks the source site as required', () => {
		renderConfiguration();

		expect(
			screen
				.getByText('cms-migration-source-site')
				.querySelector('.lexicon-icon-asterisk')
		).toBeInTheDocument();
		expect(
			screen.getByRole('combobox', {name: SOURCE_SITE})
		).toHaveAccessibleName(/required/);
		expect(
			screen.getByRole('combobox', {name: SOURCE_SITE})
		).toBeRequired();
	});

	it('keeps the form after the page reloads', async () => {
		const {unmount} = renderConfiguration();

		await pick(SOURCE_SITE, 'Site 2');
		await pick(TARGET_SPACE, 'cms-migration-create-new-space');
		await userEvent.type(
			screen.getByLabelText('cms-migration-new-space-name'),
			'New Space'
		);
		await userEvent.click(screen.getByLabelText('blogs'));
		await userEvent.click(
			screen.getByLabelText('cms-migration-repeatable-fields')
		);
		await userEvent.click(screen.getByLabelText('objects'));
		await userEvent.type(
			screen.getByLabelText('cms-migration-title-object-field-names'),
			'name'
		);

		unmount();

		renderConfiguration();

		const {form} = screen.getByRole<HTMLButtonElement>('button', {
			name: 'cms-migration-start',
		});

		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}depotEntryId`]: '0',
			[`${PORTLET_NAMESPACE}migrateBlogsEntries`]: false,
			[`${PORTLET_NAMESPACE}migrateFileEntries`]: true,
			[`${PORTLET_NAMESPACE}migrateJournalArticles`]: true,
			[`${PORTLET_NAMESPACE}migrateObjectEntries`]: true,
			[`${PORTLET_NAMESPACE}migrateRepeatableFields`]: true,
			[`${PORTLET_NAMESPACE}rewritePages`]: true,
			[`${PORTLET_NAMESPACE}sourceGroupId`]: '2',
			[`${PORTLET_NAMESPACE}spaceName`]: 'New Space',
			[`${PORTLET_NAMESPACE}titleObjectFieldNames`]: 'name',
		});
	});

	it('asks for the title fields of the objects only when objects is checked', async () => {
		renderConfiguration();

		expect(
			screen.queryByText('cms-migration-title-object-field-names')
		).not.toBeInTheDocument();
		expect(
			screen.queryByText('cms-migration-title-object-field-names-help')
		).not.toBeInTheDocument();

		await userEvent.click(screen.getByLabelText('objects'));

		expect(
			screen.getByLabelText('cms-migration-title-object-field-names')
		).toHaveValue('');
		expect(
			screen.getByText('cms-migration-title-object-field-names-help')
		).toBeInTheDocument();

		await userEvent.click(screen.getByLabelText('objects'));

		expect(
			screen.queryByText('cms-migration-title-object-field-names')
		).not.toBeInTheDocument();
		expect(
			screen.queryByText('cms-migration-title-object-field-names-help')
		).not.toBeInTheDocument();

		await userEvent.click(screen.getByLabelText('objects'));

		expect(
			screen.getByLabelText('cms-migration-title-object-field-names')
		).toBeInTheDocument();
	});

	it('does not show or hide the title fields of the objects for the other options', async () => {
		renderConfiguration();

		const labels = [
			'blogs',
			'cms-migration-repeatable-fields',
			'cms-migration-rewrite-pages',
			'cms-migration-skip-unchanged-entries',
			'documents-and-media',
			'web-content',
		];

		for (const label of labels) {
			await userEvent.click(screen.getByLabelText(label));

			expect(
				screen.queryByLabelText(
					'cms-migration-title-object-field-names'
				)
			).not.toBeInTheDocument();

			await userEvent.click(screen.getByLabelText(label));

			expect(
				screen.queryByLabelText(
					'cms-migration-title-object-field-names'
				)
			).not.toBeInTheDocument();
		}

		await userEvent.click(screen.getByLabelText('objects'));

		for (const label of labels) {
			await userEvent.click(screen.getByLabelText(label));

			expect(
				screen.getByLabelText('cms-migration-title-object-field-names')
			).toBeInTheDocument();

			await userEvent.click(screen.getByLabelText(label));

			expect(
				screen.getByLabelText('cms-migration-title-object-field-names')
			).toBeInTheDocument();
		}
	});

	it('asks for the title fields of the objects while another migration is incomplete', async () => {
		renderConfiguration({migrationIncomplete: true});

		expect(
			screen.queryByLabelText('cms-migration-title-object-field-names')
		).not.toBeInTheDocument();

		await userEvent.click(screen.getByLabelText('objects'));

		expect(
			screen.getByLabelText('cms-migration-title-object-field-names')
		).toBeInTheDocument();

		await userEvent.click(screen.getByLabelText('objects'));

		expect(
			screen.queryByLabelText('cms-migration-title-object-field-names')
		).not.toBeInTheDocument();
	});

	it('keeps the title fields of the objects when objects is checked again', async () => {
		renderConfiguration();

		await userEvent.click(screen.getByLabelText('objects'));
		await userEvent.type(
			screen.getByLabelText('cms-migration-title-object-field-names'),
			'name'
		);
		await userEvent.click(screen.getByLabelText('objects'));

		expect(
			screen.queryByLabelText('cms-migration-title-object-field-names')
		).not.toBeInTheDocument();

		await userEvent.click(screen.getByLabelText('objects'));

		expect(
			screen.getByLabelText('cms-migration-title-object-field-names')
		).toHaveValue('name');
	});

	it('keeps the empty title fields of the objects after the page reloads', async () => {
		const {unmount} = renderConfiguration();

		await userEvent.click(screen.getByLabelText('objects'));

		unmount();

		renderConfiguration();

		expect(screen.getByLabelText('objects')).toBeChecked();
		expect(
			screen.getByLabelText('cms-migration-title-object-field-names')
		).toHaveValue('');
	});

	it('keeps the title fields of the objects after the migration is submitted', async () => {
		const {unmount} = renderConfiguration();

		await userEvent.click(screen.getByLabelText('objects'));
		await userEvent.type(
			screen.getByLabelText('cms-migration-title-object-field-names'),
			'name'
		);

		await submitConfiguration();

		unmount();

		renderConfiguration();

		expect(screen.getByLabelText('objects')).toBeChecked();
		expect(
			screen.getByLabelText('cms-migration-title-object-field-names')
		).toHaveValue('name');
	});

	it('falls back to the default space when the kept one is gone', async () => {
		const {unmount} = renderConfiguration();

		await pick(SOURCE_SITE, 'Site 2');
		await pick(TARGET_SPACE, 'Space 2');

		unmount();

		renderConfiguration({spaces: [SPACES[0]]});

		expect(
			screen.getByRole('combobox', {name: SOURCE_SITE})
		).toHaveTextContent('Site 2');
		expect(
			screen.getByRole('combobox', {name: TARGET_SPACE})
		).toHaveTextContent('Space 1');
	});

	it('drops the new space from the kept form after the migration is submitted', async () => {
		const {unmount} = renderConfiguration();

		await pick(TARGET_SPACE, 'cms-migration-create-new-space');
		await userEvent.type(
			screen.getByLabelText('cms-migration-new-space-name'),
			'New Space'
		);

		const {form, onSubmit} = await submitConfiguration();

		expect(onSubmit).toHaveBeenCalledTimes(1);
		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}depotEntryId`]: '0',
			[`${PORTLET_NAMESPACE}spaceName`]: 'New Space',
		});

		unmount();

		renderConfiguration();

		expect(
			screen.getByRole('combobox', {name: TARGET_SPACE})
		).toHaveTextContent('Space 1');

		await pick(TARGET_SPACE, 'cms-migration-create-new-space');

		expect(
			screen.getByLabelText('cms-migration-new-space-name')
		).toHaveValue('');
	});

	it('keeps the form after the migration is submitted', async () => {
		const {unmount} = renderConfiguration();

		await pick(SOURCE_SITE, 'Site 2');
		await userEvent.click(screen.getByLabelText('blogs'));

		await submitConfiguration();

		unmount();

		renderConfiguration();

		expect(
			screen.getByRole('combobox', {name: SOURCE_SITE})
		).toHaveTextContent('Site 2');
		expect(screen.getByLabelText('blogs')).not.toBeChecked();
	});

	it('lists the option to create a new space before the target spaces', async () => {
		renderConfiguration();

		await userEvent.click(
			screen.getByRole('combobox', {name: TARGET_SPACE})
		);

		expect(
			screen.getAllByRole('option').map((option) => option.textContent)
		).toEqual(['cms-migration-create-new-space', 'Space 1', 'Space 2']);
	});

	it('disables the start button when there is no source site', () => {
		renderConfiguration({groups: []});

		expect(
			screen.getByRole('button', {name: 'cms-migration-start'})
		).toBeDisabled();
	});

	it('asks for the new space name only when creating a new space', async () => {
		renderConfiguration();

		expect(
			screen.queryByLabelText('cms-migration-new-space-name')
		).not.toBeInTheDocument();

		await pick(TARGET_SPACE, 'cms-migration-create-new-space');

		expect(
			screen.getByLabelText('cms-migration-new-space-name')
		).toHaveAttribute('name', `${PORTLET_NAMESPACE}spaceName`);

		await pick(TARGET_SPACE, 'Space 2');

		expect(
			screen.queryByLabelText('cms-migration-new-space-name')
		).not.toBeInTheDocument();
	});

	it('posts the name of the new space', async () => {
		renderConfiguration();

		await pick(TARGET_SPACE, 'cms-migration-create-new-space');
		await userEvent.type(
			screen.getByLabelText('cms-migration-new-space-name'),
			'New Space'
		);

		const {form, onSubmit} = await submitConfiguration();

		expect(onSubmit).toHaveBeenCalledTimes(1);
		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}depotEntryId`]: '0',
			[`${PORTLET_NAMESPACE}spaceName`]: 'New Space',
		});
	});

	it('creates a new space by default when there are no spaces', () => {
		renderConfiguration({spaces: []});

		expect(
			screen.getByRole('combobox', {name: TARGET_SPACE})
		).toHaveTextContent('cms-migration-create-new-space');
		expect(
			screen.getByRole<HTMLButtonElement>('button', {
				name: 'cms-migration-start',
			}).form
		).toHaveFormValues({[`${PORTLET_NAMESPACE}depotEntryId`]: '0'});
		expect(
			screen.getByLabelText('cms-migration-new-space-name')
		).toBeInTheDocument();
	});

	it('groups the content types apart from the options', () => {
		renderConfiguration();

		expect(
			within(screen.getByRole('group', {name: 'content-types'}))
				.getAllByRole('checkbox')
				.map((checkbox) => checkbox.getAttribute('name'))
		).toEqual([
			`${PORTLET_NAMESPACE}migrateJournalArticles`,
			`${PORTLET_NAMESPACE}migrateBlogsEntries`,
			`${PORTLET_NAMESPACE}migrateFileEntries`,
			`${PORTLET_NAMESPACE}migrateObjectEntries`,
		]);
		expect(
			within(screen.getByRole('group', {name: 'options'}))
				.getAllByRole('checkbox')
				.map((checkbox) => checkbox.getAttribute('name'))
		).toEqual([
			`${PORTLET_NAMESPACE}rewritePages`,
			`${PORTLET_NAMESPACE}migrateRepeatableFields`,
			`${PORTLET_NAMESPACE}skipUnchangedEntries`,
		]);
	});

	it('leaves out the content types that are unchecked', async () => {
		renderConfiguration();

		await userEvent.click(screen.getByLabelText('blogs'));

		const {form} = screen.getByRole<HTMLButtonElement>('button', {
			name: 'cms-migration-start',
		});

		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}migrateBlogsEntries`]: false,
		});
	});

	it('posts the repeatable fields option once it is checked', async () => {
		renderConfiguration();

		await userEvent.click(
			screen.getByLabelText('cms-migration-repeatable-fields')
		);

		const {form} = screen.getByRole<HTMLButtonElement>('button', {
			name: 'cms-migration-start',
		});

		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}migrateRepeatableFields`]: true,
		});
	});

	it('posts the skip unchanged entries option once it is checked', async () => {
		renderConfiguration();

		await userEvent.click(
			screen.getByLabelText('cms-migration-skip-unchanged-entries')
		);

		const {form} = screen.getByRole<HTMLButtonElement>('button', {
			name: 'cms-migration-start',
		});

		expect(form).toHaveFormValues({
			[`${PORTLET_NAMESPACE}skipUnchangedEntries`]: true,
		});
	});

	it('explains how the pages are updated', () => {
		renderConfiguration();

		expect(
			screen.getByRole('img', {name: 'cms-migration-rewrite-pages-help'})
		).toBeInTheDocument();
	});

	it('explains how the repeatable fields are migrated', () => {
		renderConfiguration();

		expect(
			screen.getByRole('img', {
				name: 'cms-migration-repeatable-fields-help',
			})
		).toBeInTheDocument();
	});

	it('disables the start button once the migration is submitted', async () => {
		renderConfiguration();

		expect(
			screen.getByRole('button', {name: 'cms-migration-start'})
		).toBeEnabled();

		const {button} = await submitConfiguration();

		expect(button).toBeDisabled();
	});

	it('warns that only one migration runs at a time and disables the start button', () => {
		renderConfiguration({migrationIncomplete: true});

		expect(screen.getByRole('alert')).toHaveTextContent(
			/^cms-migration-only-one-migration-can-run-at-a-time$/
		);
		expect(
			screen.getByRole('button', {name: 'cms-migration-start'})
		).toBeDisabled();
	});

	it('does not warn when no migration is incomplete', () => {
		renderConfiguration();

		expect(screen.queryByRole('alert')).not.toBeInTheDocument();
	});

	it('has no accessibility violations with the title fields of the objects', async () => {
		const {container} = renderConfiguration();

		await userEvent.click(screen.getByLabelText('objects'));

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('has no accessibility violations with the warning', async () => {
		const {container} = renderConfiguration({migrationIncomplete: true});

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('has no accessibility violations without the warning', async () => {
		const {container} = renderConfiguration();

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('has no accessibility violations with the menu of each picker open', async () => {
		const {container} = renderConfiguration();

		await userEvent.click(
			screen.getByRole('combobox', {name: SOURCE_SITE})
		);

		await checkAccessibility({bestPractices: true, context: container});

		await userEvent.keyboard('{Escape}');

		await pick(TARGET_SPACE, 'cms-migration-create-new-space');
		await userEvent.click(
			screen.getByRole('combobox', {name: TARGET_SPACE})
		);

		await checkAccessibility({bestPractices: true, context: container});
	});
});
