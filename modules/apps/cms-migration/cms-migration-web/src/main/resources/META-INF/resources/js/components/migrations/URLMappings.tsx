/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLabel from '@clayui/label';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import {ClayPaginationBarWithBasicItems} from '@clayui/pagination-bar';
import ClayPanel from '@clayui/panel';
import ClayTable from '@clayui/table';
import {useSessionState} from 'frontend-js-components-web';
import {createResourceURL, fetch, sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {IURLMapping, IURLMappings} from '../../types/Migration';

const PAGE_SIZES = [{label: 20}, {label: 50}, {label: 100}];

export default function URLMappings({
	name,
	numberFormat,
	sessionKey,
	urlMappings: {actionRequiredCount, count, exportURL, itemsURL},
}: {
	name: string;
	numberFormat: Intl.NumberFormat;
	sessionKey: string;
	urlMappings: IURLMappings;
}) {
	const [error, setError] = useState(false);
	const [expanded, setExpanded] = useSessionState<boolean>(sessionKey);
	const [items, setItems] = useState<IURLMapping[] | null>(null);
	const [page, setPage] = useState(1);
	const [pageSize, setPageSize] = useState(PAGE_SIZES[0].label);

	useEffect(() => {
		if (!expanded) {
			return;
		}

		const abortController = new AbortController();

		setError(false);
		setItems(null);

		fetch(createResourceURL(itemsURL, {page, pageSize}).toString(), {
			signal: abortController.signal,
		})
			.then((response: Response) => response.json())
			.then(({items}: {items: IURLMapping[]}) => {
				if (!abortController.signal.aborted) {
					setItems(items);
				}
			})
			.catch(() => {
				if (!abortController.signal.aborted) {
					setError(true);
				}
			});

		return () => abortController.abort();
	}, [expanded, itemsURL, page, pageSize]);

	return (
		<>
			{!!actionRequiredCount && (
				<div className="mt-2 text-warning">
					{sub(
						Liferay.Language.get(
							'cms-migration-x-url-mappings-must-be-updated-manually'
						),
						numberFormat.format(actionRequiredCount)
					)}
				</div>
			)}

			<ClayPanel
				className="mt-2"
				collapsable
				displayTitle={
					<ClayPanel.Title>
						{sub(
							Liferay.Language.get(
								'cms-migration-x-url-mappings'
							),
							numberFormat.format(count)
						)}
					</ClayPanel.Title>
				}
				displayType="unstyled"
				expanded={!!expanded}
				onExpandedChange={setExpanded}
				showCollapseIcon
				style={
					{
						'--panel-header-collapse-icon-right': '0',
					} as React.CSSProperties
				}
			>
				<ClayPanel.Body>
					<div className="d-flex justify-content-end mb-2">
						<a
							className="btn btn-secondary btn-sm"
							href={exportURL}
						>
							{Liferay.Language.get('cms-migration-download-csv')}

							<span className="sr-only">{` ${name}`}</span>
						</a>
					</div>

					{error && (
						<div className="text-danger">
							{Liferay.Language.get(
								'an-unexpected-error-occurred'
							)}
						</div>
					)}

					{!error && !items && <ClayLoadingIndicator />}

					{!error && items && (
						<ClayTable borderless hover={false} responsive>
							<ClayTable.Head>
								<ClayTable.Row>
									<ClayTable.Cell headingCell>
										{Liferay.Language.get('type')}
									</ClayTable.Cell>

									<ClayTable.Cell expanded headingCell>
										{Liferay.Language.get(
											'cms-migration-old-url'
										)}
									</ClayTable.Cell>

									<ClayTable.Cell expanded headingCell>
										{Liferay.Language.get(
											'cms-migration-new-url'
										)}
									</ClayTable.Cell>

									<ClayTable.Cell headingCell>
										{Liferay.Language.get('status')}
									</ClayTable.Cell>
								</ClayTable.Row>
							</ClayTable.Head>

							<ClayTable.Body>
								{items.map(
									(
										{
											actionRequired,
											newURL,
											oldURL,
											statusLabel,
											type,
										},
										index
									) => (
										<ClayTable.Row key={index}>
											<ClayTable.Cell className="text-nowrap">
												{type}
											</ClayTable.Cell>

											<ClayTable.Cell className="text-break">
												{oldURL}
											</ClayTable.Cell>

											<ClayTable.Cell className="text-break">
												{newURL}
											</ClayTable.Cell>

											<ClayTable.Cell>
												<ClayLabel
													displayType={
														actionRequired
															? 'warning'
															: 'secondary'
													}
												>
													{statusLabel}
												</ClayLabel>
											</ClayTable.Cell>
										</ClayTable.Row>
									)
								)}
							</ClayTable.Body>
						</ClayTable>
					)}

					{count > PAGE_SIZES[0].label && (
						<ClayPaginationBarWithBasicItems
							active={page}
							activeDelta={pageSize}
							deltas={PAGE_SIZES}
							ellipsisBuffer={1}
							labels={{
								paginationResults: Liferay.Language.get(
									'showing-x-to-x-of-x-entries'
								),
								perPageItems: Liferay.Language.get('x-items'),
								selectPerPageItems:
									Liferay.Language.get('x-items'),
							}}
							onActiveChange={setPage}
							onDeltaChange={(pageSize: number) => {
								setPage(1);
								setPageSize(pageSize);
							}}
							totalItems={count}
						/>
					)}
				</ClayPanel.Body>
			</ClayPanel>
		</>
	);
}
