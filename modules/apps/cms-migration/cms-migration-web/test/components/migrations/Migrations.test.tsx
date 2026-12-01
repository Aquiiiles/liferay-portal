/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {openToast} from 'frontend-js-components-web';
import {navigate} from 'frontend-js-web';
import React from 'react';

import '@testing-library/jest-dom';

import Migrations from '../../../src/main/resources/META-INF/resources/js/components/migrations/Migrations';
import {
	COMPLETED_MIGRATION,
	COMPLETED_MIGRATION_WITH_URL_MAPPINGS,
	IN_PROGRESS_MIGRATION,
	QUEUED_MIGRATION,
	URL_MAPPINGS,
} from '../../mocks/migrations';

jest.mock('frontend-js-components-web', () => ({
	...(jest.requireActual('frontend-js-components-web') as object),
	openToast: jest.fn(),
}));

jest.mock('frontend-js-web', () => ({
	...(jest.requireActual('frontend-js-web') as object),
	navigate: jest.fn(),
}));

const OPEN_LOGS_URL = '/open-logs';

const fetchMock = fetch as any;

function getFetchURL(call: number) {
	return new URL((global.fetch as jest.Mock).mock.calls[call][0]);
}

function mockGetURLMappings() {
	(global.fetch as jest.Mock).mockImplementation(() =>
		Promise.resolve({
			json: () =>
				Promise.resolve({
					items: URL_MAPPINGS,
					totalCount: URL_MAPPINGS.length,
				}),
		})
	);
}

describe('Migrations', () => {
	const languageGetImplementation = (
		Liferay.Language.get as jest.Mock
	).getMockImplementation();

	beforeEach(() => {
		jest.clearAllMocks();

		mockGetURLMappings();
	});

	afterEach(() => {
		(Liferay.Language.get as jest.Mock).mockImplementation(
			languageGetImplementation
		);

		window.sessionStorage.clear();
	});

	it('explains that no migrations have been run yet', () => {
		render(<Migrations migrationIncomplete={false} migrations={[]} />);

		expect(
			screen.getByRole('heading', {name: 'cms-migration-migrations'})
		).toBeInTheDocument();
		expect(
			screen.getByText('cms-migration-no-migrations')
		).toBeInTheDocument();
	});

	it('shows the counts of a completed migration without errors or warnings', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION]}
			/>
		);

		const [documents, folders] = screen.getAllByRole('listitem');

		expect(documents).toHaveTextContent('4 Documents');
		expect(folders).toHaveTextContent('11 Folders');

		expect(
			screen.queryByRole('button', {name: 'cms-migration-x-errors'})
		).not.toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: 'cms-migration-x-warnings'})
		).not.toBeInTheDocument();
	});

	it('has no accessibility violations', async () => {
		const {container} = render(
			<Migrations
				migrationIncomplete={true}
				migrations={[
					{
						...COMPLETED_MIGRATION,
						errors: ['Error 1'],
						openLogsURL: OPEN_LOGS_URL,
						warnings: ['Warning 1'],
					},
					COMPLETED_MIGRATION_WITH_URL_MAPPINGS,
					IN_PROGRESS_MIGRATION,
				]}
			/>
		);

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('lists the errors and the warnings of a completed migration', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[
					{
						...COMPLETED_MIGRATION,
						counts: [],
						errors: ['Error 1'],
						warnings: ['Warning 1', 'Warning 2'],
					},
				]}
			/>
		);

		const [, errors, warnings] = screen.getAllByRole('region');

		expect(
			screen.getByRole('button', {name: 'cms-migration-x-errors'})
		).toHaveAttribute('aria-expanded', 'false');
		expect(within(errors).getByText('Error 1')).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: 'cms-migration-x-warnings'})
		).toHaveAttribute('aria-expanded', 'false');
		expect(within(warnings).getAllByRole('listitem')).toHaveLength(2);
	});

	it('asks for a full reindex only when the migration is successful', () => {
		const {unmount} = render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION]}
			/>
		);

		expect(screen.getByRole('alert')).toHaveTextContent(
			'cms-migration-reindex-required-alert'
		);

		unmount();

		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[{...COMPLETED_MIGRATION, successful: false}]}
			/>
		);

		expect(
			screen.queryByText('cms-migration-reindex-required-alert')
		).not.toBeInTheDocument();
	});

	it('shows the progress of a migration in progress', () => {
		render(
			<Migrations
				migrationIncomplete={true}
				migrations={[IN_PROGRESS_MIGRATION]}
			/>
		);

		expect(screen.getByText('In Progress')).toBeInTheDocument();
		expect(screen.getByText('Web Content')).toBeInTheDocument();
		expect(screen.getByText('Welcome')).toBeInTheDocument();
		expect(screen.getByRole('progressbar')).toHaveAttribute(
			'aria-valuenow',
			'40'
		);
	});

	it('does not rerender a completed migration when the migrations are updated', () => {
		const {rerender} = render(
			<Migrations
				migrationIncomplete={true}
				migrations={[COMPLETED_MIGRATION, QUEUED_MIGRATION]}
			/>
		);

		rerender(
			<Migrations
				migrationIncomplete={true}
				migrations={[
					{...COMPLETED_MIGRATION, name: 'Migration 1 Updated'},
					{...QUEUED_MIGRATION, name: 'Migration 3 Updated'},
				]}
			/>
		);

		expect(
			screen.getByRole('heading', {name: 'Migration 1'})
		).toBeInTheDocument();
		expect(
			screen.getByRole('heading', {name: 'Migration 3 Updated'})
		).toBeInTheDocument();
	});

	it('shows only the name, the date, and the status of a queued migration', () => {
		render(
			<Migrations
				migrationIncomplete={true}
				migrations={[QUEUED_MIGRATION]}
			/>
		);

		expect(
			screen.getByRole('heading', {name: 'Migration 3'})
		).toBeInTheDocument();
		expect(screen.getByText('10/11/26, 18:49')).toBeInTheDocument();
		expect(screen.getByText('Queued')).toBeInTheDocument();
		expect(
			screen.queryByText('cms-migration-no-migrations')
		).not.toBeInTheDocument();
		expect(screen.queryByRole('progressbar')).not.toBeInTheDocument();
		expect(screen.queryByRole('list')).not.toBeInTheDocument();
	});

	it('renders the status label with its display type', () => {
		render(
			<Migrations
				migrationIncomplete={true}
				migrations={[
					{...QUEUED_MIGRATION, statusDisplayType: 'warning'},
				]}
			/>
		);

		expect(screen.getByText('Queued').closest('.label')).toHaveClass(
			'label-warning'
		);
	});

	it.each([
		['en-US', '27,985 Widgets'],
		['pt-BR', '27.985 Widgets'],
	])(
		'formats the counts with the %s grouping separator',
		(languageId, text) => {
			(
				Liferay.ThemeDisplay.getBCP47LanguageId as jest.Mock
			).mockReturnValueOnce(languageId);

			render(
				<Migrations
					migrationIncomplete={false}
					migrations={[
						{
							...COMPLETED_MIGRATION,
							counts: [{label: 'Widgets', value: 27985}],
						},
					]}
				/>
			);

			expect(screen.getByRole('listitem')).toHaveTextContent(text);
		}
	);

	it('groups the completed migrations in a collapsed panel below the migrations not completed', () => {
		render(
			<Migrations
				migrationIncomplete={true}
				migrations={[
					QUEUED_MIGRATION,
					IN_PROGRESS_MIGRATION,
					COMPLETED_MIGRATION,
					{...COMPLETED_MIGRATION, backgroundTaskId: 4},
				]}
			/>
		);

		const [queued, inProgress, ...completed] = screen.getAllByRole(
			'heading',
			{level: 3}
		);

		expect(queued).toHaveTextContent('Migration 3');
		expect(inProgress).toHaveTextContent('Migration 2');
		expect(completed).toHaveLength(2);

		expect(screen.getByRole('button', {name: 'x-y'})).toHaveAttribute(
			'aria-expanded',
			'false'
		);
		expect(
			within(screen.getByRole('region')).getAllByRole('heading', {
				name: 'Migration 1',
			})
		).toHaveLength(2);
	});

	it.each([
		['en-US', 'completed (1,000)'],
		['pt-BR', 'completed (1.000)'],
	])(
		'shows the number of completed migrations in the panel title with the %s grouping separator',
		(languageId, name) => {
			(Liferay.Language.get as jest.Mock).mockImplementation(
				(key: string) => (key === 'x-y' ? '{0} ({1})' : key)
			);
			(
				Liferay.ThemeDisplay.getBCP47LanguageId as jest.Mock
			).mockReturnValueOnce(languageId);

			render(
				<Migrations
					migrationIncomplete={true}
					migrations={Array.from({length: 1000}, (_, index) => ({
						...COMPLETED_MIGRATION,
						backgroundTaskId: index,
					}))}
				/>
			);

			expect(screen.getByRole('button', {name})).toBeInTheDocument();
		}
	);

	it('expands the completed migrations panel when every migration is completed', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION]}
			/>
		);

		expect(screen.getByRole('button', {name: 'x-y'})).toHaveAttribute(
			'aria-expanded',
			'true'
		);
	});

	it('keeps the completed migrations panel expanded by the user after the page reloads', async () => {
		const user = userEvent.setup();

		const migrations = [IN_PROGRESS_MIGRATION, COMPLETED_MIGRATION];

		const {unmount} = render(
			<Migrations migrationIncomplete={true} migrations={migrations} />
		);

		await user.click(screen.getByRole('button', {name: 'x-y'}));

		unmount();

		render(
			<Migrations migrationIncomplete={true} migrations={migrations} />
		);

		expect(screen.getByRole('button', {name: 'x-y'})).toHaveAttribute(
			'aria-expanded',
			'true'
		);
	});

	it('keeps the completed migrations panel collapsed by the user after the page reloads', async () => {
		const user = userEvent.setup();

		const migrations = [COMPLETED_MIGRATION];

		const {unmount} = render(
			<Migrations migrationIncomplete={false} migrations={migrations} />
		);

		await user.click(screen.getByRole('button', {name: 'x-y'}));

		unmount();

		render(
			<Migrations migrationIncomplete={false} migrations={migrations} />
		);

		expect(screen.getByRole('button', {name: 'x-y'})).toHaveAttribute(
			'aria-expanded',
			'false'
		);
	});

	it('keeps the errors and warnings panels as the user left them after the page reloads', async () => {
		const user = userEvent.setup();

		const migrations = [
			{
				...COMPLETED_MIGRATION,
				errors: ['Error 1'],
				warnings: ['Warning 1'],
			},
			{
				...COMPLETED_MIGRATION,
				backgroundTaskId: 4,
				errors: ['Error 2'],
				name: 'Migration 4',
			},
		];

		const {unmount} = render(
			<Migrations migrationIncomplete={false} migrations={migrations} />
		);

		await user.click(
			screen.getAllByRole('button', {name: 'cms-migration-x-errors'})[0]
		);

		unmount();

		render(
			<Migrations migrationIncomplete={false} migrations={migrations} />
		);

		const errorsButtons = screen.getAllByRole('button', {
			name: 'cms-migration-x-errors',
		});

		expect(errorsButtons[0]).toHaveAttribute('aria-expanded', 'true');
		expect(errorsButtons[1]).toHaveAttribute('aria-expanded', 'false');
		expect(
			screen.getByRole('button', {name: 'cms-migration-x-warnings'})
		).toHaveAttribute('aria-expanded', 'false');
	});

	it('does not load the URL mappings until the panel is expanded', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION_WITH_URL_MAPPINGS]}
			/>
		);

		expect(
			screen.getByRole('button', {name: 'cms-migration-x-url-mappings'})
		).toHaveAttribute('aria-expanded', 'false');
		expect(global.fetch).not.toHaveBeenCalled();
	});

	it('lists the old URL, the new URL, and the status of the first page of migrated items', async () => {
		const user = userEvent.setup();

		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION_WITH_URL_MAPPINGS]}
			/>
		);

		await user.click(
			screen.getByRole('button', {name: 'cms-migration-x-url-mappings'})
		);

		const [, documentRow, webContentRow, siteContentRow] = await within(
			await screen.findByRole('table')
		).findAllByRole('row');

		expect(documentRow).toHaveTextContent(
			'Documents/documents/d/guest/logo-png/documents/20/0/logo.png/uuidUpdate Manually'
		);
		expect(webContentRow).toHaveTextContent(
			'Web Content/web/guest/w/welcome/web/guest/web-content/space/welcomeUpdate Manually'
		);
		expect(siteContentRow).toHaveTextContent(
			'Web Content/web/guest/w/about/web/guest/web-content/space/aboutNot Needed'
		);

		expect(global.fetch).toHaveBeenCalledTimes(1);

		const fetchURL = getFetchURL(0);

		expect(fetchURL.searchParams.get('_cms_migration_page')).toBe('1');
		expect(fetchURL.searchParams.get('_cms_migration_pageSize')).toBe('20');
		expect(fetchURL.searchParams.get('p_p_lifecycle')).toBe('2');
		expect(
			screen.queryByText('showing-x-to-x-of-x-entries')
		).not.toBeInTheDocument();
	});

	it('tells when the URL mappings cannot be loaded', async () => {
		const user = userEvent.setup();

		(global.fetch as jest.Mock).mockImplementation(() =>
			Promise.reject(new Error())
		);

		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION_WITH_URL_MAPPINGS]}
			/>
		);

		await user.click(
			screen.getByRole('button', {name: 'cms-migration-x-url-mappings'})
		);

		expect(
			await screen.findByText('an-unexpected-error-occurred')
		).toBeInTheDocument();
		expect(screen.queryByRole('table')).not.toBeInTheDocument();
	});

	it('tells how many old URLs must be updated manually', () => {
		(Liferay.Language.get as jest.Mock).mockImplementation((key: string) =>
			key === 'cms-migration-x-url-mappings-must-be-updated-manually'
				? '{0} URL mappings must be updated manually.'
				: key
		);

		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION_WITH_URL_MAPPINGS]}
			/>
		);

		expect(
			screen.getByText('2 URL mappings must be updated manually.')
		).toBeInTheDocument();
	});

	it('does not tell to update URLs manually when no old URL must be updated', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[
					{
						...COMPLETED_MIGRATION_WITH_URL_MAPPINGS,
						urlMappings: {
							...COMPLETED_MIGRATION_WITH_URL_MAPPINGS.urlMappings!,
							actionRequiredCount: 0,
						},
					},
				]}
			/>
		);

		expect(
			screen.queryByText(
				'cms-migration-x-url-mappings-must-be-updated-manually'
			)
		).not.toBeInTheDocument();
		expect(screen.queryByText('0')).not.toBeInTheDocument();
	});

	it('loads another page of URL mappings when the user changes the page', async () => {
		const user = userEvent.setup();

		(Liferay.Language.get as jest.Mock).mockImplementation((key: string) =>
			key === 'cms-migration-x-url-mappings' ? '{0} URL Mappings' : key
		);

		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[
					{
						...COMPLETED_MIGRATION_WITH_URL_MAPPINGS,
						urlMappings: {
							...COMPLETED_MIGRATION_WITH_URL_MAPPINGS.urlMappings!,
							count: 250,
						},
					},
				]}
			/>
		);

		await user.click(
			screen.getByRole('button', {name: '250 URL Mappings'})
		);

		await screen.findByRole('table');

		await user.click(
			screen.getByRole('button', {name: 'Go to the Next Page, 2'})
		);

		await waitFor(() => expect(global.fetch).toHaveBeenCalledTimes(2));

		const fetchURL = getFetchURL(1);

		expect(fetchURL.searchParams.get('_cms_migration_page')).toBe('2');
		expect(fetchURL.searchParams.get('_cms_migration_pageSize')).toBe('20');
	});

	it('links to the CSV file with every URL mapping', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION_WITH_URL_MAPPINGS]}
			/>
		);

		expect(
			screen.getByRole('link', {
				hidden: true,
				name: 'cms-migration-download-csv Migration 1',
			})
		).toHaveAttribute('href', 'http://localhost/export_url_mappings');
	});

	it('keeps the URL mappings panels as the user left them after the page reloads', async () => {
		const user = userEvent.setup();

		const migrations = [
			COMPLETED_MIGRATION_WITH_URL_MAPPINGS,
			{
				...COMPLETED_MIGRATION_WITH_URL_MAPPINGS,
				backgroundTaskId: 6,
				name: 'Migration 6',
			},
		];

		const {unmount} = render(
			<Migrations migrationIncomplete={false} migrations={migrations} />
		);

		await user.click(
			screen.getAllByRole('button', {
				name: 'cms-migration-x-url-mappings',
			})[0]
		);

		unmount();

		render(
			<Migrations migrationIncomplete={false} migrations={migrations} />
		);

		const urlMappingsButtons = screen.getAllByRole('button', {
			name: 'cms-migration-x-url-mappings',
		});

		expect(urlMappingsButtons[0]).toHaveAttribute('aria-expanded', 'true');
		expect(urlMappingsButtons[1]).toHaveAttribute('aria-expanded', 'false');
	});

	it('does not show the URL mappings panel without URL mappings', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION]}
			/>
		);

		expect(
			screen.queryByRole('button', {name: 'cms-migration-x-url-mappings'})
		).not.toBeInTheDocument();
	});

	it('does not show the completed migrations panel without completed migrations', () => {
		render(
			<Migrations
				migrationIncomplete={true}
				migrations={[QUEUED_MIGRATION]}
			/>
		);

		expect(
			screen.queryByRole('button', {name: 'x-y'})
		).not.toBeInTheDocument();
	});

	it('does not show the open logs button of a migration without an open logs URL', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[COMPLETED_MIGRATION]}
			/>
		);

		expect(
			screen.queryByRole('button', {name: /open-logs/})
		).not.toBeInTheDocument();
	});

	it('shows the open logs button of a completed migration with logs', () => {
		render(
			<Migrations
				migrationIncomplete={false}
				migrations={[
					{
						...COMPLETED_MIGRATION,
						errors: ['Error 1'],
						openLogsURL: OPEN_LOGS_URL,
					},
				]}
			/>
		);

		expect(
			screen.getByRole('button', {name: 'open-logs Migration 1'})
		).toBeInTheDocument();
	});

	describe('when the open logs button is clicked', () => {
		function mockOpenLogs(json: {error?: string; folderURL?: string}) {
			fetchMock.mockResponseOnce(JSON.stringify(json));
		}

		function renderMigrationWithLogs() {
			const {container} = render(
				<Migrations
					migrationIncomplete={false}
					migrations={[
						{
							...COMPLETED_MIGRATION,
							errors: ['Error 1'],
							openLogsURL: OPEN_LOGS_URL,
						},
					]}
				/>
			);

			return {
				button: screen.getByRole('button', {
					name: 'open-logs Migration 1',
				}),
				container,
			};
		}

		it('opens the migration logs folder', async () => {
			mockOpenLogs({folderURL: '/web/cms/e/view-folder/1/2'});

			await userEvent.click(renderMigrationWithLogs().button);

			expect(fetchMock).toHaveBeenCalledWith(
				OPEN_LOGS_URL,
				expect.objectContaining({method: 'POST'})
			);
			expect(navigate).toHaveBeenCalledWith('/web/cms/e/view-folder/1/2');
			expect(openToast).not.toHaveBeenCalled();
		});

		it('disables the button while the logs are being opened', async () => {
			fetchMock.mockImplementationOnce(() => new Promise(() => {}));

			const {button} = renderMigrationWithLogs();

			await userEvent.click(button);

			expect(button).toBeDisabled();
			expect(screen.getByTestId('loading-animation')).toBeInTheDocument();
		});

		it('has no accessibility violations while the logs are being opened', async () => {
			fetchMock.mockImplementationOnce(() => new Promise(() => {}));

			const {button, container} = renderMigrationWithLogs();

			await userEvent.click(button);

			await checkAccessibility({bestPractices: true, context: container});
		});

		it('shows the error and enables the button again when the logs cannot be opened', async () => {
			mockOpenLogs({error: '<b>Error</b>'});

			const {button} = renderMigrationWithLogs();

			await userEvent.click(button);

			expect(openToast).toHaveBeenCalledWith({
				message: '&lt;b&gt;Error&lt;&#047;b&gt;',
				type: 'danger',
			});
			expect(navigate).not.toHaveBeenCalled();
			expect(button).toBeEnabled();
		});

		it('shows an unexpected error and enables the button again when the request fails', async () => {
			fetchMock.mockImplementationOnce(() => Promise.reject(new Error()));

			const {button} = renderMigrationWithLogs();

			await userEvent.click(button);

			expect(openToast).toHaveBeenCalledWith({
				message: 'an-unexpected-error-occurred',
				type: 'danger',
			});
			expect(navigate).not.toHaveBeenCalled();
			expect(button).toBeEnabled();
		});
	});
});
