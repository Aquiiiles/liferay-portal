/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayProgressBar from '@clayui/progress-bar';
import React from 'react';

interface IProps {
	itemTitle?: string;
	phaseLabel?: string;
	progress: number;
}

export default function MigrationProgress({
	itemTitle,
	phaseLabel,
	progress,
}: IProps) {
	return (
		<>
			<div className="mt-2">
				{phaseLabel}

				{itemTitle && (
					<span className="text-secondary"> {itemTitle}</span>
				)}
			</div>

			<ClayProgressBar value={progress} />
		</>
	);
}
