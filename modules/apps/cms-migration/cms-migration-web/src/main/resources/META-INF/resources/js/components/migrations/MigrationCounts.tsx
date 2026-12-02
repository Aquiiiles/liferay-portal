/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';

import {IMigration} from '../../types/Migration';

interface IProps {
	counts: IMigration['counts'];
	numberFormat: Intl.NumberFormat;
}

export default function MigrationCounts({counts, numberFormat}: IProps) {
	return (
		<ul className="c-gapx-5 cms-migration-counts list-unstyled mt-2">
			{counts.map(({label, value}) => (
				<li key={label}>
					<strong>{numberFormat.format(value)}</strong>

					{` ${label}`}
				</li>
			))}
		</ul>
	);
}
